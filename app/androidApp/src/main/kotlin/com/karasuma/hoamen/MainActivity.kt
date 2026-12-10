package com.karasuma.hoamen

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.karasuma.hoamen.online.AndroidOnlineProfileStore
import com.karasuma.hoamen.online.AllianceLink
import com.karasuma.hoamen.storage.AndroidOfflineStorage

class MainActivity : ComponentActivity() {
    private lateinit var onlineProfileStore: AndroidOnlineProfileStore
    private lateinit var offlineStorage: AndroidOfflineStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        onlineProfileStore = AndroidOnlineProfileStore(applicationContext)
        offlineStorage = AndroidOfflineStorage(applicationContext)
        val incoming = intent.data?.takeIf { it.scheme == "hoamen" && it.host == "open" }
            ?.encodedQuery?.let(AllianceLink::fromQuery)

        setContent {
            App(
                onNightThemeChange = ::applySystemBarStyle,
                onlineServerUrl = BuildConfig.ONLINE_SERVER_URL,
                requireSecureOnline = !BuildConfig.DEBUG,
                onlineProfileStore = onlineProfileStore,
                offlineStorage = offlineStorage,
                initialAllianceLink = incoming,
                allianceShareBase = BuildConfig.ONLINE_SHARE_WEB_URL.takeIf { it.startsWith("https://") },
            )
        }
    }

    /** Bar icons follow the in-app day/night theme instead of the system one. */
    private fun applySystemBarStyle(isNight: Boolean) {
        val style = if (isNight) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
