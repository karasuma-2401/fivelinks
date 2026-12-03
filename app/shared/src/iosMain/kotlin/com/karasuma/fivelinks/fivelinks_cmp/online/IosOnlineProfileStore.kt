package com.karasuma.fivelinks.fivelinks_cmp.online

import platform.Foundation.NSUserDefaults

/** iOS-local persistence for guest identity and the opaque reconnect token. */
class IosOnlineProfileStore : OnlineProfileStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun load(): OnlineProfile = OnlineProfile(
        playerName = defaults.stringForKey(KEY_PLAYER_NAME) ?: DEFAULT_PLAYER_NAME,
        sessionToken = defaults.stringForKey(KEY_SESSION_TOKEN),
        publicPlayerId = defaults.stringForKey(KEY_PUBLIC_PLAYER_ID),
    )

    override fun save(profile: OnlineProfile) {
        defaults.setObject(profile.playerName, forKey = KEY_PLAYER_NAME)
        if (profile.sessionToken == null) defaults.removeObjectForKey(KEY_SESSION_TOKEN)
        else defaults.setObject(profile.sessionToken, forKey = KEY_SESSION_TOKEN)
        if (profile.publicPlayerId == null) defaults.removeObjectForKey(KEY_PUBLIC_PLAYER_ID)
        else defaults.setObject(profile.publicPlayerId, forKey = KEY_PUBLIC_PLAYER_ID)
    }

    private companion object {
        const val KEY_PUBLIC_PLAYER_ID = "public_player_id"
        const val KEY_PLAYER_NAME = "player_name"
        const val KEY_SESSION_TOKEN = "session_token"
    }
}
