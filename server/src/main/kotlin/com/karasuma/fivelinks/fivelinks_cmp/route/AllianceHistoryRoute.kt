package com.karasuma.fivelinks.fivelinks_cmp.route

import com.karasuma.fivelinks.fivelinks_cmp.database.PostgresAllianceJournal
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineConfig
import com.karasuma.fivelinks.fivelinks_cmp.online.ServerMetrics
import com.karasuma.fivelinks.fivelinks_cmp.protocol.CreateAllianceChallenge
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.header
import io.ktor.server.request.receiveNullable
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.options
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.util.UUID

internal fun Route.allianceHistoryRoute(journal: PostgresAllianceJournal, config: OnlineConfig, metrics: ServerMetrics) {
    route("/api/alliance") {
        options("{path...}") {
            if (!call.allowOrigin(config)) return@options call.respond(HttpStatusCode.Forbidden)
            call.response.header(HttpHeaders.AccessControlAllowMethods, "GET, POST, OPTIONS")
            call.response.header(HttpHeaders.AccessControlAllowHeaders, "Authorization, Content-Type")
            call.respond(HttpStatusCode.NoContent)
        }
        get("/stats/{playerId}") {
            if (!call.allowOrigin(config)) return@get call.respond(HttpStatusCode.Forbidden)
            val player = call.parameters["playerId"]?.takeIf { it.length in 1..64 }
                ?: return@get call.respond(HttpStatusCode.BadRequest)
            call.respond(journal.stats(player))
        }
        get("/replays") {
            if (!call.allowOrigin(config)) return@get call.respond(HttpStatusCode.Forbidden)
            val player = call.guestId(journal) ?: return@get call.respond(HttpStatusCode.Unauthorized)
            call.response.header(HttpHeaders.CacheControl, "private, no-store")
            call.respond(journal.recentMatches(player))
        }
        get("/replays/{matchId}") {
            if (!call.allowOrigin(config)) return@get call.respond(HttpStatusCode.Forbidden)
            val matchId = call.allianceId("matchId") ?: return@get call.respond(HttpStatusCode.BadRequest)
            call.response.header(HttpHeaders.CacheControl, "private, no-store")
            val player = call.guestId(journal)
            if (player == null && call.request.header(HttpHeaders.Authorization) != null) {
                return@get call.respond(HttpStatusCode.Unauthorized)
            }
            val replay = journal.replay(matchId, player) ?: return@get call.respond(HttpStatusCode.NotFound)
            metrics.allianceReplayReads.incrementAndGet()
            call.respond(replay)
        }
        post("/replays/{matchId}/share") {
            if (!call.allowOrigin(config)) return@post call.respond(HttpStatusCode.Forbidden)
            val matchId = call.allianceId("matchId") ?: return@post call.respond(HttpStatusCode.BadRequest)
            val player = call.guestId(journal) ?: return@post call.respond(HttpStatusCode.Unauthorized)
            call.respond(if (journal.shareReplay(matchId, player)) HttpStatusCode.NoContent else HttpStatusCode.NotFound)
        }
        post("/replays/{matchId}/challenges") {
            if (!call.allowOrigin(config)) return@post call.respond(HttpStatusCode.Forbidden)
            val matchId = call.allianceId("matchId") ?: return@post call.respond(HttpStatusCode.BadRequest)
            val player = call.guestId(journal) ?: return@post call.respond(HttpStatusCode.Unauthorized)
            val request = call.receiveNullable<CreateAllianceChallenge>()
                ?: return@post call.respond(HttpStatusCode.BadRequest)
            val challenge = journal.createChallenge(matchId, player, request)
                ?: return@post call.respond(HttpStatusCode.UnprocessableEntity)
            metrics.allianceChallengePublishes.incrementAndGet()
            call.respond(HttpStatusCode.Created, challenge)
        }
        get("/challenges/{challengeId}") {
            if (!call.allowOrigin(config)) return@get call.respond(HttpStatusCode.Forbidden)
            val id = call.allianceId("challengeId") ?: return@get call.respond(HttpStatusCode.BadRequest)
            val challenge = journal.challenge(id) ?: return@get call.respond(HttpStatusCode.NotFound)
            call.respond(challenge)
        }
        post("/challenges/{challengeId}/reveal") {
            if (!call.allowOrigin(config)) return@post call.respond(HttpStatusCode.Forbidden)
            val id = call.allianceId("challengeId") ?: return@post call.respond(HttpStatusCode.BadRequest)
            val witness = journal.revealChallenge(id) ?: return@post call.respond(HttpStatusCode.NotFound)
            metrics.allianceChallengeReveals.incrementAndGet()
            call.respond(witness)
        }
    }
}

private fun ApplicationCall.allowOrigin(config: OnlineConfig): Boolean {
    response.header(HttpHeaders.Vary, HttpHeaders.Origin)
    val origin = request.header(HttpHeaders.Origin) ?: return true
    if (!config.isOriginAllowed(origin)) return false
    response.header(HttpHeaders.AccessControlAllowOrigin, origin)
    return true
}

private fun ApplicationCall.allianceId(name: String): UUID? =
    parameters[name]?.takeIf { it.length == 36 }?.let { runCatching { UUID.fromString(it) }.getOrNull() }

private suspend fun ApplicationCall.guestId(journal: PostgresAllianceJournal): String? {
    val token = request.header(HttpHeaders.Authorization)?.takeIf { it.startsWith("Bearer ", ignoreCase = true) }
        ?.substring(7)?.takeIf { it.length == 32 && it.all { char -> char in "0123456789abcdef" } }
        ?: return null
    return journal.findGuest(token)?.id
}
