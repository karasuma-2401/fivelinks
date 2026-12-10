package com.karasuma.hoamen.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.karasuma.hoamen.App
import com.karasuma.hoamen.online.JvmOnlineProfileStore
import com.karasuma.hoamen.online.ServerConfig
import com.karasuma.hoamen.storage.JvmOfflineStorage
import com.karasuma.hoamen.ui.theme.hoaMenAppIcon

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
            allianceShareBase = System.getenv("HOAMEN_SHARE_WEB_URL")?.takeIf { it.startsWith("https://") },
        )
    }
}

private fun configuredServerUrl(): String =
    System.getProperty("hoamen.serverUrl")
        ?: System.getenv("HOAMEN_SERVER_URL")
        ?: ServerConfig.CLOUD_WS_URL
