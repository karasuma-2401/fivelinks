package com.karasuma.hoamen

import androidx.compose.ui.window.ComposeUIViewController
import com.karasuma.hoamen.online.IosOnlineProfileStore
import com.karasuma.hoamen.online.AllianceLink
import com.karasuma.hoamen.online.ServerConfig
import com.karasuma.hoamen.storage.IosOfflineStorage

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
