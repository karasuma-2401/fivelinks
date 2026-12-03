package com.karasuma.fivelinks.fivelinks_cmp.route

import com.karasuma.fivelinks.fivelinks_cmp.database.LeaderboardDatabase
import com.karasuma.fivelinks.fivelinks_cmp.online.RateLimiter
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.plugins.origin
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.leaderboardRoute(db: LeaderboardDatabase) {
    val readRateLimiter = RateLimiter(limit = 30, windowMillis = 60_000L)
    route("/api") {
        get("/leaderboard/verified") {
            val clientIp = call.request.origin.remoteHost
            if (!readRateLimiter.tryAcquire("read:$clientIp")) {
                call.respond(HttpStatusCode.TooManyRequests, mapOf("error" to "Rate limit exceeded"))
                return@get
            }
            val playerId = call.request.queryParameters["playerId"]
            val limit = (call.request.queryParameters["limit"]?.toIntOrNull() ?: 50).coerceIn(1, 100)
            val response = db.getTopPlayers(limit = limit, currentPlayerId = playerId)
            call.respond(HttpStatusCode.OK, response)
        }

        get("/leaderboard") {
            call.respond(HttpStatusCode.Gone, mapOf("error" to "Use /api/leaderboard/verified"))
        }

        post("/player/sync") {
            call.respond(HttpStatusCode.Gone, mapOf("error" to "Client-reported results are no longer accepted"))
        }
    }
}

