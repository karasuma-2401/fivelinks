package com.karasuma.fivelinks.fivelinks_cmp.route

import com.karasuma.fivelinks.fivelinks_cmp.database.LeaderboardDatabase
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileRegisterRequest
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileRegisterResponse
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileVerifyRequest
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileVerifyResponse
import com.karasuma.fivelinks.fivelinks_cmp.online.RateLimiter
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.plugins.origin
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

fun Route.leaderboardRoute(db: LeaderboardDatabase) {
    val readRateLimiter = RateLimiter(limit = 30, windowMillis = 60_000L)
    val profileRateLimiter = RateLimiter(limit = 15, windowMillis = 60_000L)
    route("/api") {
        get("/leaderboard/verified") {
            val clientIp = call.request.origin.remoteHost
            if (!readRateLimiter.tryAcquire("read:$clientIp")) {
                call.respond(HttpStatusCode.TooManyRequests, mapOf("error" to "Rate limit exceeded"))
                return@get
            }
            val playerId = call.request.queryParameters["playerId"]
            val limit = (call.request.queryParameters["limit"]?.toIntOrNull() ?: 50).coerceIn(1, 100)
            val response = withContext(Dispatchers.IO) {
                db.getTopPlayers(limit = limit, currentPlayerId = playerId)
            }
            call.respond(HttpStatusCode.OK, response)
        }

        post("/profile/register") {
            val clientIp = call.request.origin.remoteHost
            if (!profileRateLimiter.tryAcquire("reg:$clientIp")) {
                call.respond(HttpStatusCode.TooManyRequests, mapOf("error" to "Quá nhiều yêu cầu, vui lòng thử lại sau."))
                return@post
            }
            val request = runCatching { call.receive<ProfileRegisterRequest>() }.getOrNull()
            val cleanName = request?.playerName
                ?.filterNot { it.isISOControl() }
                ?.trim()
                ?.replace(Regex("\\s+"), " ")
                ?.take(20)
                ?.trim()
                ?.ifEmpty { "Người chơi" }
                ?: "Người chơi"
            val playerId = "p_${UUID.randomUUID()}"
            val token = UUID.randomUUID().toString().replace("-", "")
            val saved = withContext(Dispatchers.IO) {
                db.registerProfile(playerId, cleanName, token)
            }
            if (!saved) {
                call.respond(HttpStatusCode.ServiceUnavailable, mapOf("error" to "Không thể tạo mã hồ sơ lúc này."))
                return@post
            }
            call.respond(
                HttpStatusCode.OK,
                ProfileRegisterResponse(playerId = playerId, playerName = cleanName, sessionToken = token)
            )
        }

        post("/profile/verify") {
            val clientIp = call.request.origin.remoteHost
            if (!profileRateLimiter.tryAcquire("verify:$clientIp")) {
                call.respond(HttpStatusCode.TooManyRequests, mapOf("error" to "Quá nhiều yêu cầu, vui lòng thử lại sau."))
                return@post
            }
            val request = runCatching { call.receive<ProfileVerifyRequest>() }.getOrNull()
            val normalizedToken = request?.sessionToken
                ?.trim()
                ?.lowercase()
                ?.replace("-", "")
                ?.replace(" ", "")
                .orEmpty()
            if (normalizedToken.length != 32 || !normalizedToken.all { it in 'a'..'z' || it in '0'..'9' }) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Mã hồ sơ không hợp lệ (cần đúng 32 ký tự)."))
                return@post
            }
            val guest = withContext(Dispatchers.IO) { db.findProfileByToken(normalizedToken) }
            if (guest == null) {
                call.respond(HttpStatusCode.NotFound, mapOf("error" to "Không tìm thấy hồ sơ cho mã này."))
                return@post
            }
            val entry = withContext(Dispatchers.IO) {
                db.getTopPlayers(limit = 1, currentPlayerId = guest.id).currentPlayer
            }
            call.respond(
                HttpStatusCode.OK,
                ProfileVerifyResponse(playerId = guest.id, playerName = guest.name, entry = entry)
            )
        }

        get("/leaderboard") {
            call.respond(HttpStatusCode.Gone, mapOf("error" to "Use /api/leaderboard/verified"))
        }

        post("/player/sync") {
            call.respond(HttpStatusCode.Gone, mapOf("error" to "Client-reported results are no longer accepted"))
        }
    }
}

