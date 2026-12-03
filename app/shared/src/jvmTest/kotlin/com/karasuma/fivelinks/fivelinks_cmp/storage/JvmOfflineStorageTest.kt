package com.karasuma.fivelinks.fivelinks_cmp.storage

import com.karasuma.fivelinks.fivelinks_cmp.ai.Difficulty
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameConfig
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameEngine
import com.karasuma.fivelinks.fivelinks_cmp.domain.Player
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import java.nio.file.Files
import java.util.prefs.AbstractPreferences
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JvmOfflineStorageTest {
    @Test
    fun legacyPreferencesExceedingJavaLimitSurviveRestart() {
        val legacy = OfflinePreferences(soundEnabled = false, reduceMotion = true)
        val prefs = InMemoryPreferences(mutableMapOf("offline_preferences" to OfflineSerializer.encodePreferences(legacy)))
        val directory = Files.createTempDirectory("fivelinks-progress-test")
        val path = directory.resolve("game.json")
        val ids = (0 until 200).map { it.toString().padStart(36, '0') }
        val updated = legacy.copy(completedAllianceChallenges = ids.toSet(), revealedAllianceChallenges = ids.toSet(),
            allianceChallengeAttempts = ids.associateWith { 12 })
        assertTrue(OfflineSerializer.encodePreferences(updated).length > Preferences.MAX_VALUE_LENGTH)
        try {
            val store = JvmOfflineStorage(path, prefs)
            assertEquals(legacy, store.loadPreferences())
            store.savePreferences(updated)
            assertEquals(updated, JvmOfflineStorage(path, prefs).loadPreferences())
            store.clearSavedGame()
            assertEquals(updated, store.loadPreferences())
        } finally {
            Files.deleteIfExists(directory.resolve("offline-preferences.json"))
            Files.deleteIfExists(directory)
        }
    }

    @Test
    fun savesFullGameReplacesItAndReadsLegacyDataWhenNoFileExists() {
        val players = listOf(Player("red", "Đỏ", Team.RED), Player("blue", "Xanh", Team.BLUE))
        val state = GameEngine.initialize(GameConfig.tactical(2, 2, seed = 8), players)
        val legacy = SavedOfflineGame(state, Difficulty.MEDIUM, elapsedSeconds = 42)
        val rawLegacy = OfflineSerializer.encodeGame(legacy)
        assertTrue(rawLegacy.length > Preferences.MAX_VALUE_LENGTH)
        val prefs = InMemoryPreferences(mutableMapOf("saved_game" to rawLegacy))
        val directory = Files.createTempDirectory("fivelinks-save-test")
        val path = directory.resolve("game.json")
        try {
            val store = JvmOfflineStorage(path, prefs)
            assertEquals(legacy, store.loadSavedGame())

            val updated = legacy.copy(elapsedSeconds = 83)
            store.saveGame(updated)
            assertEquals(updated, JvmOfflineStorage(path, prefs).loadSavedGame())
            store.saveGame(updated.copy(elapsedSeconds = 92))
            assertEquals(92, JvmOfflineStorage(path, prefs).loadSavedGame()?.elapsedSeconds)

            store.clearSavedGame()
            assertNull(JvmOfflineStorage(path, prefs).loadSavedGame())
        } finally {
            Files.deleteIfExists(path)
            Files.deleteIfExists(directory)
        }
    }

    private class InMemoryPreferences(private val entries: MutableMap<String, String>) :
        AbstractPreferences(null, "") {
        override fun getSpi(key: String): String? = entries[key]
        override fun putSpi(key: String, value: String) { entries[key] = value }
        override fun removeSpi(key: String) { entries.remove(key) }
        override fun keysSpi(): Array<String> = entries.keys.toTypedArray()
        override fun childrenNamesSpi(): Array<String> = emptyArray()
        override fun childSpi(name: String): AbstractPreferences = error("Unexpected child node")
        override fun removeNodeSpi() = entries.clear()
        override fun syncSpi() = Unit
        override fun flushSpi() = Unit
    }
}
