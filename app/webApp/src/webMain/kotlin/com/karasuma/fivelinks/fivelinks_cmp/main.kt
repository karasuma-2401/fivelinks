package com.karasuma.fivelinks.fivelinks_cmp

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.karasuma.fivelinks.fivelinks_cmp.storage.WebOfflineStorage
import com.karasuma.fivelinks.fivelinks_cmp.online.AllianceLink
import kotlinx.browser.document
import kotlinx.browser.window

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        LaunchedEffect(Unit) {
            withFrameNanos { }
            document.getElementById("app-splash")?.remove()
        }
        App(
            onlineServerUrl = configuredServerUrl(),
            requireSecureOnline = !isLocalDevelopmentHost(),
            onlineProfileStore = WebOnlineProfileStore(),
            offlineStorage = WebOfflineStorage(),
            initialAllianceLink = AllianceLink.fromQuery(window.location.search),
            allianceShareBase = window.location.href.substringBefore('?').substringBefore('#'),
            openNativeAllianceLink = { window.location.href = it.url("fivelinks://open") },
            showAllianceInviteQr = { document.getElementById("alliance-invite-qr")?.setAttribute("data-url", it) },
        )
    }
}

private fun configuredServerUrl(): String =
    document.querySelector("meta[name='fivelinks-server-url']")
        ?.getAttribute("content")
        ?.trim()
        .orEmpty()

/** Only localhost may use an unencrypted development WebSocket. */
private fun isLocalDevelopmentHost(): Boolean =
    window.location.hostname.lowercase() in setOf("localhost", "127.0.0.1", "::1")
