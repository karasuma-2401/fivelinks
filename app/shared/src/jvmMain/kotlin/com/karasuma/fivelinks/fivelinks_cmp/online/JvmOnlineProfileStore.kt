package com.karasuma.fivelinks.fivelinks_cmp.online

import java.util.prefs.Preferences

/** Desktop-local persistence for the guest profile and opaque reconnect token. */
class JvmOnlineProfileStore : OnlineProfileStore {
    private val preferences = Preferences.userRoot().node("com/karasuma/fivelinks/online")

    override fun load(): OnlineProfile = OnlineProfile(
        playerName = preferences.get(KEY_PLAYER_NAME, DEFAULT_PLAYER_NAME),
        sessionToken = preferences.get(KEY_SESSION_TOKEN, null),
        publicPlayerId = preferences.get(KEY_PUBLIC_PLAYER_ID, null),
    )

    override fun save(profile: OnlineProfile) {
        preferences.put(KEY_PLAYER_NAME, profile.playerName)
        if (profile.sessionToken == null) preferences.remove(KEY_SESSION_TOKEN)
        else preferences.put(KEY_SESSION_TOKEN, profile.sessionToken)
        if (profile.publicPlayerId == null) preferences.remove(KEY_PUBLIC_PLAYER_ID)
        else preferences.put(KEY_PUBLIC_PLAYER_ID, profile.publicPlayerId)
    }

    private companion object {
        const val KEY_PUBLIC_PLAYER_ID = "public_player_id"
        const val KEY_PLAYER_NAME = "player_name"
        const val KEY_SESSION_TOKEN = "session_token"
    }
}
