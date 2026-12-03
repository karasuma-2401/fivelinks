package com.karasuma.fivelinks.fivelinks_cmp

import com.karasuma.fivelinks.fivelinks_cmp.database.LeaderboardDatabase
import com.karasuma.fivelinks.fivelinks_cmp.model.LeaderboardResponse
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import com.karasuma.fivelinks.fivelinks_cmp.route.leaderboardRoute
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
}
