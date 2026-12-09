package com.karasuma.fivelinks.fivelinks_cmp.online

import com.karasuma.fivelinks.fivelinks_cmp.model.LeaderboardResponse
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileRegisterRequest
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileRegisterResponse
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileVerifyRequest
import com.karasuma.fivelinks.fivelinks_cmp.model.ProfileVerifyResponse
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.encodeToString
import kotlin.time.Duration.Companion.seconds

class LeaderboardClient(
    private val httpClient: HttpClient = createGameHttpClient(),
    private val defaultHttpServerUrl: String = ServerConfig.DEV_URL
) {
    /** Pre-warms the server (especially Render free-tier instances) in the background on app launch. */
    suspend fun warmup(serverUrl: String = defaultHttpServerUrl) {
        val candidates = candidateBaseUrls(serverUrl)
        for (base in candidates) {
            runCatching {
                if (base.contains("localhost") || base.contains("127.0.0.1")) {
                    withTimeout(2.seconds) { httpClient.get("$base/health/liveness") }
                } else {
                    httpClient.get("$base/health/liveness")
                }
            }
        }
    }

    suspend fun getLeaderboard(
        playerId: String? = null,
        limit: Int = 50,
        serverUrl: String = defaultHttpServerUrl
    ): Result<LeaderboardResponse> = runWithFallback(serverUrl) { baseUrl ->
        val response = httpClient.get("$baseUrl/api/leaderboard/verified") {
            parameter("limit", limit)
            if (playerId != null) parameter("playerId", playerId)
        }
        check(response.status.isSuccess()) { "Không thể tải bảng xếp hạng" }
        val json = response.bodyAsText()
        ProtocolJson.decodeFromString<LeaderboardResponse>(json)
    }

    suspend fun registerProfile(
        playerName: String,
        serverUrl: String = defaultHttpServerUrl
    ): Result<ProfileRegisterResponse> = runWithFallback(serverUrl) { baseUrl ->
        val response = httpClient.post("$baseUrl/api/profile/register") {
            contentType(ContentType.Application.Json)
            setBody(ProtocolJson.encodeToString(ProfileRegisterRequest(playerName)))
        }
        check(response.status.isSuccess()) { "Không thể tạo mã hồ sơ lúc này." }
        ProtocolJson.decodeFromString<ProfileRegisterResponse>(response.bodyAsText())
    }

    suspend fun verifyProfile(
        sessionToken: String,
        serverUrl: String = defaultHttpServerUrl
    ): Result<ProfileVerifyResponse> = runWithFallback(serverUrl) { baseUrl ->
        val response = httpClient.post("$baseUrl/api/profile/verify") {
            contentType(ContentType.Application.Json)
            setBody(ProtocolJson.encodeToString(ProfileVerifyRequest(sessionToken)))
        }
        when {
            response.status.isSuccess() -> ProtocolJson.decodeFromString<ProfileVerifyResponse>(response.bodyAsText())
            response.status == HttpStatusCode.BadRequest -> throw ProfileTransferException("Mã hồ sơ cần đúng 32 ký tự chữ/số.")
            response.status == HttpStatusCode.NotFound -> throw ProfileTransferException("Không tìm thấy hồ sơ cho mã này.")
            response.status == HttpStatusCode.TooManyRequests -> throw ProfileTransferException("Thử quá nhiều lần, vui lòng chờ 1 phút.")
            else -> throw IllegalStateException("Không thể xác minh mã hồ sơ lúc này.")
        }
    }

    private class ProfileTransferException(message: String) : IllegalArgumentException(message)

    private fun candidateBaseUrls(serverUrl: String): List<String> {
        val primary = ServerConfig.httpBaseUrl(serverUrl)
        return listOf(primary, ServerConfig.CLOUD_HTTP_URL).distinct()
    }

    private suspend fun <T> runWithFallback(
        serverUrl: String,
        block: suspend (baseUrl: String) -> T
    ): Result<T> {
        var lastError: Throwable? = null
        for (baseUrl in candidateBaseUrls(serverUrl)) {
            val isLocal = baseUrl.contains("localhost") || baseUrl.contains("127.0.0.1")
            val maxAttempts = if (isLocal) 1 else 2
            for (attempt in 1..maxAttempts) {
                try {
                    val value = if (isLocal) {
                        withTimeout(2500) { block(baseUrl) }
                    } else {
                        if (attempt > 1) {
                            runCatching { httpClient.get("$baseUrl/health/liveness") }
                        }
                        block(baseUrl)
                    }
                    return Result.success(value)
                } catch (e: ProfileTransferException) {
                    return Result.failure(e)
                } catch (e: Throwable) {
                    lastError = e
                    if (!isLocal && attempt < maxAttempts) {
                        delay(1500)
                    }
                }
            }
        }
        return Result.failure(lastError ?: IllegalStateException("Không thể kết nối máy chủ xếp hạng"))
    }
}

