package com.karasuma.fivelinks.fivelinks_cmp.online

import com.karasuma.fivelinks.fivelinks_cmp.domain.AlliancePrimary
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceChallenge
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceMatchSummary
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceReplay
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceStats
import com.karasuma.fivelinks.fivelinks_cmp.protocol.CreateAllianceChallenge
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.encodeToString

internal class AllianceContentClient(serverUrl: String, requireSecure: Boolean) {
    private val validationError = ServerConfig.validationError(serverUrl, requireSecure)
    private val base: String
        get() {
            check(validationError == null) { checkNotNull(validationError) }
            return configuredBase
        }
    private val configuredBase = ServerConfig.httpBaseUrl(serverUrl) + "/api/alliance"
    private val http = createGameHttpClient()

    suspend fun replay(id: String, token: String?): AllianceReplay =
        read<AllianceReplay>(http.get("$base/replays/$id") { if (token != null) bearerAuth(token) }).also {
            check(it.formatVersion == 1 && it.frames.isNotEmpty()) { "Phiên bản replay chưa được hỗ trợ." }
        }

    suspend fun shareReplay(id: String, token: String) {
        checkResponse(http.post("$base/replays/$id/share") { bearerAuth(token) })
    }

    suspend fun recent(token: String): List<AllianceMatchSummary> =
        read(http.get("$base/replays") { bearerAuth(token) })

    suspend fun stats(id: String): AllianceStats = read(http.get("$base/stats/$id"))

    suspend fun createChallenge(id: String, token: String, request: CreateAllianceChallenge): AllianceChallenge =
        read(http.post("$base/replays/$id/challenges") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(ProtocolJson.encodeToString(request))
        })

    suspend fun challenge(id: String): AllianceChallenge = read(http.get("$base/challenges/$id"))

    suspend fun reveal(id: String): AlliancePrimary = read(http.post("$base/challenges/$id/reveal"))

    fun close() = http.close()

    private suspend inline fun <reified T> read(response: HttpResponse): T {
        checkResponse(response)
        return ProtocolJson.decodeFromString(response.bodyAsText())
    }

    private fun checkResponse(response: HttpResponse) {
        check(response.status.isSuccess()) {
            when (response.status) {
                HttpStatusCode.NotFound -> "Không tìm thấy dữ liệu hoặc bạn chưa được cấp quyền xem."
                HttpStatusCode.Unauthorized -> "Bạn cần kết nối lại bằng hồ sơ đã chơi trận này."
                HttpStatusCode.UnprocessableEntity -> "Nước gốc không đạt mục tiêu này hoặc không thuộc lượt của bạn."
                else -> "Máy chủ chưa tải được dữ liệu."
            }
        }
    }
}
