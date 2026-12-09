package com.karasuma.fivelinks.fivelinks_cmp.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.karasuma.fivelinks.fivelinks_cmp.App
import com.karasuma.fivelinks.fivelinks_cmp.online.JvmOnlineProfileStore
import com.karasuma.fivelinks.fivelinks_cmp.online.ServerConfig
import com.karasuma.fivelinks.fivelinks_cmp.storage.JvmOfflineStorage
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.hoaMenAppIcon

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Họa Men - Cờ Gốm Ngũ Liên",
        icon = hoaMenAppIcon(),
        state = rememberWindowState(width = 1200.dp, height = 800.dp)
    ) {
        App(
            onlineServerUrl = configuredServerUrl(),
            onlineProfileStore = JvmOnlineProfileStore(),
            offlineStorage = JvmOfflineStorage(),
            allianceShareBase = (System.getenv("HOAMEN_SHARE_WEB_URL") ?: System.getenv("FIVELINKS_SHARE_WEB_URL"))
                ?.takeIf { it.startsWith("https://") },
        )
    }
}

private fun configuredServerUrl(): String =
    System.getProperty("hoamen.serverUrl")
        ?: System.getProperty("fivelinks.serverUrl")
        ?: System.getenv("HOAMEN_SERVER_URL")
        ?: System.getenv("FIVELINKS_SERVER_URL")
        ?: ServerConfig.CLOUD_WS_URL
