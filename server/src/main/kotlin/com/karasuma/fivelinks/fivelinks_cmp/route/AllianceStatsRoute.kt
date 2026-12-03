package com.karasuma.fivelinks.fivelinks_cmp.route

import com.karasuma.fivelinks.fivelinks_cmp.database.PostgresAllianceJournal
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineConfig
import com.karasuma.fivelinks.fivelinks_cmp.online.RateLimiter
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductEvent
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.origin
import io.ktor.server.request.header
import io.ktor.server.request.receiveChannel
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.options
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.jvm.javaio.toInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun Route.allianceStatsRoute(journal: PostgresAllianceJournal, config: OnlineConfig) {
    val telemetryLimiter = RateLimiter(120)
    route("/api/alliance") {
        options("{path...}") {
            if (!call.allowOrigin(config)) return@options call.respond(HttpStatusCode.Forbidden)
            call.response.header(HttpHeaders.AccessControlAllowMethods, "GET, POST, OPTIONS")
            call.response.header(HttpHeaders.AccessControlAllowHeaders, "Content-Type")
            call.respond(HttpStatusCode.NoContent)
        }
        get("/stats/{playerId}") {
            if (!call.allowOrigin(config)) return@get call.respond(HttpStatusCode.Forbidden)
            val player = call.parameters["playerId"]?.takeIf { it.length in 1..64 }
                ?: return@get call.respond(HttpStatusCode.BadRequest)
            call.respond(journal.stats(player))
        }
        post("/events") {
            if (!call.allowOrigin(config)) return@post call.respond(HttpStatusCode.Forbidden)
            telemetryLimiter.cleanup()
            if (!telemetryLimiter.tryAcquire(call.request.origin.remoteHost)) {
                return@post call.respond(HttpStatusCode.TooManyRequests)
            }
            val bytes = withContext(Dispatchers.IO) {
                call.receiveChannel().toInputStream().use { it.readNBytes(4097) }
            }
            if (bytes.size > 4096) return@post call.respond(HttpStatusCode.PayloadTooLarge)
            val event = runCatching { ProtocolJson.decodeFromString<ProductEvent>(bytes.decodeToString()) }.getOrNull()
            if (event?.isValidClientEvent() != true) return@post call.respond(HttpStatusCode.BadRequest)
            journal.recordProductEvent(event, "client")
            call.respond(HttpStatusCode.NoContent)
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
