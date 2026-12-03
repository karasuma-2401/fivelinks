package com.karasuma.fivelinks.fivelinks_cmp.storage

import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.prefs.Preferences

/** Desktop-local persistence for preferences and saved offline game. */
class JvmOfflineStorage internal constructor(
    private val savePath: Path,
    private val preferences: Preferences,
) : OfflineStorage {
    constructor() : this(
        Path.of(System.getProperty("user.home"), ".fivelinks", "offline-game.json"),
        Preferences.userRoot().node("com/karasuma/fivelinks/offline"),
    )

    override fun loadPreferences(): OfflinePreferences {
        val raw = preferences.get(KEY_PREFERENCES, null)
        return if (raw != null) OfflineSerializer.decodePreferences(raw) else OfflinePreferences()
    }

    override fun savePreferences(preferences: OfflinePreferences) {
        val raw = OfflineSerializer.encodePreferences(preferences)
        this.preferences.put(KEY_PREFERENCES, raw)
    }

    override fun loadSavedGame(): SavedOfflineGame? {
        val raw = try {
            Files.readString(savePath)
        } catch (_: NoSuchFileException) {
            preferences.get(KEY_SAVED_GAME, null)
        }
        return raw?.let(OfflineSerializer::decodeGame)
    }

    override fun saveGame(game: SavedOfflineGame?) {
        if (game == null) {
            clearSavedGame()
            return
        }
        // A full board exceeds the maximum value length of Java Preferences.
        val raw = OfflineSerializer.encodeGame(game)
        val directory = Files.createDirectories(savePath.parent)
        val pending = Files.createTempFile(directory, "offline-game-", ".tmp")
        try {
            Files.writeString(pending, raw)
            try {
                Files.move(pending, savePath, ATOMIC_MOVE, REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(pending, savePath, REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(pending)
        }
    }

    override fun clearSavedGame() {
        preferences.remove(KEY_SAVED_GAME)
        Files.deleteIfExists(savePath)
    }

    private companion object {
        const val KEY_PREFERENCES = "offline_preferences"
        const val KEY_SAVED_GAME = "saved_game"
    }
}

