package com.karasuma.fivelinks.fivelinks_cmp.database

import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEndReason
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEngine
import com.karasuma.fivelinks.fivelinks_cmp.domain.AlliancePrimary
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceScenarios
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTransition
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTurn
import com.karasuma.fivelinks.fivelinks_cmp.domain.BoardPosition
import com.karasuma.fivelinks.fivelinks_cmp.domain.Player
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.module
import com.karasuma.fivelinks.fivelinks_cmp.online.GameServer
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineConfig
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceCommandError
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceStats
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductContext
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductEvent
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductEventName
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import org.junit.Assume.assumeTrue
import java.sql.DriverManager
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PostgresAllianceJournalTest {
    @Test
    fun guestIdentityStatsAndRemovedContentRoutesSurviveRestart() = runBlocking {
        val url = testUrl()
        val user = System.getenv("ALLIANCE_TEST_DATABASE_USER") ?: "alliance_test"
        val password = System.getenv("ALLIANCE_TEST_DATABASE_PASSWORD")
        val players = List(4) { Player("p_${UUID.randomUUID()}", "Player $it", if (it % 2 == 0) Team.RED else Team.BLUE) }
        val before = AllianceScenarios.doubleSequence(players)
        val actor = before.game.currentPlayer
        val token = UUID.randomUUID().toString().replace("-", "")
        val guest = AllianceGuest(actor.id, actor.name)
        val turn = AllianceTurn(0, before.game.turnNumber, primary = AlliancePrimary.TeamCraftPlace(
            before.game.handOf(actor).cards.first(), BoardPosition(4, 4),
        ))
        val won = assertIs<AllianceTransition>(AllianceEngine.submit(before, actor.id, turn))
        val id = UUID.randomUUID()
        PostgresAllianceJournal.open(url, user, password).use { journal ->
            journal.registerGuest(guest, token)
            journal.write(AllianceJournalWrite(id, "QA1234", AllianceWriteCause.START, null, before))
            journal.write(AllianceJournalWrite(id, "QA1234", AllianceWriteCause.SUBMIT, 0, won.match, won.events,
                actor.id, JournalCommand(actor.id, "win", turn, 1)))
        }
        PostgresAllianceJournal.open(url, user, password).use { journal ->
            assertEquals(guest, journal.findGuest(token))
            assertNull(journal.findGuest(token.reversed()))
            assertEquals(1L, journal.stats(actor.id).wins)
            assertEquals(1L, journal.stats(players[1].id).losses)
            testApplication {
                application {
                    val config = OnlineConfig(allowedOrigins = setOf("https://client.example"))
                    module(config = config, gameServer = GameServer(this, config, allianceJournal = journal),
                        database = LeaderboardDatabase(inMemoryOnly = true))
                }
                val stats = client.get("/api/alliance/stats/${actor.id}")
                assertEquals(HttpStatusCode.OK, stats.status)
                assertEquals(1L, ProtocolJson.decodeFromString<AllianceStats>(stats.bodyAsText()).wins)
                assertFalse(token in stats.bodyAsText())
                assertEquals(HttpStatusCode.Forbidden, client.get("/api/alliance/stats/${actor.id}") {
                    header(HttpHeaders.Origin, "https://other.example")
                }.status)
                for (path in listOf("/replays", "/replays/$id", "/challenges/$id")) {
                    assertEquals(HttpStatusCode.NotFound, client.get("/api/alliance$path").status)
                }
                for (path in listOf("/replays/$id/share", "/replays/$id/challenges", "/challenges/$id/reveal")) {
                    assertEquals(HttpStatusCode.NotFound, client.post("/api/alliance$path").status)
                }
                val event = ProductEvent(UUID.randomUUID().toString().replace("-", ""), ProductEventName.ONBOARDING_STEP_COMPLETED,
                    ProductContext.TUTORIAL, "qa-test", step = 1, rulesetId = "tutorial_v1")
                repeat(2) {
                    assertEquals(HttpStatusCode.NoContent, client.post("/api/alliance/events") {
                        contentType(ContentType.Application.Json)
                        setBody(ProtocolJson.encodeToString(event))
                    }.status)
                }
                assertEquals(HttpStatusCode.BadRequest, client.post("/api/alliance/events") {
                    contentType(ContentType.Application.Json)
                    setBody(ProtocolJson.encodeToString(event.copy(name = ProductEventName.MATCH_FINISHED, context = ProductContext.LIVE)))
                }.status)
                assertEquals(HttpStatusCode.PayloadTooLarge, client.post("/api/alliance/events") { setBody("x".repeat(4097)) }.status)
                DriverManager.getConnection(url, user, password).use { connection ->
                    connection.prepareStatement("SELECT count(*) FROM alliance_product_events WHERE source = 'client' AND event_id = ?").use {
                        it.setString(1, event.eventId)
                        it.executeQuery().use { rows ->
                            check(rows.next())
                            assertEquals(1, rows.getInt(1))
                        }
                    }
                }
            }
        }
    }

    @Test
    fun retentionPurgesPrivatePayloadsPreservesScoresAndActiveMatches() = runBlocking<Unit> {
        val url = testUrl()
        val user = System.getenv("ALLIANCE_TEST_DATABASE_USER") ?: "alliance_test"
        val password = System.getenv("ALLIANCE_TEST_DATABASE_PASSWORD")
        val first = startedWrite()
        val active = startedWrite()
        val before = checkNotNull(first.state)
        val actor = before.game.currentPlayer
        val finished = assertIs<AllianceTransition>(AllianceEngine.forfeit(before, actor.id))
        PostgresAllianceJournal.open(url, user, password).use { journal ->
            journal.write(first)
            journal.write(active)
            journal.write(AllianceJournalWrite(first.matchId, first.roomCode, AllianceWriteCause.SURRENDER, 0,
                finished.match, finished.events, actor.id))
            val score = journal.stats(actor.id)
            assertEquals(0, journal.expireReplays(90).replaysExpired)
            DriverManager.getConnection(url, user, password).use { connection ->
                connection.prepareStatement("UPDATE alliance_match_results SET finished_at = clock_timestamp() - interval '91 days' WHERE match_id = ?").use {
                    it.setObject(1, first.matchId)
                    it.executeUpdate()
                }
            }
            assertEquals(1, journal.expireReplays(90).replaysExpired)
            assertEquals(0, journal.expireReplays(90).replaysExpired)
            assertEquals(score, journal.stats(actor.id))
            assertTrue(journal.readCheckpoints(first.matchId).isEmpty())
            assertEquals(listOf(active.state), journal.readCheckpoints(active.matchId).map { it.state })
            assertFailsWith<AllianceJournalConflict> { journal.write(first) }
        }
    }

    private fun testUrl(): String {
        val configured = System.getenv("ALLIANCE_TEST_JDBC_URL")
        assumeTrue("An isolated loopback PostgreSQL test instance is required", configured != null)
        val url = checkNotNull(configured)
        require(Regex("jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/[a-zA-Z0-9_]+").matches(url))
        return url
    }

    @Test
    fun transactionsAreIdempotentAndRestartAbortsOnlyUnfinishedMatches() = runBlocking {
        val configured = System.getenv("ALLIANCE_TEST_JDBC_URL")
        assumeTrue("An isolated loopback PostgreSQL test instance is required", configured != null)
        val url = checkNotNull(configured)
        require(Regex("jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/[a-zA-Z0-9_]+").matches(url))
        val user = System.getenv("ALLIANCE_TEST_DATABASE_USER") ?: "alliance_test"
        val password = System.getenv("ALLIANCE_TEST_DATABASE_PASSWORD")
        val first = startedWrite()
        val interrupted = startedWrite()
        val initial = checkNotNull(first.state)
        val actor = initial.game.currentPlayer.id
        val turn = AllianceTurn(0, 0, primary = AllianceEngine.legalPrimaries(initial, actor).first())
        val played = assertIs<AllianceTransition>(AllianceEngine.submit(initial, actor, turn))
        val command = JournalCommand(actor, "turn-1", turn, 1)
        val accepted = AllianceJournalWrite(
            first.matchId, first.roomCode, AllianceWriteCause.SUBMIT, 0, played.match, played.events, actor, command,
        )
        val actorTwo = played.match.game.currentPlayer.id
        val nextTurn = AllianceTurn(1, 1, primary = AllianceEngine.legalPrimaries(played.match, actorTwo).first())
        val next = assertIs<AllianceTransition>(AllianceEngine.submit(played.match, actorTwo, nextTurn))
        val rejected = AllianceJournalWrite(
            first.matchId, first.roomCode, AllianceWriteCause.SUBMIT, 1, null, actorId = actorTwo,
            command = JournalCommand(actorTwo, "duplicate", nextTurn.copy(primary = null), 1, AllianceCommandError.PRIMARY_REQUIRED),
        )
        val conflict = AllianceJournalWrite(
            first.matchId, first.roomCode, AllianceWriteCause.SUBMIT, 1, next.match, next.events, actorTwo,
            JournalCommand(actorTwo, "duplicate", nextTurn, 2),
        )
        val finished = assertIs<AllianceTransition>(AllianceEngine.forfeit(played.match, actorTwo))

        PostgresAllianceJournal.open(url, user, password).use { journal ->
            journal.write(first)
            journal.write(first)
            journal.write(accepted)
            journal.write(accepted)
            journal.write(rejected)
            journal.write(rejected)
            assertFailsWith<AllianceJournalConflict> { journal.write(conflict) }
            assertEquals(listOf(initial, played.match), journal.readCheckpoints(first.matchId).map { it.state })
            assertFailsWith<IllegalStateException> { PostgresAllianceJournal.open(url, user, password).close() }
            journal.write(AllianceJournalWrite(
                first.matchId, first.roomCode, AllianceWriteCause.SURRENDER, 1, finished.match, finished.events, actorTwo,
            ))
            journal.write(interrupted)
        }

        PostgresAllianceJournal.open(url, user, password).use { journal ->
            val stored = journal.readCheckpoints(first.matchId)
            assertEquals(listOf(initial, played.match, finished.match), stored.map { it.state })
            assertEquals(played.events, stored[1].events)
            assertEquals(finished.events, stored[2].events)
            assertEquals(listOf(interrupted.state), journal.readCheckpoints(interrupted.matchId).map { it.state })
            DriverManager.getConnection(url, user, password).use { connection ->
                connection.prepareStatement(
                    "SELECT reason, winner_team, no_contest, state_version FROM alliance_match_results WHERE match_id = ?",
                ).use { stmt ->
                    stmt.setObject(1, first.matchId)
                    stmt.executeQuery().use { rows ->
                        check(rows.next())
                        assertEquals(AllianceEndReason.FORFEIT_LEFT.name, rows.getString(1))
                        assertEquals(assertNotNull(finished.match.game.winner).name, rows.getString(2))
                        assertEquals(false, rows.getBoolean(3))
                        assertEquals(2L, rows.getLong(4))
                    }
                    stmt.setObject(1, interrupted.matchId)
                    stmt.executeQuery().use { rows ->
                        check(rows.next())
                        assertEquals("ABORTED_SERVER", rows.getString(1))
                        assertEquals(null, rows.getString(2))
                        assertEquals(true, rows.getBoolean(3))
                        assertEquals(0L, rows.getLong(4))
                    }
                }
            }
        }
    }

    private fun startedWrite(): AllianceJournalWrite {
        val players = List(4) { index -> Player("player-$index", "Player $index", if (index % 2 == 0) Team.RED else Team.BLUE) }
        val deal = AllianceEngine.start(players, seed = 77)
        return AllianceJournalWrite(UUID.randomUUID(), "QA1234", AllianceWriteCause.START, null, deal.match, deal.events)
    }
}
