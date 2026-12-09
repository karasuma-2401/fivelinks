package com.karasuma.fivelinks.fivelinks_cmp

import com.karasuma.fivelinks.fivelinks_cmp.database.LeaderboardDatabase
import com.karasuma.fivelinks.fivelinks_cmp.model.LeaderboardResponse
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileRegisterRequest
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileRegisterResponse
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileVerifyRequest
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileVerifyResponse
import com.karasuma.fivelinks.fivelinks_cmp.model.RankTier
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineConfig
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import com.karasuma.fivelinks.fivelinks_cmp.route.leaderboardRoute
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
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import kotlinx.serialization.encodeToString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LeaderboardRouteTest {
    @Test
    fun legacySyncIsRetiredAndCannotPopulateVerifiedLeaderboard() = testApplication {
        application {
            install(ContentNegotiation) { json(ProtocolJson) }
            routing { leaderboardRoute(LeaderboardDatabase(inMemoryOnly = true)) }
        }
        val canary = "sample_legacy_credential_do_not_echo"
        val retired = client.post("/api/player/sync") {
            setBody("""{"playerId":"$canary","playerName":"Guest","ratingDelta":25,"isWin":true}""")
        }
        assertEquals(HttpStatusCode.Gone, retired.status)
        assertFalse(canary in retired.bodyAsText())
        assertEquals(HttpStatusCode.Gone, client.get("/api/leaderboard").status)

        val verified = client.get("/api/leaderboard/verified?playerId=$canary")
        assertEquals(HttpStatusCode.OK, verified.status)
        val body = verified.bodyAsText()
        assertFalse(canary in body)
        val board = ProtocolJson.decodeFromString<LeaderboardResponse>(body)
        assertTrue(board.topPlayers.isEmpty())
        assertNull(board.currentPlayer)
        assertEquals(0, board.totalPlayers)
    }

    @Test
    fun verifiedMatchOutcomesAccumulateIntoSingleRowAndProfileCodeTransfersIdentity() = testApplication {
        val db = LeaderboardDatabase(inMemoryOnly = true)
        application {
            install(ContentNegotiation) { json(ProtocolJson) }
            routing { leaderboardRoute(db) }
        }

        val registerResp = client.post("/api/profile/register") {
            contentType(ContentType.Application.Json)
            setBody(ProtocolJson.encodeToString(ProfileRegisterRequest("Win Pear")))
        }
        assertEquals(HttpStatusCode.OK, registerResp.status)
        val profile = ProtocolJson.decodeFromString<ProfileRegisterResponse>(registerResp.bodyAsText())
        assertEquals("Win Pear", profile.playerName)
        assertEquals(32, profile.sessionToken.length)

        // Two verified server outcomes for the same playerId must accumulate into one single row.
        db.recordMatchOutcome(profile.playerId, "Win Pear", ratingDelta = 25, isWin = true, sequencesDelta = 2, snipesDelta = 1)
        db.recordMatchOutcome(profile.playerId, "Win Pear", ratingDelta = 25, isWin = true, sequencesDelta = 2, snipesDelta = 3)
        db.recordMatchOutcome("p_opponent", "Đối Thủ", ratingDelta = -15, isWin = false, sequencesDelta = 1, snipesDelta = 0)

        val boardResp = client.get("/api/leaderboard/verified?playerId=${profile.playerId}")
        assertEquals(HttpStatusCode.OK, boardResp.status)
        val board = ProtocolJson.decodeFromString<LeaderboardResponse>(boardResp.bodyAsText())
        assertEquals(2, board.totalPlayers)
        assertEquals(1, board.topPlayers.count { it.playerName == "Win Pear" })
        val me = assertNotNull(board.currentPlayer)
        assertEquals(1, me.rank)
        assertEquals(1050, me.rating)
        assertEquals(RankTier.BRONZE, me.tier)
        assertEquals(2, me.matchesPlayed)
        assertEquals(2, me.wins)
        assertEquals(4, me.sequencesCompleted)
        assertEquals(4, me.snipesCount)

        // Verify profile transfer code resolves the exact same playerId & stats on another device.
        val verifyResp = client.post("/api/profile/verify") {
            contentType(ContentType.Application.Json)
            setBody(ProtocolJson.encodeToString(ProfileVerifyRequest(profile.sessionToken)))
        }
        assertEquals(HttpStatusCode.OK, verifyResp.status)
        val verifyText = verifyResp.bodyAsText()
        assertFalse(profile.sessionToken in verifyText)
        val verifiedProfile = ProtocolJson.decodeFromString<ProfileVerifyResponse>(verifyText)
        assertEquals(profile.playerId, verifiedProfile.playerId)
        assertEquals("Win Pear", verifiedProfile.playerName)
        assertEquals(1050, verifiedProfile.entry?.rating)

        // Invalid or unknown tokens are rejected cleanly without echoing.
        val badToken = "bad_token_secret_canary"
        val badResp = client.post("/api/profile/verify") {
            contentType(ContentType.Application.Json)
            setBody(ProtocolJson.encodeToString(ProfileVerifyRequest(badToken)))
        }
        assertEquals(HttpStatusCode.BadRequest, badResp.status)
        assertFalse(badToken in badResp.bodyAsText())

        val unknownResp = client.post("/api/profile/verify") {
            contentType(ContentType.Application.Json)
            setBody(ProtocolJson.encodeToString(ProfileVerifyRequest("0123456789abcdef0123456789abcdef")))
        }
        assertEquals(HttpStatusCode.NotFound, unknownResp.status)
    }

    @Test
    fun corsAllowsConfiguredWebOriginAndHandlesPreflight() = testApplication {
        val db = LeaderboardDatabase(inMemoryOnly = true)
        application {
            module(
                config = OnlineConfig(allowedOrigins = setOf("https://fivelinks-game.vercel.app")),
                database = db,
            )
        }
        val preflight = client.options("/api/profile/verify") {
            header(HttpHeaders.Origin, "https://fivelinks-game.vercel.app")
        }
        assertEquals(HttpStatusCode.NoContent, preflight.status)
        assertEquals("https://fivelinks-game.vercel.app", preflight.headers[HttpHeaders.AccessControlAllowOrigin])

        val blocked = client.options("/api/profile/verify") {
            header(HttpHeaders.Origin, "https://evil.example")
        }
        assertEquals(HttpStatusCode.Forbidden, blocked.status)
        assertNull(blocked.headers[HttpHeaders.AccessControlAllowOrigin])

        val getResp = client.get("/api/leaderboard/verified") {
            header(HttpHeaders.Origin, "https://fivelinks-game.vercel.app")
        }
        assertEquals(HttpStatusCode.OK, getResp.status)
        assertEquals("https://fivelinks-game.vercel.app", getResp.headers[HttpHeaders.AccessControlAllowOrigin])
    }
}
