package com.karasuma.fivelinks.fivelinks_cmp.database

import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEndReason
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEngine
import com.karasuma.fivelinks.fivelinks_cmp.domain.AlliancePrimary
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceScenarios
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTransition
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTurn
import com.karasuma.fivelinks.fivelinks_cmp.domain.BoardPosition
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.Player
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceCommandError
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceChallenge
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceChallengeGoal
import com.karasuma.fivelinks.fivelinks_cmp.protocol.CreateAllianceChallenge
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import com.karasuma.fivelinks.fivelinks_cmp.module
import com.karasuma.fivelinks.fivelinks_cmp.online.GameServer
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineConfig
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.options
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.runBlocking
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
    fun guestStatsAndReplayChallengePermissionsSurviveRestart() = runBlocking {
        val configured = System.getenv("ALLIANCE_TEST_JDBC_URL")
        assumeTrue("An isolated loopback PostgreSQL test instance is required", configured != null)
        val url = checkNotNull(configured)
        require(Regex("jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/[a-zA-Z0-9_]+").matches(url))
        val user = System.getenv("ALLIANCE_TEST_DATABASE_USER") ?: "alliance_test"
        val password = System.getenv("ALLIANCE_TEST_DATABASE_PASSWORD")
        val players = List(4) { index ->
            Player("p_${UUID.randomUUID()}", "Player $index", if (index % 2 == 0) Team.RED else Team.BLUE)
        }
        val before = AllianceScenarios.doubleSequence(players)
        val actor = before.game.currentPlayer
        val token = UUID.randomUUID().toString().replace("-", "")
        val guest = AllianceGuest(actor.id, actor.name)
        val other = players.first()
        val otherToken = UUID.randomUUID().toString().replace("-", "")
        val witness = AlliancePrimary.TeamCraftPlace(before.game.handOf(actor).cards.first(), BoardPosition(4, 4))
        val turn = AllianceTurn(0, before.game.turnNumber, primary = witness)
        val after = assertIs<AllianceTransition>(AllianceEngine.submit(before, actor.id, turn))
        assertEquals(actor.team, after.match.game.winner)
        val matchId = UUID.randomUUID()
        val seriesId = UUID.randomUUID()
        val source = CreateAllianceChallenge(1, AllianceChallengeGoal.CREATE_DOUBLE_SEQUENCE, shareOwnHand = true)
        PostgresAllianceJournal.open(url, user, password).use { journal ->
            journal.registerGuest(guest, token)
            journal.registerGuest(AllianceGuest(other.id, other.name), otherToken)
            journal.write(AllianceJournalWrite(
                matchId, "QA1234", AllianceWriteCause.START, null, before, seriesId = seriesId,
            ))
            assertFalse(journal.shareReplay(matchId, actor.id))
            assertNull(journal.createChallenge(matchId, actor.id, source))
            journal.write(AllianceJournalWrite(
                matchId, "QA1234", AllianceWriteCause.SUBMIT, 0, after.match, after.events, actor.id,
                JournalCommand(actor.id, "win", turn, 1),
            ))
            assertNull(journal.createChallenge(matchId, actor.id, source.copy(shareOwnHand = false)))
            assertNull(journal.createChallenge(matchId, other.id, source))
        }

        PostgresAllianceJournal.open(url, user, password).use { journal ->
            assertEquals(guest, journal.findGuest(token))
            assertNull(journal.findGuest(token.reversed()))
            assertEquals(1L, journal.stats(actor.id).wins)
            assertEquals(1L, journal.stats(players[1].id).losses)
            assertEquals(seriesId.toString(), journal.recentMatches(actor.id).single().seriesId)
            assertEquals(before.game.handOf(actor).cards, journal.replay(matchId, actor.id)?.frames?.first()?.ownHand)
            assertNull(journal.replay(matchId, null))
            assertFalse(journal.shareReplay(matchId, "unrelated"))
            assertTrue(journal.shareReplay(matchId, actor.id))
            assertTrue(journal.shareReplay(matchId, actor.id))
            assertTrue(assertNotNull(journal.replay(matchId, null)).frames.all { it.ownHand == null })

            testApplication {
                application {
                    val config = OnlineConfig(allowedOrigins = setOf("https://client.example"))
                    module(config = config, gameServer = GameServer(this, config, allianceJournal = journal),
                        database = LeaderboardDatabase(inMemoryOnly = true))
                }
                val endpoint = "/api/alliance/replays/$matchId/challenges"
                val preflight = client.options(endpoint) { header(HttpHeaders.Origin, "https://client.example") }
                assertEquals(HttpStatusCode.NoContent, preflight.status)
                assertEquals("https://client.example", preflight.headers[HttpHeaders.AccessControlAllowOrigin])
                val forbidden = client.get("/api/alliance/replays/$matchId") {
                    header(HttpHeaders.Origin, "https://other.example")
                }
                assertEquals(HttpStatusCode.Forbidden, forbidden.status)
                val denied = client.post(endpoint) {
                    bearerAuth(otherToken)
                    contentType(ContentType.Application.Json)
                    setBody(ProtocolJson.encodeToString(source))
                }
                assertEquals(HttpStatusCode.UnprocessableEntity, denied.status)
                val published = client.post(endpoint) {
                    bearerAuth(token)
                    contentType(ContentType.Application.Json)
                    setBody(ProtocolJson.encodeToString(source))
                }
                assertEquals(HttpStatusCode.Created, published.status)
                val challenge = ProtocolJson.decodeFromString<AllianceChallenge>(published.bodyAsText())
                assertEquals(before.game.handOf(actor).cards, challenge.actorHand)
                assertEquals(2, challenge.evaluate(witness)?.newSequences)
                assertEquals(true, challenge.evaluate(witness)?.solved)
                assertNull(challenge.evaluate(AlliancePrimary.TeamCraftPlace(Card(witness.ownCard.suit, com.karasuma.fivelinks.fivelinks_cmp.domain.Rank.ACE), BoardPosition(0, 0))))
                val opened = client.get("/api/alliance/challenges/${challenge.id}")
                assertEquals(HttpStatusCode.OK, opened.status)
                val json = opened.bodyAsText()
                for (field in listOf("witness", "hands", "deck", "seed", "sourceMatchId", "sessionToken")) {
                    assertFalse("\"$field\"" in json)
                }
                val revealed = client.post("/api/alliance/challenges/${challenge.id}/reveal")
                assertEquals(witness, ProtocolJson.decodeFromString<AlliancePrimary>(revealed.bodyAsText()))
            }
        }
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
