package com.karasuma.fivelinks.fivelinks_cmp.online

import androidx.compose.runtime.staticCompositionLocalOf
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductEvent
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductEventName
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductContext
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.plugins.timeout
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlinx.serialization.encodeToString

internal interface ProductTelemetry {
    fun record(name: ProductEventName, context: ProductContext, contentId: String? = null, step: Int? = null)
}

internal val LocalProductTelemetry = staticCompositionLocalOf<ProductTelemetry> {
    object : ProductTelemetry {
        override fun record(name: ProductEventName, context: ProductContext, contentId: String?, step: Int?) = Unit
    }
}

/** A bounded, best-effort queue. A retry reuses the event ID so the server can deduplicate it. */
internal class ProductTelemetryClient(serverUrl: String, secure: Boolean, scope: CoroutineScope) : ProductTelemetry {
    private val configured = ServerConfig.validationError(serverUrl, secure) == null
    private val url = ServerConfig.httpBaseUrl(serverUrl) + "/api/alliance/events"
    private val http = createGameHttpClient()
    private val events = Channel<ProductEvent>(64)
    private val sender = scope.launch {
        for (event in events) {
            var sent = false
            repeat(2) {
                if (!sent) {
                    try {
                        val response = http.post(url) {
                            timeout { requestTimeoutMillis = 5000 }
                            contentType(ContentType.Application.Json)
                            setBody(ProtocolJson.encodeToString(event))
                        }
                        sent = response.status.isSuccess() || response.status.value in 400..499
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // The second attempt keeps the same ID if the first response was lost.
                    }
                    if (!sent) delay(1000)
                }
            }
            if (!sent) println("Five Links telemetry unavailable")
        }
    }

    override fun record(name: ProductEventName, context: ProductContext, contentId: String?, step: Int?) {
        if (!configured) return
        val id = Random.nextBytes(16).joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
        val event = ProductEvent(id, name, context, PRODUCT_BUILD_ID, contentId, step,
            rulesetId = if (context == ProductContext.TUTORIAL) "tutorial_v1" else com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceMatch.RULESET_ID)
        check(event.isValidClientEvent())
        if (!events.trySend(event).isSuccess) println("Five Links telemetry queue is full")
    }

    fun close() {
        events.close()
        sender.cancel()
        http.close()
    }
}
