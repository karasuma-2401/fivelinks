package com.karasuma.fivelinks.fivelinks_cmp

import com.karasuma.fivelinks.fivelinks_cmp.online.ProductTelemetryClient
import com.karasuma.fivelinks.fivelinks_cmp.online.LocalProductTelemetry

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.karasuma.fivelinks.fivelinks_cmp.ai.Difficulty
import com.karasuma.fivelinks.fivelinks_cmp.audio.LocalSoundController
import com.karasuma.fivelinks.fivelinks_cmp.audio.LocalSoundEnabled
import com.karasuma.fivelinks.fivelinks_cmp.audio.LocalVibrationEnabled
import com.karasuma.fivelinks.fivelinks_cmp.audio.rememberSoundController
import com.karasuma.fivelinks.fivelinks_cmp.online.InMemoryOnlineProfileStore
import com.karasuma.fivelinks.fivelinks_cmp.online.LeaderboardClient
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineClient
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineGameController
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineProfile
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineProfileStore
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineSession
import com.karasuma.fivelinks.fivelinks_cmp.online.ServerConfig
import com.karasuma.fivelinks.fivelinks_cmp.storage.InMemoryOfflineStorage
import com.karasuma.fivelinks.fivelinks_cmp.storage.OfflineStorage
import com.karasuma.fivelinks.fivelinks_cmp.storage.SavedOfflineGame
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.MessageBox
import com.karasuma.fivelinks.fivelinks_cmp.ui.screens.game.GameScreen
import com.karasuma.fivelinks.fivelinks_cmp.ui.screens.menu.MenuScreen
import com.karasuma.fivelinks.fivelinks_cmp.ui.screens.online.OnlineLobbyScreen
import com.karasuma.fivelinks.fivelinks_cmp.ui.screens.tutorial.TutorialScreen
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GlazeTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.viewmodel.GameController
import com.karasuma.fivelinks.fivelinks_cmp.ui.viewmodel.GameViewModel
import kotlinx.coroutines.launch
import com.karasuma.fivelinks.fivelinks_cmp.online.AllianceLink
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.LocalReduceMotion

enum class AppScreen {
    MENU,
    ONLINE_LOBBY,
    GAME,
    TUTORIAL,
}

/**
 * @param onNightThemeChange lets the host match system bar icons to the in-app
 * theme (Android's status bar would otherwise follow the system theme).
 */
@Composable
fun App(
    onNightThemeChange: (Boolean) -> Unit = {},
    onlineServerUrl: String = ServerConfig.DEV_URL,
    requireSecureOnline: Boolean = false,
    onlineProfileStore: OnlineProfileStore = InMemoryOnlineProfileStore,
    offlineStorage: OfflineStorage = remember { InMemoryOfflineStorage() },
    initialAllianceLink: AllianceLink? = null,
    allianceShareBase: String? = null,
    openNativeAllianceLink: ((AllianceLink) -> Unit)? = null,
    showAllianceInviteQr: ((String) -> Unit)? = null,
) {
    val initialPrefs = remember { offlineStorage.loadPreferences() }
    val telemetryScope = rememberCoroutineScope()
    val telemetry = remember(onlineServerUrl, requireSecureOnline) {
        ProductTelemetryClient(onlineServerUrl, requireSecureOnline, telemetryScope)
    }
    DisposableEffect(telemetry) { onDispose { telemetry.close() } }
    val systemDark = isSystemInDarkTheme()
    val initialGlaze = remember(initialPrefs, systemDark) {
        initialPrefs.glazeTheme?.let { name -> GlazeTheme.entries.firstOrNull { it.name == name } }
            ?: if (initialPrefs.isNightTheme ?: systemDark) GlazeTheme.TRA_DEM else GlazeTheme.HOA_LAM
    }
    var glazeTheme by rememberSaveable { mutableStateOf(initialGlaze) }
    val isNightTheme = glazeTheme.isNight
    LaunchedEffect(glazeTheme) {
        onNightThemeChange(glazeTheme.isNight)
        offlineStorage.savePreferences(
            offlineStorage.loadPreferences().copy(
                isNightTheme = glazeTheme.isNight,
                glazeTheme = glazeTheme.name
            )
        )
    }

    var soundEnabled by remember { mutableStateOf(initialPrefs.soundEnabled) }
    var vibrationEnabled by remember { mutableStateOf(initialPrefs.vibrationEnabled) }
    var reduceMotion by remember { mutableStateOf(initialPrefs.reduceMotion) }
    val soundController = rememberSoundController(enabled = soundEnabled)
    var hasCompletedOnboarding by remember { mutableStateOf(initialPrefs.hasCompletedOnboarding) }
    var localAiStats by remember { mutableStateOf(initialPrefs.localAiStats) }
    var savedGame by remember {
        mutableStateOf(offlineStorage.loadSavedGame()?.takeIf { !it.gameState.isGameOver })
    }

    var menuSettings by remember {
        mutableStateOf(initialPrefs.toMenuSettings())
    }

    FiveLinksTheme(darkTheme = isNightTheme, glazeTheme = glazeTheme) {
        CompositionLocalProvider(
            LocalProductTelemetry provides telemetry,
            LocalSoundController provides soundController,
            LocalSoundEnabled provides soundEnabled,
            LocalVibrationEnabled provides vibrationEnabled,
            LocalReduceMotion provides reduceMotion,
        ) {
            var currentScreen by remember {
                mutableStateOf(when (initialAllianceLink?.kind) {
                    AllianceLink.Kind.PLAY, AllianceLink.Kind.WATCH -> AppScreen.ONLINE_LOBBY
                    null -> AppScreen.MENU
                })
            }
            var allianceLobby by remember { mutableStateOf(initialAllianceLink != null) }
            var showWelcomePrompt by remember {
                mutableStateOf(!hasCompletedOnboarding && initialAllianceLink == null)
            }
            var roomInvite by remember { mutableStateOf(initialAllianceLink?.takeIf {
                it.kind == AllianceLink.Kind.PLAY || it.kind == AllianceLink.Kind.WATCH
            }) }
            var activeController by remember { mutableStateOf<GameController?>(null) }
            var onlineSession by remember { mutableStateOf<OnlineSession?>(null) }
            var onlineProfile by remember { mutableStateOf(onlineProfileStore.load()) }
            val scope = rememberCoroutineScope()
            val lifecycle = LocalLifecycleOwner.current.lifecycle
            val leaderboardClient = remember(onlineServerUrl) { LeaderboardClient(defaultHttpServerUrl = onlineServerUrl) }
            val serverConfigurationError = remember(onlineServerUrl, requireSecureOnline) {
                ServerConfig.validationError(onlineServerUrl, requireSecureOnline)
            }

            // Pre-warm the server (especially Render free tier) in the background on app launch
            LaunchedEffect(onlineServerUrl) {
                leaderboardClient.warmup(onlineServerUrl)
            }

            // Keep a room resumable while the app is backgrounded. A process restart creates a new
            // client later with the persisted opaque token, so the server can restore the same room.
            DisposableEffect(lifecycle, onlineSession) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> onlineSession?.pause()
                        Lifecycle.Event.ON_START -> onlineSession?.resume()
                        else -> Unit
                    }
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }

            fun exitOnline() {
                val leavingSession = onlineSession
                onlineSession = null
                activeController?.close()
                activeController = null
                currentScreen = AppScreen.MENU
                scope.launch { leavingSession?.leaveRoomAndClose() }
            }

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Crossfade(
                    targetState = currentScreen,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 350)
                ) { screen ->
                    when (screen) {
                        AppScreen.MENU -> {
                            val savedSummary = savedGame?.let { saved ->
                                val mode = if (saved.gameState.config.enableTacticalCrafting) "Chiến thuật" else "Cổ điển"
                                val turn = saved.gameState.turnNumber
                                val diffName = when (saved.aiDifficulty) {
                                    Difficulty.EASY -> "Dễ"
                                    Difficulty.MEDIUM -> "Vừa"
                                    Difficulty.HARD -> "Khó"
                                }
                                "$mode · Lượt $turn · Độ khó: $diffName"
                            }

                            MenuScreen(
                                onStartGame = { config, players, difficulty ->
                                    val isVsAi = players.any { it.isAi }
                                    val humanPlayer = players.firstOrNull { !it.isAi }
                                    var recordedFinish = false
                                    var lastTurnTracked = -1
                                    var prevOpponentChips = 0
                                    var matchSnipes = 0
                                    val controller = GameViewModel(
                                        initialConfig = config,
                                        initialPlayers = players,
                                        aiDifficulty = difficulty,
                                        onStateChanged = { nextState ->
                                            if (isVsAi && humanPlayer != null && nextState.turnNumber != lastTurnTracked) {
                                                val oppChipsNow = nextState.chips.chips.values.count { it != humanPlayer.team }
                                                if (lastTurnTracked >= 0 && nextState.lastMove?.playerId == humanPlayer.id) {
                                                    val removed = (prevOpponentChips - oppChipsNow).coerceAtLeast(0)
                                                    matchSnipes += removed
                                                }
                                                prevOpponentChips = oppChipsNow
                                                lastTurnTracked = nextState.turnNumber
                                            }
                                            if (nextState.isGameOver) {
                                                if (isVsAi && humanPlayer != null && !recordedFinish) {
                                                    recordedFinish = true
                                                    val isWin = nextState.winner == humanPlayer.team
                                                    val isDraw = nextState.winner == null
                                                    val seqCount = nextState.sequencesOf(humanPlayer.team)
                                                    val currentPrefs = offlineStorage.loadPreferences()
                                                    val cur = currentPrefs.localAiStats
                                                    val updated = cur.copy(
                                                        matchesPlayed = cur.matchesPlayed + 1,
                                                        wins = cur.wins + if (isWin) 1 else 0,
                                                        draws = cur.draws + if (isDraw) 1 else 0,
                                                        sequencesCompleted = cur.sequencesCompleted + seqCount,
                                                        snipesCount = cur.snipesCount + matchSnipes,
                                                        easyWins = cur.easyWins + if (isWin && difficulty == Difficulty.EASY) 1 else 0,
                                                        mediumWins = cur.mediumWins + if (isWin && difficulty == Difficulty.MEDIUM) 1 else 0,
                                                        hardWins = cur.hardWins + if (isWin && difficulty == Difficulty.HARD) 1 else 0,
                                                    )
                                                    offlineStorage.savePreferences(currentPrefs.copy(localAiStats = updated))
                                                    localAiStats = updated
                                                }
                                                offlineStorage.clearSavedGame()
                                                savedGame = null
                                            } else {
                                                val prevElapsed = savedGame?.elapsedSeconds ?: 0
                                                val toSave = SavedOfflineGame(
                                                    gameState = nextState,
                                                    aiDifficulty = difficulty,
                                                    elapsedSeconds = prevElapsed
                                                )
                                                offlineStorage.saveGame(toSave)
                                                savedGame = toSave
                                            }
                                        }
                                    )
                                    val initialSave = SavedOfflineGame(
                                        gameState = controller.uiState.value.gameState,
                                        aiDifficulty = difficulty,
                                        elapsedSeconds = 0
                                    )
                                    offlineStorage.saveGame(initialSave)
                                    savedGame = initialSave
                                    activeController = controller
                                    currentScreen = AppScreen.GAME
                                },
                                onResumeGame = savedGame?.let { saved ->
                                    {
                                        val isVsAi = saved.gameState.players.any { it.isAi }
                                        val humanPlayer = saved.gameState.players.firstOrNull { !it.isAi }
                                        var recordedFinish = false
                                        var lastTurnTracked = saved.gameState.turnNumber
                                        var prevOpponentChips = humanPlayer?.let { hp ->
                                            saved.gameState.chips.chips.values.count { it != hp.team }
                                        } ?: 0
                                        var matchSnipes = 0
                                        val controller = GameViewModel(
                                            initialConfig = saved.gameState.config,
                                            initialPlayers = saved.gameState.players,
                                            aiDifficulty = saved.aiDifficulty,
                                            restoredState = saved.gameState,
                                            onStateChanged = { nextState ->
                                                if (isVsAi && humanPlayer != null && nextState.turnNumber != lastTurnTracked) {
                                                    val oppChipsNow = nextState.chips.chips.values.count { it != humanPlayer.team }
                                                    if (nextState.lastMove?.playerId == humanPlayer.id) {
                                                        val removed = (prevOpponentChips - oppChipsNow).coerceAtLeast(0)
                                                        matchSnipes += removed
                                                    }
                                                    prevOpponentChips = oppChipsNow
                                                    lastTurnTracked = nextState.turnNumber
                                                }
                                                if (nextState.isGameOver) {
                                                    if (isVsAi && humanPlayer != null && !recordedFinish) {
                                                        recordedFinish = true
                                                        val isWin = nextState.winner == humanPlayer.team
                                                        val isDraw = nextState.winner == null
                                                        val seqCount = nextState.sequencesOf(humanPlayer.team)
                                                        val currentPrefs = offlineStorage.loadPreferences()
                                                        val cur = currentPrefs.localAiStats
                                                        val updated = cur.copy(
                                                            matchesPlayed = cur.matchesPlayed + 1,
                                                            wins = cur.wins + if (isWin) 1 else 0,
                                                            draws = cur.draws + if (isDraw) 1 else 0,
                                                            sequencesCompleted = cur.sequencesCompleted + seqCount,
                                                            snipesCount = cur.snipesCount + matchSnipes,
                                                            easyWins = cur.easyWins + if (isWin && saved.aiDifficulty == Difficulty.EASY) 1 else 0,
                                                            mediumWins = cur.mediumWins + if (isWin && saved.aiDifficulty == Difficulty.MEDIUM) 1 else 0,
                                                            hardWins = cur.hardWins + if (isWin && saved.aiDifficulty == Difficulty.HARD) 1 else 0,
                                                        )
                                                        offlineStorage.savePreferences(currentPrefs.copy(localAiStats = updated))
                                                        localAiStats = updated
                                                    }
                                                    offlineStorage.clearSavedGame()
                                                    savedGame = null
                                                } else {
                                                    val prevElapsed = savedGame?.elapsedSeconds ?: saved.elapsedSeconds
                                                    val toSave = SavedOfflineGame(
                                                        gameState = nextState,
                                                        aiDifficulty = saved.aiDifficulty,
                                                        elapsedSeconds = prevElapsed
                                                    )
                                                    offlineStorage.saveGame(toSave)
                                                    savedGame = toSave
                                                }
                                            }
                                        )
                                        activeController = controller
                                        currentScreen = AppScreen.GAME
                                    }
                                },
                                onDiscardSavedGame = {
                                    offlineStorage.clearSavedGame()
                                    savedGame = null
                                },
                                savedGameSummary = savedSummary,
                                onStartOnline = {
                                    allianceLobby = false
                                    currentScreen = AppScreen.ONLINE_LOBBY
                                },
                                onStartAlliance = {
                                    allianceLobby = true
                                    currentScreen = AppScreen.ONLINE_LOBBY
                                },
                                settings = menuSettings,
                                onSettingsChange = { newSettings ->
                                    menuSettings = newSettings
                                    offlineStorage.savePreferences(
                                        offlineStorage.loadPreferences().copy(
                                            opponentType = newSettings.opponentType,
                                            aiDifficulty = newSettings.aiDifficulty,
                                            enableTactical = newSettings.enableTactical,
                                            sequenceToWin = newSettings.sequenceToWin,
                                        )
                                    )
                                },
                                isNightTheme = isNightTheme,
                                onToggleNightTheme = { glazeTheme = if (it) GlazeTheme.TRA_DEM else GlazeTheme.HOA_LAM },
                                glazeTheme = glazeTheme,
                                onSelectGlazeTheme = { glazeTheme = it },
                                soundEnabled = soundEnabled,
                                onToggleSound = { enabled ->
                                    soundEnabled = enabled
                                    offlineStorage.savePreferences(offlineStorage.loadPreferences().copy(soundEnabled = enabled))
                                    if (enabled) soundController.playChipPlace()
                                },
                                vibrationEnabled = vibrationEnabled,
                                onToggleVibration = { enabled ->
                                    vibrationEnabled = enabled
                                    offlineStorage.savePreferences(offlineStorage.loadPreferences().copy(vibrationEnabled = enabled))
                                },
                                reduceMotion = reduceMotion,
                                onToggleReduceMotion = { enabled ->
                                    reduceMotion = enabled
                                    offlineStorage.savePreferences(offlineStorage.loadPreferences().copy(reduceMotion = enabled))
                                },
                                onStartTutorial = {
                                    showWelcomePrompt = false
                                    currentScreen = AppScreen.TUTORIAL
                                },
                                playerId = onlineProfile.publicPlayerId,
                                onlineProfile = onlineProfile,
                                onUpdateOnlineProfile = { updated ->
                                    onlineProfile = updated
                                    onlineProfileStore.save(updated)
                                },
                                localAiStats = localAiStats,
                                serverUrl = onlineServerUrl,
                            )

                            if (showWelcomePrompt) {
                                MessageBox(
                                    title = "Chào Mừng Đến Họa Men",
                                    message = "Chiến thuật gốm Chu Đậu kết hợp bộ thẻ Tứ Quý và Mạch Ngũ Liên. Xem hướng dẫn nhanh 1 phút trước khi khai cuộc?",
                                    confirmText = "Hướng dẫn",
                                    dismissText = "Bỏ qua",
                                    onConfirm = {
                                        showWelcomePrompt = false
                                        currentScreen = AppScreen.TUTORIAL
                                    },
                                    onDismiss = {
                                        showWelcomePrompt = false
                                        hasCompletedOnboarding = true
                                        offlineStorage.savePreferences(
                                            offlineStorage.loadPreferences().copy(hasCompletedOnboarding = true)
                                        )
                                    }
                                )
                            }
                        }

                        AppScreen.ONLINE_LOBBY -> OnlineLobbyScreen(
                            session = onlineSession,
                            initialPlayerName = onlineProfile.playerName,
                            allianceOnly = allianceLobby,
                            serverConfigurationError = serverConfigurationError,
                            invite = roomInvite,
                            onInviteConsumed = { roomInvite = null },
                            shareBase = allianceShareBase,
                            openNative = openNativeAllianceLink,
                            showInviteQr = showAllianceInviteQr,
                            onConnect = { playerName ->
                                onlineSession?.close()
                                val profile = onlineProfile.takeIf {
                                    it.playerName == playerName && it.publicPlayerId != null
                                } ?: OnlineProfile(playerName = playerName)
                                onlineProfile = profile
                                onlineProfileStore.save(profile)
                                onlineSession = OnlineSession(
                                    OnlineClient(
                                        playerName = playerName,
                                        scope = scope,
                                        url = onlineServerUrl.trim(),
                                        initialSessionToken = profile.sessionToken,
                                        onSessionTokenChanged = { token ->
                                            if (token == null) {
                                                onlineProfile = OnlineProfile(playerName = playerName)
                                                onlineProfileStore.save(onlineProfile)
                                            }
                                        },
                                        onWelcome = { welcome ->
                                            onlineProfile = OnlineProfile(
                                                playerName = playerName,
                                                sessionToken = welcome.sessionToken,
                                                publicPlayerId = welcome.playerId,
                                            )
                                            onlineProfileStore.save(onlineProfile)
                                        },
                                    ),
                                    scope,
                                ).also { it.start() }
                            },
                            onEnterGame = {
                                onlineSession?.let { session ->
                                    activeController = OnlineGameController(session, scope)
                                    currentScreen = AppScreen.GAME
                                }
                            },
                            onExit = ::exitOnline,
                        )

                        AppScreen.GAME -> {
                            val controller = activeController
                            if (controller != null) {
                                val initialElapsed = remember(controller) {
                                    if (controller is OnlineGameController) 0 else (savedGame?.elapsedSeconds ?: 0)
                                }
                                GameScreen(
                                    controller = controller,
                                    initialElapsedSeconds = initialElapsed,
                                    onElapsedSecondsChanged = { sec ->
                                        if (controller !is OnlineGameController) {
                                            val currentSaved = savedGame
                                            if (currentSaved != null && !currentSaved.gameState.isGameOver) {
                                                val updated = currentSaved.copy(elapsedSeconds = sec)
                                                offlineStorage.saveGame(updated)
                                                savedGame = updated
                                            }
                                        }
                                    },
                                    onExitToMenu = {
                                        if (controller is OnlineGameController) {
                                            exitOnline()
                                        } else {
                                            controller.close()
                                            activeController = null
                                            currentScreen = AppScreen.MENU
                                            savedGame = offlineStorage.loadSavedGame()?.takeIf { !it.gameState.isGameOver }
                                        }
                                    }
                                )
                            }
                        }

                        AppScreen.TUTORIAL -> TutorialScreen(
                            onFinishTutorial = {
                                hasCompletedOnboarding = true
                                offlineStorage.savePreferences(offlineStorage.loadPreferences().copy(hasCompletedOnboarding = true))
                                currentScreen = AppScreen.MENU
                            }
                        )
                    }
                }
            }
        }
    }
}
