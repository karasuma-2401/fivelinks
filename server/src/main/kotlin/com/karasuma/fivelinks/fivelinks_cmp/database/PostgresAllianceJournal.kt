package com.karasuma.fivelinks.fivelinks_cmp.database

import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEvent
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceMatch
import com.karasuma.fivelinks.fivelinks_cmp.domain.AlliancePrimary
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTurn
import com.karasuma.fivelinks.fivelinks_cmp.domain.PlayerId
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceReplay
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceMatchSummary
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceChallenge
import com.karasuma.fivelinks.fivelinks_cmp.protocol.CreateAllianceChallenge
import com.karasuma.fivelinks.fivelinks_cmp.protocol.challengePosition
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceReplayFrame
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceStats
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import com.karasuma.fivelinks.fivelinks_cmp.protocol.publicView
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.sql.Connection
import java.sql.SQLException
import java.util.UUID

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
            INSERT INTO alliance_matches (match_id, room_code, ruleset_id, ruleset_version, state_version, status, series_id)
            VALUES (?, ?, ?, ?, 0, 'ACTIVE', ?) ON CONFLICT (match_id) DO NOTHING
            """.trimIndent(),
        ).use {
            it.setObject(1, entry.matchId)
            it.setString(2, entry.roomCode)
            it.setString(3, state.rulesetId)
            it.setInt(4, state.rulesetVersion)
            it.setObject(5, entry.seriesId)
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
        prepareStatement("SELECT state_version, status FROM alliance_matches WHERE match_id = ? FOR UPDATE").use {
            it.setObject(1, entry.matchId)
            it.executeQuery().use { rows ->
                if (!rows.next()) throw AllianceJournalConflict("Match does not exist")
                val version = rows.getLong(1)
                val status = rows.getString(2)
                if (wasCommitted(entry)) return
                if (version != entry.expectedVersion || entry.state != null && status != "ACTIVE"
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

    internal suspend fun recentMatches(playerId: PlayerId): List<AllianceMatchSummary> = withContext(Dispatchers.IO) {
        pool.connection.use { connection ->
            connection.prepareStatement(
                """
                SELECT match_id, result.reason, result.winner_team, participant.team,
                       EXISTS (SELECT 1 FROM alliance_replay_shares share WHERE share.match_id = result.match_id),
                       match.series_id
                FROM alliance_match_participants participant
                JOIN alliance_match_results result USING (match_id)
                JOIN alliance_matches match USING (match_id)
                WHERE participant.player_id = ?
                ORDER BY result.finished_at DESC, match_id LIMIT 30
                """.trimIndent(),
            ).use { statement ->
                statement.setString(1, playerId)
                statement.executeQuery().use { rows ->
                    buildList {
                        while (rows.next()) add(AllianceMatchSummary(
                            rows.getString(1), rows.getString(2), rows.getString(3)?.let(Team::valueOf),
                            Team.valueOf(rows.getString(4)), rows.getBoolean(5), rows.getString(6),
                        ))
                    }
                }
            }
        }
    }

    internal suspend fun shareReplay(matchId: UUID, owner: PlayerId): Boolean = withContext(Dispatchers.IO) {
        pool.connection.use { connection ->
            connection.prepareStatement(
                """
                INSERT INTO alliance_replay_shares (match_id, shared_by)
                SELECT match_id, player_id FROM alliance_match_participants
                JOIN alliance_match_results USING (match_id)
                WHERE match_id = ? AND player_id = ?
                ON CONFLICT (match_id) DO UPDATE SET match_id = EXCLUDED.match_id
                """.trimIndent(),
            ).use { statement ->
                statement.setObject(1, matchId)
                statement.setString(2, owner)
                statement.executeUpdate() == 1
            }
        }
    }

    internal suspend fun replay(matchId: UUID, viewer: PlayerId?): AllianceReplay? {
        val permission = withContext(Dispatchers.IO) {
            pool.connection.use { connection ->
                connection.prepareStatement(
                    """
                    SELECT result.reason, participant.player_id, share.match_id IS NOT NULL
                    FROM alliance_match_results result
                    LEFT JOIN alliance_match_participants participant
                        ON participant.match_id = result.match_id AND participant.player_id = ?
                    LEFT JOIN alliance_replay_shares share ON share.match_id = result.match_id
                    WHERE result.match_id = ?
                    """.trimIndent(),
                ).use { statement ->
                    statement.setString(1, viewer)
                    statement.setObject(2, matchId)
                    statement.executeQuery().use { rows ->
                        if (!rows.next()) null else {
                            val owner = rows.getString(2)
                            if (owner != null || rows.getBoolean(3)) rows.getString(1) to owner else null
                        }
                    }
                }
            }
        } ?: return null
        val (reason, owner) = permission
        val frames = readCheckpoints(matchId).map { checkpoint ->
            val state = checkpoint.state
            AllianceReplayFrame(state.publicView(), checkpoint.events, owner?.let { state.game.hands[it]?.cards })
        }
        return AllianceReplay(matchId.toString(), reason, frames)
    }

    internal suspend fun createChallenge(matchId: UUID, creator: PlayerId, request: CreateAllianceChallenge): AllianceChallenge? =
        withContext(Dispatchers.IO) {
            if (!request.shareOwnHand || request.sourceVersion <= 0) return@withContext null
            pool.connection.use { connection ->
                val source = connection.prepareStatement(
                    """
                    SELECT receipt.payload, previous.snapshot
                    FROM alliance_command_receipts receipt
                    JOIN alliance_match_results result ON result.match_id = receipt.match_id
                    JOIN alliance_match_versions previous
                        ON previous.match_id = receipt.match_id AND previous.state_version = receipt.state_version - 1
                    WHERE receipt.match_id = ? AND receipt.actor_id = ? AND receipt.state_version = ?
                        AND receipt.error IS NULL
                    """.trimIndent(),
                ).use { statement ->
                    statement.setObject(1, matchId)
                    statement.setString(2, creator)
                    statement.setLong(3, request.sourceVersion)
                    statement.executeQuery().use { rows ->
                        if (!rows.next()) null else ProtocolJson.decodeFromString<AllianceTurn>(rows.getString(1)) to
                            ProtocolJson.decodeFromString<AllianceMatch>(rows.getString(2))
                    }
                } ?: return@withContext null
                val (turn, checkpoint) = source
                val witness = turn.primary ?: return@withContext null
                if (checkpoint.game.currentPlayer.id != creator || checkpoint.stateVersion != turn.expectedStateVersion) {
                    return@withContext null
                }
                val id = UUID.randomUUID()
                val candidate = checkpoint.challengePosition(id.toString(), request.goal, turn.contribution)
                    ?.takeIf { it.evaluate(witness)?.solved == true } ?: return@withContext null
                connection.prepareStatement(
                    """
                    INSERT INTO alliance_challenges (challenge_id, source_match_id, creator_id, source_version, goal, public_payload, witness)
                    VALUES (?, ?, ?, ?, ?, ?::jsonb, ?::jsonb)
                    ON CONFLICT (source_match_id, creator_id, source_version, goal) DO UPDATE SET goal = EXCLUDED.goal
                    RETURNING public_payload
                    """.trimIndent(),
                ).use { statement ->
                    statement.setObject(1, id)
                    statement.setObject(2, matchId)
                    statement.setString(3, creator)
                    statement.setLong(4, request.sourceVersion)
                    statement.setString(5, request.goal.name)
                    statement.setString(6, ProtocolJson.encodeToString(candidate))
                    statement.setString(7, ProtocolJson.encodeToString<AlliancePrimary>(witness))
                    statement.executeQuery().use { rows ->
                        check(rows.next())
                        ProtocolJson.decodeFromString<AllianceChallenge>(rows.getString(1))
                    }
                }
            }
        }

    internal suspend fun challenge(id: UUID): AllianceChallenge? =
        challengeColumn(id, reveal = false)?.let { ProtocolJson.decodeFromString<AllianceChallenge>(it) }

    internal suspend fun revealChallenge(id: UUID): AlliancePrimary? =
        challengeColumn(id, reveal = true)?.let { ProtocolJson.decodeFromString<AlliancePrimary>(it) }

    private suspend fun challengeColumn(id: UUID, reveal: Boolean): String? = withContext(Dispatchers.IO) {
        pool.connection.use { connection ->
            val column = if (reveal) "witness" else "public_payload"
            connection.prepareStatement("SELECT $column FROM alliance_challenges WHERE challenge_id = ?").use { statement ->
                statement.setObject(1, id)
                statement.executeQuery().use { rows -> if (rows.next()) rows.getString(1) else null }
            }
        }
    }

    /** Full checkpoints for private replay verification. Callers must never return them directly to clients. */
    internal suspend fun readCheckpoints(matchId: UUID): List<JournalCheckpoint> = withContext(Dispatchers.IO) {
        pool.connection.use { connection ->
            connection.prepareStatement(
                """
                SELECT snapshot, events, cause, actor_id
                FROM alliance_match_versions WHERE match_id = ? ORDER BY state_version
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

    companion object {
        private const val LEASE_LOCK = 1179208773L
        private val migrations = listOf(
            "V001__match_ledger.sql", "V002__guest_identity.sql", "V003__replay_shares.sql", "V004__challenges.sql",
            "V005__series.sql",
        )

        private fun digest(value: String): ByteArray = MessageDigest.getInstance("SHA-256").digest(value.encodeToByteArray())

        fun fromEnvironment(): PostgresAllianceJournal? {
            val jdbcUrl = System.getenv("ALLIANCE_DATABASE_JDBC_URL")?.takeIf { it.isNotBlank() } ?: return null
            return open(jdbcUrl, System.getenv("ALLIANCE_DATABASE_USER"), System.getenv("ALLIANCE_DATABASE_PASSWORD"))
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
                    connectionTimeout = 4000
                    addDataSourceProperty("socketTimeout", "8")
                    addDataSourceProperty("connectTimeout", "4")
                })
                pool = dataSource
                val connection = dataSource.connection
                lease = connection
                connection.prepareStatement("SELECT pg_try_advisory_lock(?)").use {
                    it.setLong(1, LEASE_LOCK)
                    it.executeQuery().use { rows ->
                        check(rows.next() && rows.getBoolean(1)) { "Alliance journal already has a writer" }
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
                throw IllegalStateException("Cannot open Alliance PostgreSQL journal (${e.javaClass.simpleName})")
            }
        }

        private fun Connection.migrate() {
            createStatement().use { statement ->
                statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS alliance_schema_history (version integer PRIMARY KEY)",
                )
                val version = statement.executeQuery("SELECT COALESCE(MAX(version), 0) FROM alliance_schema_history")
                    .use { rows -> check(rows.next()); rows.getInt(1) }
                check(version <= migrations.size) { "Alliance journal schema is newer than this server" }
                for (index in version until migrations.size) {
                    val migration = checkNotNull(PostgresAllianceJournal::class.java.getResourceAsStream("/db/alliance/${migrations[index]}"))
                        .bufferedReader().use { it.readText() }
                    statement.execute(migration)
                    statement.executeUpdate("INSERT INTO alliance_schema_history (version) VALUES (${index + 1})")
                }
            }
        }
    }
}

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
