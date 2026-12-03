package com.karasuma.fivelinks.fivelinks_cmp.database

import com.karasuma.fivelinks.fivelinks_cmp.model.LeaderboardResponse
import com.karasuma.fivelinks.fivelinks_cmp.model.PlayerLeaderboardEntry
import com.karasuma.fivelinks.fivelinks_cmp.model.RankTier
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.slf4j.LoggerFactory
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.sql.Connection
import javax.sql.DataSource

class LeaderboardDatabase(
    connectionString: String? = null,
    inMemoryOnly: Boolean = false
) {
    private val logger = LoggerFactory.getLogger(LeaderboardDatabase::class.java)

    private val effectiveUrl: String? = if (inMemoryOnly) {
        null
    } else {
        connectionString
            ?.takeIf { it.isNotBlank() }
            ?: System.getenv("DATABASE_URL")?.takeIf { it.isNotBlank() }
            ?: System.getenv("NEON_DATABASE_URL")?.takeIf { it.isNotBlank() }
            ?: loadDotEnvDatabaseUrl()
    }

    private var dataSource: DataSource? = null

    init {
        tryConnect()
    }

    private fun loadDotEnvDatabaseUrl(): String? {
        val candidateFiles = listOf(
            File(".env"),
            File("../.env"),
            File("local.properties"),
            File("../local.properties")
        )
        for (file in candidateFiles) {
            if (!file.isFile) continue
            runCatching {
                file.useLines { lines ->
                    for (line in lines) {
                        val trimmed = line.trim()
                        if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
                        val key = trimmed.substringBefore('=').trim()
                        if (key == "DATABASE_URL" || key == "NEON_DATABASE_URL") {
                            val value = trimmed.substringAfter('=', "").trim().removeSurrounding("\"").removeSurrounding("'")
                            if (value.isNotEmpty()) return value
                        }
                    }
                }
            }
        }
        return null
    }

    private fun tryConnect() {
        val rawUrl = effectiveUrl
        if (rawUrl.isNullOrBlank()) {
            logger.info("No DATABASE_URL configured; verified leaderboard is empty.")
            return
        }
        try {
            val parsed = parsePostgresUrl(rawUrl)

            val config = HikariConfig().apply {
                this.jdbcUrl = parsed.jdbcUrl
                if (parsed.username != null) this.username = parsed.username
                if (parsed.password != null) this.password = parsed.password
                driverClassName = "org.postgresql.Driver"
                maximumPoolSize = 5
                minimumIdle = 1
                connectionTimeout = 8000
                idleTimeout = 30000
                maxLifetime = 60000
                poolName = "FiveLinksNeonPool"
            }
            val ds = HikariDataSource(config)
            initSchema(ds)
            dataSource = ds
            logger.info("Successfully connected to Neon PostgreSQL database.")
        } catch (e: Exception) {
            logger.warn("Verified leaderboard database unavailable ({})", e.javaClass.simpleName)
            dataSource = null
        }
    }

    private data class ParsedJdbcConfig(
        val jdbcUrl: String,
        val username: String?,
        val password: String?,
    )

    private fun parsePostgresUrl(rawUrl: String): ParsedJdbcConfig {
        val trimmed = rawUrl.trim()
        val normalized = when {
            trimmed.startsWith("jdbc:postgresql://") -> trimmed.removePrefix("jdbc:")
            trimmed.startsWith("postgres://") -> "postgresql://" + trimmed.removePrefix("postgres://")
            else -> trimmed
        }
        if (!normalized.startsWith("postgresql://")) {
            return ParsedJdbcConfig(jdbcUrl = trimmed, username = null, password = null)
        }

        val uri = URI(normalized)
        val userInfo = uri.rawUserInfo
        val username = userInfo?.substringBefore(':')?.let { URLDecoder.decode(it, StandardCharsets.UTF_8) }
        val password = userInfo?.substringAfter(':', "")?.takeIf { it.isNotEmpty() }
            ?.let { URLDecoder.decode(it, StandardCharsets.UTF_8) }

        val host = uri.host ?: "localhost"
        val port = if (uri.port > 0) uri.port else 5432
        val path = uri.path?.takeIf { it.isNotEmpty() } ?: "/neondb"

        // Filter out libpq-only parameters like channel_binding that pgjdbc does not use
        val supportedParams = uri.rawQuery
            ?.split("&")
            ?.filter { param ->
                val key = param.substringBefore('=').lowercase()
                key != "channel_binding" && key.isNotBlank()
            }
            ?.joinToString("&")
            .orEmpty()

        val queryPart = if (supportedParams.isNotEmpty()) "?$supportedParams" else "?sslmode=require"
        return ParsedJdbcConfig(
            jdbcUrl = "jdbc:postgresql://$host:$port$path$queryPart",
            username = username,
            password = password
        )
    }

    private fun initSchema(ds: DataSource) {
        ds.connection.use { conn ->
            conn.createStatement().use { stmt ->
                stmt.execute(
                    """
                    CREATE TABLE IF NOT EXISTS verified_leaderboard (
                        player_id VARCHAR(64) PRIMARY KEY,
                        player_name VARCHAR(64) NOT NULL,
                        rating INT NOT NULL DEFAULT 1000,
                        tier VARCHAR(32) NOT NULL DEFAULT 'BRONZE',
                        matches_played INT NOT NULL DEFAULT 0,
                        wins INT NOT NULL DEFAULT 0,
                        sequences_completed INT NOT NULL DEFAULT 0,
                        snipes_count INT NOT NULL DEFAULT 0,
                        updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
                    );
                    CREATE INDEX IF NOT EXISTS idx_verified_leaderboard_rating ON verified_leaderboard(rating DESC);
                    """.trimIndent()
                )
            }
        }
    }

    fun getTopPlayers(limit: Int = 50, currentPlayerId: String? = null): LeaderboardResponse {
        val safeLimit = limit.coerceIn(1, 100)
        val safePlayerId = currentPlayerId?.let(::sanitizePlayerId)?.takeIf { it.isNotEmpty() }
        val ds = dataSource
        if (ds != null) {
            try {
                return ds.connection.use { conn ->
                    fetchFromPostgres(conn, safeLimit, safePlayerId)
                }
            } catch (e: Exception) {
                logger.warn("Verified leaderboard query failed ({})", e.javaClass.simpleName)
            }
        }
        return LeaderboardResponse(topPlayers = emptyList(), currentPlayer = null, totalPlayers = 0)
    }

    private fun sanitizePlayerId(raw: String): String =
        raw.trim().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)

    private fun fetchFromPostgres(conn: Connection, limit: Int, currentPlayerId: String?): LeaderboardResponse {
        val topList = mutableListOf<PlayerLeaderboardEntry>()
        val selectSql = "SELECT player_id, player_name, rating, tier, matches_played, wins, sequences_completed, snipes_count FROM verified_leaderboard ORDER BY rating DESC, wins DESC LIMIT ?"
        conn.prepareStatement(selectSql).use { stmt ->
            stmt.setInt(1, limit)
            val rs = stmt.executeQuery()
            var rank = 1
            while (rs.next()) {
                val tierStr = rs.getString("tier") ?: "BRONZE"
                val tier = try { RankTier.valueOf(tierStr) } catch (_: Exception) { RankTier.BRONZE }
                topList.add(
                    PlayerLeaderboardEntry(
                        rank = rank++,
                        playerId = rs.getString("player_id"),
                        playerName = rs.getString("player_name"),
                        rating = rs.getInt("rating"),
                        tier = tier,
                        matchesPlayed = rs.getInt("matches_played"),
                        wins = rs.getInt("wins"),
                        sequencesCompleted = rs.getInt("sequences_completed"),
                        snipesCount = rs.getInt("snipes_count")
                    )
                )
            }
        }

        var current: PlayerLeaderboardEntry? = null
        if (currentPlayerId != null) {
            current = topList.firstOrNull { it.playerId == currentPlayerId }
            if (current == null) {
                // Query player rank
                val currentSql = """
                    WITH ranked AS (
                        SELECT player_id, player_name, rating, tier, matches_played, wins, sequences_completed, snipes_count,
                               RANK() OVER (ORDER BY rating DESC, wins DESC) as pos
                        FROM verified_leaderboard
                    )
                    SELECT * FROM ranked WHERE player_id = ?
                """.trimIndent()
                conn.prepareStatement(currentSql).use { stmt ->
                    stmt.setString(1, currentPlayerId)
                    val rs = stmt.executeQuery()
                    if (rs.next()) {
                        val tierStr = rs.getString("tier") ?: "BRONZE"
                        val tier = try { RankTier.valueOf(tierStr) } catch (_: Exception) { RankTier.BRONZE }
                        current = PlayerLeaderboardEntry(
                            rank = rs.getInt("pos"),
                            playerId = rs.getString("player_id"),
                            playerName = rs.getString("player_name"),
                            rating = rs.getInt("rating"),
                            tier = tier,
                            matchesPlayed = rs.getInt("matches_played"),
                            wins = rs.getInt("wins"),
                            sequencesCompleted = rs.getInt("sequences_completed"),
                            snipesCount = rs.getInt("snipes_count")
                        )
                    }
                }
            }
        }

        var total = 0
        conn.createStatement().use { stmt ->
            val rs = stmt.executeQuery("SELECT COUNT(*) FROM verified_leaderboard")
            if (rs.next()) total = rs.getInt(1)
        }

        return LeaderboardResponse(
            topPlayers = topList,
            currentPlayer = current,
            totalPlayers = total.coerceAtLeast(topList.size)
        )
    }
}
