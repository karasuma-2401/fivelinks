package com.karasuma.fivelinks.fivelinks_cmp

import androidx.compose.ui.window.ComposeUIViewController
import com.karasuma.fivelinks.fivelinks_cmp.online.IosOnlineProfileStore
import com.karasuma.fivelinks.fivelinks_cmp.online.AllianceLink
import com.karasuma.fivelinks.fivelinks_cmp.online.ServerConfig
import com.karasuma.fivelinks.fivelinks_cmp.storage.IosOfflineStorage

fun MainViewController(
    onlineServerUrl: String = ServerConfig.CLOUD_WS_URL,
    requireSecureOnline: Boolean = false,
    allianceShareWebUrl: String = "",
    allianceQuery: String = "",
) = ComposeUIViewController {
    App(
        onlineServerUrl = onlineServerUrl,
        requireSecureOnline = requireSecureOnline,
        onlineProfileStore = IosOnlineProfileStore(),
        offlineStorage = IosOfflineStorage(),
        initialAllianceLink = AllianceLink.fromQuery(allianceQuery),
        allianceShareBase = allianceShareWebUrl.takeIf { it.startsWith("https://") },
    )
}
