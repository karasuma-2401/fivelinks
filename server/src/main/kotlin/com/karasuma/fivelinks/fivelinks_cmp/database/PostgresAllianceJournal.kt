package com.karasuma.fivelinks.fivelinks_cmp.database

import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEvent
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceMatch
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTurn
import com.karasuma.fivelinks.fivelinks_cmp.domain.PlayerId
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceStats
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductEvent
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductEventName
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductContext
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import java.security.MessageDigest
import java.sql.Connection
import java.sql.SQLException
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

internal data class AllianceRetentionResult(val replaysExpired: Int, val eventsDeleted: Int)

class PostgresAllianceJournal private constructor(
    private val pool: HikariDataSource,
    private val lease: Connection,
    private val generation: Long,
) : AllianceJournal, AllianceGuestDirectory {
    override suspend fun registerGuest(guest: AllianceGuest, token: String): Unit = withContext(Dispatchers.IO) {
        pool.connection.use { connection ->
            connection.prepareStatement(
                "INSERT INTO alliance_guests (player_id, player_name, credential_hash) VALUES (?, ?, ?)",
            ).use {
                it.setString(1, guest.id)
                it.setString(2, guest.name)
                it.setBytes(3, digest(token))
                it.executeUpdate()
            }
        }
    }

    override suspend fun findGuest(token: String): AllianceGuest? = withContext(Dispatchers.IO) {
        pool.connection.use { connection ->
            connection.prepareStatement("SELECT player_id, player_name FROM alliance_guests WHERE credential_hash = ?").use {
                it.setBytes(1, digest(token))
                it.executeQuery().use { rows ->
                    if (rows.next()) AllianceGuest(rows.getString(1), rows.getString(2)) else null
                }
            }
        }
    }

    override suspend fun write(entry: AllianceJournalWrite) = withContext(Dispatchers.IO) {
        try {
            pool.connection.use { connection ->
                connection.transaction {
                    requireWriter()
                    if (wasCommitted(entry)) return@transaction
                    if (entry.expectedVersion == null) createMatch(entry) else lockMatch(entry)
                    // A duplicate may have committed while this transaction waited on the match row.
                    if (wasCommitted(entry)) return@transaction
                    entry.state?.let { state ->
                        appendVersion(entry, state)
                        if (state.game.isGameOver) recordResult(entry.matchId, state)
                    }
                    entry.command?.let { recordCommand(entry.matchId, it) }
                    recordTurnEvents(entry)
                    prepareStatement("INSERT INTO alliance_journal_commits (write_id, match_id) VALUES (?, ?)").use {
                        it.setObject(1, entry.writeId)
                        it.setObject(2, entry.matchId)
                        it.executeUpdate()
                    }
                    Unit
                }
            }
        } catch (e: SQLException) {
            if (e.sqlState == "23505") throw AllianceJournalConflict("Duplicate journal identity")
            throw e
        }
    }

    private fun Connection.requireWriter() {
        createStatement().use { statement ->
            statement.executeQuery("SELECT generation FROM alliance_journal_writer WHERE singleton FOR SHARE").use { rows ->
                if (!rows.next() || rows.getLong(1) != generation) {
                    throw AllianceJournalConflict("Another server owns the Alliance journal")
                }
            }
        }
    }

    private fun Connection.wasCommitted(entry: AllianceJournalWrite): Boolean =
        prepareStatement("SELECT match_id FROM alliance_journal_commits WHERE write_id = ?").use {
            it.setObject(1, entry.writeId)
            it.executeQuery().use receipt@{ rows ->
                if (!rows.next()) return@receipt false
                if (rows.getObject(1, UUID::class.java) != entry.matchId) {
                    throw AllianceJournalConflict("Journal write ID belongs to another match")
                }
                true
            }
        }

    private fun Connection.createMatch(entry: AllianceJournalWrite) {
        val state = checkNotNull(entry.state)
        val inserted = prepareStatement(
            """
            INSERT INTO alliance_matches (match_id, room_code, ruleset_id, ruleset_version, state_version, status)
            VALUES (?, ?, ?, ?, 0, 'ACTIVE') ON CONFLICT (match_id) DO NOTHING
            """.trimIndent(),
        ).use {
            it.setObject(1, entry.matchId)
            it.setString(2, entry.roomCode)
            it.setString(3, state.rulesetId)
            it.setInt(4, state.rulesetVersion)
            it.executeUpdate() == 1
        }
        if (!inserted) {
            if (wasCommitted(entry)) return
            throw AllianceJournalConflict("Match already exists")
        }
        prepareStatement(
            "INSERT INTO alliance_match_participants (match_id, player_id, seat, team) VALUES (?, ?, ?, ?)",
        ).use { statement ->
            state.game.players.forEachIndexed { index, player ->
                statement.setObject(1, entry.matchId)
                statement.setString(2, player.id)
                statement.setInt(3, index)
                statement.setString(4, player.team.name)
                statement.addBatch()
            }
            statement.executeBatch()
        }
    }

    private fun Connection.lockMatch(entry: AllianceJournalWrite) {
        prepareStatement("SELECT state_version, status, replay_expired_at FROM alliance_matches WHERE match_id = ? FOR UPDATE").use {
            it.setObject(1, entry.matchId)
            it.executeQuery().use { rows ->
                if (!rows.next()) throw AllianceJournalConflict("Match does not exist")
                val version = rows.getLong(1)
                val status = rows.getString(2)
                if (wasCommitted(entry)) return
                if (rows.getTimestamp(3) != null || version != entry.expectedVersion || entry.state != null && status != "ACTIVE"
                ) throw AllianceJournalConflict("Journal match version or status changed")
            }
        }
    }

    private fun Connection.appendVersion(entry: AllianceJournalWrite, state: AllianceMatch) {
        prepareStatement(
            """
            INSERT INTO alliance_match_versions
                (match_id, state_version, turn_number, cause, actor_id, snapshot, events)
            VALUES (?, ?, ?, ?, ?, ?::jsonb, ?::jsonb)
            """.trimIndent(),
        ).use {
            it.setObject(1, entry.matchId)
            it.setLong(2, state.stateVersion)
            it.setInt(3, state.game.turnNumber)
            it.setString(4, entry.cause.name)
            it.setString(5, entry.actorId)
            it.setString(6, ProtocolJson.encodeToString<AllianceMatch>(state))
            it.setString(7, ProtocolJson.encodeToString<List<AllianceEvent>>(entry.events))
            it.executeUpdate()
        }
        prepareStatement("UPDATE alliance_matches SET state_version = ?, status = ? WHERE match_id = ?").use {
            it.setLong(1, state.stateVersion)
            val status = when {
                state.endReason?.isNoContest() == true -> "ABORTED"
                state.game.isGameOver -> "FINISHED"
                else -> "ACTIVE"
            }
            it.setString(2, status)
            it.setObject(3, entry.matchId)
            it.executeUpdate()
        }
    }

    private fun Connection.recordCommand(matchId: UUID, command: JournalCommand) {
        val payload = ProtocolJson.encodeToString(command.turn)
        prepareStatement(
            """
            INSERT INTO alliance_command_receipts
                (match_id, actor_id, command_id, state_version, payload_hash, payload, error)
            VALUES (?, ?, ?, ?, ?, ?::jsonb, ?)
            """.trimIndent(),
        ).use {
            it.setObject(1, matchId)
            it.setString(2, command.actorId)
            it.setString(3, command.commandId)
            it.setLong(4, command.resultVersion)
            it.setBytes(5, digest(payload))
            it.setString(6, payload)
            it.setString(7, command.error?.name)
            it.executeUpdate()
        }
    }

    private fun Connection.recordResult(matchId: UUID, state: AllianceMatch) {
        val reason = checkNotNull(state.endReason)
        prepareStatement(
            "INSERT INTO alliance_match_results (match_id, state_version, winner_team, reason, no_contest) VALUES (?, ?, ?, ?, ?)",
        ).use {
            it.setObject(1, matchId)
            it.setLong(2, state.stateVersion)
            it.setString(3, state.game.winner?.name)
            it.setString(4, reason.name)
            it.setBoolean(5, reason.isNoContest())
            it.executeUpdate()
        }
    }

    private fun Connection.recordTurnEvents(entry: AllianceJournalWrite) {
        val state = entry.state ?: return
        val names = buildList {
            if (entry.cause == AllianceWriteCause.START) add(ProductEventName.MATCH_STARTED)
            if (entry.cause == AllianceWriteCause.SUBMIT) add(ProductEventName.TURN_COMMITTED)
            entry.events.forEach { event ->
                when (event) {
                    is AllianceEvent.ContributionPlaced -> add(ProductEventName.SUPPORT_CONTRIBUTED)
                    is AllianceEvent.SupportConsumed -> add(ProductEventName.SUPPORT_CONSUMED)
                    is AllianceEvent.SupportReturned -> add(ProductEventName.SUPPORT_RETURNED)
                    is AllianceEvent.PlayerTimedOut -> add(ProductEventName.TIMEOUT)
                    is AllianceEvent.MatchFinished -> add(ProductEventName.MATCH_FINISHED)
                    else -> Unit
                }
            }
        }
        names.forEachIndexed { index, name ->
            insertProductEvent(ProductEvent(
                "${entry.writeId}:$index", name, ProductContext.LIVE, serverBuildId,
                entry.matchId.toString(), rulesetId = state.rulesetId, rulesetVersion = state.rulesetVersion,
            ), "server")
        }
    }

    internal suspend fun recordProductEvent(event: ProductEvent, source: String): Unit = withContext(Dispatchers.IO) {
        require(source == "server" || source == "client" && event.isValidClientEvent())
        pool.connection.use { it.insertProductEvent(event, source) }
    }

    private fun Connection.insertProductEvent(event: ProductEvent, source: String) {
        prepareStatement(
            """
            INSERT INTO alliance_product_events (source, event_id, name, context, build_id, ruleset_id, ruleset_version, content_id, step)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (source, event_id) DO NOTHING
            """.trimIndent(),
        ).use {
            it.setString(1, source)
            it.setString(2, event.eventId)
            it.setString(3, event.name.name)
            it.setString(4, event.context.name)
            it.setString(5, event.buildId)
            it.setString(6, event.rulesetId)
            it.setInt(7, event.rulesetVersion)
            it.setString(8, event.contentId)
            it.setObject(9, event.step)
            it.executeUpdate()
        }
    }

    internal suspend fun stats(playerId: PlayerId): AllianceStats = withContext(Dispatchers.IO) {
        pool.connection.use { connection ->
            connection.prepareStatement(
                """
                SELECT count(*) FILTER (WHERE result.winner_team = participant.team),
                       count(*) FILTER (WHERE result.winner_team <> participant.team),
                       count(*) FILTER (WHERE result.winner_team IS NULL)
                FROM alliance_match_participants participant
                JOIN alliance_match_results result USING (match_id)
                WHERE participant.player_id = ? AND NOT result.no_contest
                """.trimIndent(),
            ).use { statement ->
                statement.setString(1, playerId)
                statement.executeQuery().use { rows ->
                    check(rows.next())
                    AllianceStats(playerId, rows.getLong(1), rows.getLong(2), rows.getLong(3))
                }
            }
        }
    }

    /** Full checkpoints for server-private ledger verification. Callers must never return them directly to clients. */
    internal suspend fun readCheckpoints(matchId: UUID): List<JournalCheckpoint> = withContext(Dispatchers.IO) {
        pool.connection.use { connection ->
            connection.prepareStatement(
                """
                SELECT snapshot, events, cause, actor_id
                FROM alliance_match_versions WHERE match_id = ? AND snapshot IS NOT NULL ORDER BY state_version
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(1, matchId)
                statement.executeQuery().use { rows ->
                    buildList {
                        while (rows.next()) add(JournalCheckpoint(
                            ProtocolJson.decodeFromString<AllianceMatch>(rows.getString(1)),
                            ProtocolJson.decodeFromString<List<AllianceEvent>>(rows.getString(2)),
                            AllianceWriteCause.valueOf(rows.getString(3)), rows.getString(4),
                        ))
                    }
                }
            }
        }
    }

    override fun close() {
        try {
            lease.close()
        } finally {
            pool.close()
        }
    }

    /** Removes private payloads in bounded transactions while preserving match results and foreign keys. */
    internal suspend fun expireReplays(retentionDays: Int, now: Instant = Instant.now()): AllianceRetentionResult = withContext(Dispatchers.IO) {
        require(retentionDays > 0)
        pool.connection.use { connection ->
            connection.transaction {
                requireWriter()
                val matches = prepareStatement(
                    """
                    SELECT match.match_id FROM alliance_matches match
                    JOIN alliance_match_results result USING (match_id)
                    WHERE match.status <> 'ACTIVE' AND match.replay_expired_at IS NULL AND result.finished_at < ?
                    ORDER BY result.finished_at, match.match_id LIMIT 100 FOR UPDATE OF match SKIP LOCKED
                    """.trimIndent(),
                ).use { statement ->
                    statement.setTimestamp(1, java.sql.Timestamp.from(now.minus(retentionDays.toLong(), ChronoUnit.DAYS)))
                    statement.executeQuery().use { rows -> buildList { while (rows.next()) add(rows.getObject(1, UUID::class.java)) } }
                }
                for (matchId in matches) {
                    for (sql in listOf(
                        "DELETE FROM alliance_command_receipts WHERE match_id = ?",
                        "DELETE FROM alliance_journal_commits WHERE match_id = ?",
                        "UPDATE alliance_challenges SET public_payload = NULL, witness = NULL WHERE source_match_id = ?",
                        "UPDATE alliance_match_versions SET snapshot = NULL, events = '[]'::jsonb WHERE match_id = ?",
                        "UPDATE alliance_matches SET replay_expired_at = clock_timestamp() WHERE match_id = ?",
                    )) {
                        prepareStatement(sql).use { statement ->
                            statement.setObject(1, matchId)
                            statement.executeUpdate()
                        }
                    }
                }
                val eventsDeleted = prepareStatement("""
                    DELETE FROM alliance_product_events WHERE (source, event_id) IN
                        (SELECT source, event_id FROM alliance_product_events WHERE recorded_at < ? ORDER BY recorded_at LIMIT 1000)
                """.trimIndent()).use {
                    it.setTimestamp(1, java.sql.Timestamp.from(now.minus(retentionDays.toLong(), ChronoUnit.DAYS)))
                    it.executeUpdate()
                }
                AllianceRetentionResult(matches.size, eventsDeleted)
            }
        }
    }

    companion object {
        private val logger = LoggerFactory.getLogger(PostgresAllianceJournal::class.java)
        private const val LEASE_LOCK = 1179208773L
        internal val serverBuildId = (System.getenv("RENDER_GIT_COMMIT") ?: System.getenv("GITHUB_SHA") ?: "development")
            .takeIf { it.matches(Regex("[a-zA-Z0-9._-]{1,80}")) } ?: "development"
        private val migrations = listOf(
            "V001__match_ledger.sql", "V002__guest_identity.sql", "V003__replay_shares.sql", "V004__challenges.sql",
            "V005__series.sql",
            "V006__replay_retention.sql",
            "V007__product_events.sql",
        )

        private fun digest(value: String): ByteArray = MessageDigest.getInstance("SHA-256").digest(value.encodeToByteArray())

        fun fromEnvironment(): PostgresAllianceJournal? {
            val config = connectionFromEnvironment(System::getenv) ?: return null
            return openOrNull(config)
        }

        internal fun openOrNull(
            config: PostgresConnectionConfig,
            opener: (String, String?, String?) -> PostgresAllianceJournal = ::open,
        ): PostgresAllianceJournal? = try {
            opener(config.jdbcUrl, config.username, config.password)
        } catch (e: Exception) {
            // During zero-downtime rolling deploys (e.g. Render), the previous container holds
            // the PostgreSQL advisory writer lease until the new instance passes /health.
            // Degrade gracefully instead of crashing startup and deadlocking the deploy.
            logger.warn(
                "Alliance PostgreSQL journal unavailable at startup ({}: {}); continuing without Alliance journal",
                e.javaClass.simpleName,
                e.message ?: "unknown",
            )
            null
        }

        internal fun connectionFromEnvironment(getenv: (String) -> String?): PostgresConnectionConfig? {
            val overrideUrl = getenv("ALLIANCE_DATABASE_JDBC_URL")?.takeIf { it.isNotBlank() }
            if (overrideUrl != null) {
                return PostgresConnectionConfig(
                    overrideUrl,
                    getenv("ALLIANCE_DATABASE_USER"),
                    getenv("ALLIANCE_DATABASE_PASSWORD"),
                )
            }

            val sharedUrl = sharedPostgresUrl(getenv)
            if (sharedUrl != null) return parsePostgresUrl(sharedUrl, directNeon = true)

            check(!getenv("ALLIANCE_REQUIRE_PERSISTENCE").equals("true", ignoreCase = true)) {
                "DATABASE_URL or NEON_DATABASE_URL is required when ALLIANCE_REQUIRE_PERSISTENCE is enabled"
            }
            return null
        }

        internal fun open(jdbcUrl: String, user: String?, password: String?): PostgresAllianceJournal {
            require(jdbcUrl.startsWith("jdbc:postgresql:")) { "Alliance journal requires a PostgreSQL JDBC URL" }
            var pool: HikariDataSource? = null
            var lease: Connection? = null
            try {
                val dataSource = HikariDataSource(HikariConfig().apply {
                    this.jdbcUrl = jdbcUrl
                    if (user != null) username = user
                    if (password != null) this.password = password
                    poolName = "AllianceJournal"
                    maximumPoolSize = 5
                    minimumIdle = 0
                    connectionTimeout = 8000
                    addDataSourceProperty("socketTimeout", "15")
                    addDataSourceProperty("connectTimeout", "8")
                })
                pool = dataSource
                val connection = dataSource.connection
                lease = connection
                connection.prepareStatement("SELECT pg_try_advisory_lock(?)").use {
                    it.setLong(1, LEASE_LOCK)
                    it.executeQuery().use { rows ->
                        if (!rows.next() || !rows.getBoolean(1)) {
                            throw JournalStartupException("Alliance journal already has a writer")
                        }
                    }
                }
                val generation = connection.transaction {
                    migrate()
                    val next = createStatement().use { statement ->
                        statement.executeQuery(
                            """
                            INSERT INTO alliance_journal_writer (singleton, generation) VALUES (true, 1)
                            ON CONFLICT (singleton) DO UPDATE SET generation = alliance_journal_writer.generation + 1
                            RETURNING generation
                            """.trimIndent(),
                        ).use { rows -> check(rows.next()); rows.getLong(1) }
                    }
                    // A previous process's monotonic turn deadlines are invalid after restart.
                    createStatement().use {
                        it.executeUpdate(
                            """
                            WITH interrupted AS (
                                UPDATE alliance_matches SET status = 'ABORTED' WHERE status = 'ACTIVE'
                                RETURNING match_id, state_version
                            )
                            INSERT INTO alliance_match_results (match_id, state_version, reason, no_contest)
                            SELECT match_id, state_version, 'ABORTED_SERVER', true FROM interrupted
                            """.trimIndent(),
                        )
                    }
                    next
                }
                return PostgresAllianceJournal(dataSource, connection, generation)
            } catch (e: Exception) {
                runCatching { lease?.close() }
                runCatching { pool?.close() }
                // URLs and driver messages may contain credential information.
                if (e is JournalStartupException) throw e
                val sqlState = (e as? SQLException)?.sqlState
                val failure = sqlState?.let { "SQLSTATE $it" } ?: e.javaClass.simpleName
                throw IllegalStateException("Cannot open Alliance PostgreSQL journal ($failure)")
            }
        }

        private fun Connection.migrate() {
            createStatement().use { statement ->
                statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS alliance_schema_history (version integer PRIMARY KEY)",
                )
                val version = statement.executeQuery("SELECT COALESCE(MAX(version), 0) FROM alliance_schema_history")
                    .use { rows -> check(rows.next()); rows.getInt(1) }
                if (version > migrations.size) {
                    throw JournalStartupException("Alliance journal schema is newer than this server")
                }
                for (index in version until migrations.size) {
                    val migration = (PostgresAllianceJournal::class.java.getResourceAsStream("/db/alliance/${migrations[index]}")
                        ?: throw JournalStartupException("Alliance migration resource is missing: ${migrations[index]}"))
                        .bufferedReader().use { it.readText() }
                    statement.execute(migration)
                    statement.executeUpdate("INSERT INTO alliance_schema_history (version) VALUES (${index + 1})")
                }
            }
        }
    }
}

private class JournalStartupException(message: String) : IllegalStateException(message)

internal data class JournalCheckpoint(
    val state: AllianceMatch,
    val events: List<AllianceEvent>,
    val cause: AllianceWriteCause,
    val actorId: PlayerId?,
)

private inline fun <T> Connection.transaction(block: Connection.() -> T): T {
    autoCommit = false
    try {
        val result = block()
        commit()
        return result
    } catch (failure: Exception) {
        try {
            rollback()
        } catch (rollbackFailure: SQLException) {
            failure.addSuppressed(rollbackFailure)
        }
        throw failure
    } finally {
        autoCommit = true
    }
}
