package com.karasuma.fivelinks.fivelinks_cmp.database

import com.karasuma.fivelinks.fivelinks_cmp.model.LeaderboardResponse
import com.karasuma.fivelinks.fivelinks_cmp.model.PlayerLeaderboardEntry
import com.karasuma.fivelinks.fivelinks_cmp.model.RankTier
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import java.io.File
import java.security.MessageDigest
import java.sql.Connection
import javax.sql.DataSource

class LeaderboardDatabase(
    connectionString: String? = null,
    private val inMemoryOnly: Boolean = false
) : AllianceGuestDirectory {
    private val logger = LoggerFactory.getLogger(LeaderboardDatabase::class.java)

    private val effectiveUrl: String? = if (inMemoryOnly) {
        null
    } else {
        connectionString
            ?.takeIf { it.isNotBlank() }
            ?: sharedPostgresUrl(System::getenv)
            ?: loadDotEnvDatabaseUrl()
    }

    private var dataSource: DataSource? = null
    private val inMemoryLock = Any()
    private val inMemoryEntries = linkedMapOf<String, PlayerLeaderboardEntry>()
    private val inMemoryProfilesByHash = mutableMapOf<String, AllianceGuest>()

    val isPersistent: Boolean get() = dataSource != null

    init {
        tryConnect()
    }

    private fun digest(value: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(value.encodeToByteArray())

    private fun digestHex(value: String): String =
        digest(value).joinToString("") { "%02x".format(it) }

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
                    CREATE TABLE IF NOT EXISTS verified_player_profiles (
                        player_id VARCHAR(64) PRIMARY KEY,
                        player_name VARCHAR(64) NOT NULL,
                        credential_hash BYTEA UNIQUE NOT NULL,
                        created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
                    );
                    """.trimIndent()
                )
            }
        }
    }

    override suspend fun registerGuest(guest: AllianceGuest, token: String): Unit = withContext(Dispatchers.IO) {
        registerProfile(guest.id, guest.name, token)
    }

    override suspend fun findGuest(token: String): AllianceGuest? = withContext(Dispatchers.IO) {
        findProfileByToken(token)
    }

    fun registerProfile(playerId: String, playerName: String, token: String): Boolean {
        val safeId = sanitizePlayerId(playerId)
        val safeName = sanitizePlayerName(playerName)
        if (safeId.isEmpty() || token.isBlank()) return false
        val ds = dataSource
        if (ds != null) {
            return try {
                ds.connection.use { conn ->
                    conn.prepareStatement(
                        """
                        INSERT INTO verified_player_profiles (player_id, player_name, credential_hash)
                        VALUES (?, ?, ?)
                        ON CONFLICT (player_id) DO UPDATE SET player_name = EXCLUDED.player_name
                        """.trimIndent()
                    ).use { stmt ->
                        stmt.setString(1, safeId)
                        stmt.setString(2, safeName)
                        stmt.setBytes(3, digest(token))
                        stmt.executeUpdate()
                    }
                }
                true
            } catch (e: Exception) {
                logger.warn("Verified profile registration failed ({})", e.javaClass.simpleName)
                false
            }
        }
        if (inMemoryOnly) {
            synchronized(inMemoryLock) {
                inMemoryProfilesByHash[digestHex(token)] = AllianceGuest(safeId, safeName)
            }
            return true
        }
        return false
    }

    fun findProfileByToken(token: String): AllianceGuest? {
        if (token.isBlank()) return null
        val ds = dataSource
        if (ds != null) {
            val hash = digest(token)
            try {
                ds.connection.use { conn ->
                    conn.prepareStatement(
                        "SELECT player_id, player_name FROM verified_player_profiles WHERE credential_hash = ?"
                    ).use { stmt ->
                        stmt.setBytes(1, hash)
                        stmt.executeQuery().use { rs ->
                            if (rs.next()) {
                                return AllianceGuest(rs.getString(1), rs.getString(2))
                            }
                        }
                    }
                    // Fallback to legacy alliance_guests table so existing session tokens transfer seamlessly.
                    val legacy = runCatching {
                        conn.prepareStatement(
                            "SELECT player_id, player_name FROM alliance_guests WHERE credential_hash = ?"
                        ).use { stmt ->
                            stmt.setBytes(1, hash)
                            stmt.executeQuery().use { rs ->
                                if (rs.next()) AllianceGuest(rs.getString(1), rs.getString(2)) else null
                            }
                        }
                    }.getOrNull()
                    if (legacy != null) {
                        runCatching {
                            conn.prepareStatement(
                                """
                                INSERT INTO verified_player_profiles (player_id, player_name, credential_hash)
                                VALUES (?, ?, ?) ON CONFLICT DO NOTHING
                                """.trimIndent()
                            ).use { stmt ->
                                stmt.setString(1, legacy.id)
                                stmt.setString(2, legacy.name)
                                stmt.setBytes(3, hash)
                                stmt.executeUpdate()
                            }
                        }
                        return legacy
                    }
                }
            } catch (e: Exception) {
                logger.warn("Verified profile lookup failed ({})", e.javaClass.simpleName)
            }
            return null
        }
        if (inMemoryOnly) {
            synchronized(inMemoryLock) {
                return inMemoryProfilesByHash[digestHex(token)]
            }
        }
        return null
    }

    fun updatePlayerName(playerId: String, playerName: String) {
        val safeId = sanitizePlayerId(playerId)
        val safeName = sanitizePlayerName(playerName)
        if (safeId.isEmpty()) return
        val ds = dataSource
        if (ds != null) {
            try {
                ds.connection.use { conn ->
                    conn.prepareStatement(
                        "UPDATE verified_player_profiles SET player_name = ? WHERE player_id = ?"
                    ).use { stmt ->
                        stmt.setString(1, safeName)
                        stmt.setString(2, safeId)
                        stmt.executeUpdate()
                    }
                    conn.prepareStatement(
                        "UPDATE verified_leaderboard SET player_name = ?, updated_at = NOW() WHERE player_id = ?"
                    ).use { stmt ->
                        stmt.setString(1, safeName)
                        stmt.setString(2, safeId)
                        stmt.executeUpdate()
                    }
                }
            } catch (e: Exception) {
                logger.warn("Verified player name update failed ({})", e.javaClass.simpleName)
            }
            return
        }
        if (inMemoryOnly) {
            synchronized(inMemoryLock) {
                inMemoryEntries[safeId]?.let { existing ->
                    inMemoryEntries[safeId] = existing.copy(playerName = safeName)
                }
                val keysToUpdate = inMemoryProfilesByHash.entries.filter { it.value.id == safeId }.map { it.key }
                keysToUpdate.forEach { hash ->
                    inMemoryProfilesByHash[hash] = AllianceGuest(safeId, safeName)
                }
            }
        }
    }

    /** Server-authoritative write path called only by [com.karasuma.fivelinks.fivelinks_cmp.online.GameServer] on 1v1 match completion. */
    fun recordMatchOutcome(
        playerId: String,
        playerName: String,
        ratingDelta: Int,
        isWin: Boolean,
        sequencesDelta: Int = 0,
        snipesDelta: Int = 0,
    ): PlayerLeaderboardEntry? {
        val safeId = sanitizePlayerId(playerId)
        val safeName = sanitizePlayerName(playerName)
        if (safeId.isEmpty()) return null
        val safeSequences = sequencesDelta.coerceAtLeast(0)
        val safeSnipes = snipesDelta.coerceAtLeast(0)
        val winIncrement = if (isWin) 1 else 0

        val ds = dataSource
        if (ds != null) {
            try {
                ds.connection.use { conn ->
                    val prevAutoCommit = conn.autoCommit
                    conn.autoCommit = false
                    try {
                        var currentRating = INITIAL_RATING
                        var currentMatches = 0
                        var currentWins = 0
                        var currentSeq = 0
                        var currentSnipes = 0
                        conn.prepareStatement(
                            """
                            SELECT rating, matches_played, wins, sequences_completed, snipes_count
                            FROM verified_leaderboard
                            WHERE player_id = ?
                            FOR UPDATE
                            """.trimIndent()
                        ).use { stmt ->
                            stmt.setString(1, safeId)
                            stmt.executeQuery().use { rs ->
                                if (rs.next()) {
                                    currentRating = rs.getInt(1)
                                    currentMatches = rs.getInt(2)
                                    currentWins = rs.getInt(3)
                                    currentSeq = rs.getInt(4)
                                    currentSnipes = rs.getInt(5)
                                }
                            }
                        }
                        val nextRating = (currentRating + ratingDelta).coerceAtLeast(0)
                        val nextTier = RankTier.fromRating(nextRating)
                        val nextMatches = currentMatches + 1
                        val nextWins = currentWins + winIncrement
                        val nextSeq = currentSeq + safeSequences
                        val nextSnipes = currentSnipes + safeSnipes

                        conn.prepareStatement(
                            """
                            INSERT INTO verified_leaderboard
                                (player_id, player_name, rating, tier, matches_played, wins, sequences_completed, snipes_count, updated_at)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())
                            ON CONFLICT (player_id) DO UPDATE SET
                                player_name = EXCLUDED.player_name,
                                rating = EXCLUDED.rating,
                                tier = EXCLUDED.tier,
                                matches_played = EXCLUDED.matches_played,
                                wins = EXCLUDED.wins,
                                sequences_completed = EXCLUDED.sequences_completed,
                                snipes_count = EXCLUDED.snipes_count,
                                updated_at = NOW()
                            """.trimIndent()
                        ).use { stmt ->
                            stmt.setString(1, safeId)
                            stmt.setString(2, safeName)
                            stmt.setInt(3, nextRating)
                            stmt.setString(4, nextTier.name)
                            stmt.setInt(5, nextMatches)
                            stmt.setInt(6, nextWins)
                            stmt.setInt(7, nextSeq)
                            stmt.setInt(8, nextSnipes)
                            stmt.executeUpdate()
                        }
                        conn.commit()
                        return PlayerLeaderboardEntry(
                            playerId = safeId,
                            playerName = safeName,
                            rating = nextRating,
                            tier = nextTier,
                            matchesPlayed = nextMatches,
                            wins = nextWins,
                            sequencesCompleted = nextSeq,
                            snipesCount = nextSnipes,
                        )
                    } catch (e: Exception) {
                        runCatching { conn.rollback() }
                        throw e
                    } finally {
                        runCatching { conn.autoCommit = prevAutoCommit }
                    }
                }
            } catch (e: Exception) {
                logger.warn("Verified leaderboard write failed ({})", e.javaClass.simpleName)
                return null
            }
        }

        if (inMemoryOnly) {
            synchronized(inMemoryLock) {
                val existing = inMemoryEntries[safeId]
                val nextRating = ((existing?.rating ?: INITIAL_RATING) + ratingDelta).coerceAtLeast(0)
                val updated = PlayerLeaderboardEntry(
                    playerId = safeId,
                    playerName = safeName,
                    rating = nextRating,
                    tier = RankTier.fromRating(nextRating),
                    matchesPlayed = (existing?.matchesPlayed ?: 0) + 1,
                    wins = (existing?.wins ?: 0) + winIncrement,
                    sequencesCompleted = (existing?.sequencesCompleted ?: 0) + safeSequences,
                    snipesCount = (existing?.snipesCount ?: 0) + safeSnipes,
                )
                inMemoryEntries[safeId] = updated
                return updated
            }
        }
        return null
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
        if (inMemoryOnly) {
            synchronized(inMemoryLock) {
                if (inMemoryEntries.isEmpty()) {
                    return LeaderboardResponse(topPlayers = emptyList(), currentPlayer = null, totalPlayers = 0)
                }
                val sorted = inMemoryEntries.values
                    .sortedWith(compareByDescending<PlayerLeaderboardEntry> { it.rating }.thenByDescending { it.wins })
                    .mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }
                val top = sorted.take(safeLimit)
                val current = safePlayerId?.let { id -> sorted.firstOrNull { it.playerId == id } }
                return LeaderboardResponse(topPlayers = top, currentPlayer = current, totalPlayers = sorted.size)
            }
        }
        return LeaderboardResponse(topPlayers = emptyList(), currentPlayer = null, totalPlayers = 0)
    }

    private fun sanitizePlayerId(raw: String): String =
        raw.trim().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)

    private fun sanitizePlayerName(raw: String): String =
        raw.filterNot { it.isISOControl() }.trim().replace(Regex("\\s+"), " ").take(24).ifEmpty { "Người chơi" }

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

    companion object {
        const val INITIAL_RATING = 1000
    }
}
