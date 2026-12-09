package com.karasuma.fivelinks.fivelinks_cmp.ui.screens.menu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karasuma.fivelinks.fivelinks_cmp.ai.Difficulty
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameConfig
import com.karasuma.fivelinks.fivelinks_cmp.domain.Player
import com.karasuma.fivelinks.fivelinks_cmp.domain.Rank
import com.karasuma.fivelinks.fivelinks_cmp.domain.Suit
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineProfile
import com.karasuma.fivelinks.fivelinks_cmp.online.ServerConfig
import com.karasuma.fivelinks.fivelinks_cmp.storage.LocalAiStats
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.BoOCartoucheButton
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.ChuDauDialogFrame
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.ChuDauScreenFrame
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.ChuDauSettingsButton
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.LeaderboardDialog
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.LineIcon
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.LineIconView
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.LocalReduceMotion
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PlayingCardFace
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainPlaqueStyle
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainSurfacePanel
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.RulesDialog
import com.karasuma.fivelinks.fivelinks_cmp.ui.screens.menu.components.SegmentedSelector
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauSerifFamily
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMist
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltWash
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GlazeTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.PureWhite
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.VanhNauSoCoLa
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.chudau_hero_plate
import kotlin.random.Random
import org.jetbrains.compose.resources.painterResource

enum class OpponentType {
    AI,
    LOCAL_PASS_AND_PLAY,
    ONLINE,
}

/** Lobby choices, hoisted so they survive a round trip to the game screen. */
data class MenuSettings(
    val opponentType: OpponentType = OpponentType.AI,
    val aiDifficulty: Difficulty = Difficulty.MEDIUM,
    val enableTactical: Boolean = true,
    val sequenceToWin: Int = 2
)

@Composable
fun MenuScreen(
    onStartGame: (GameConfig, List<Player>, Difficulty) -> Unit,
    onResumeGame: (() -> Unit)? = null,
    onDiscardSavedGame: (() -> Unit)? = null,
    savedGameSummary: String? = null,
    onStartOnline: () -> Unit = {},
    modifier: Modifier = Modifier,
    settings: MenuSettings = MenuSettings(),
    onSettingsChange: (MenuSettings) -> Unit = {},
    isNightTheme: Boolean = false,
    onToggleNightTheme: (Boolean) -> Unit = {},
    glazeTheme: GlazeTheme = if (isNightTheme) GlazeTheme.TRA_DEM else GlazeTheme.HOA_LAM,
    onSelectGlazeTheme: (GlazeTheme) -> Unit = { onToggleNightTheme(it.isNight) },
    soundEnabled: Boolean = true,
    onToggleSound: (Boolean) -> Unit = {},
    vibrationEnabled: Boolean = true,
    onToggleVibration: (Boolean) -> Unit = {},
    onStartTutorial: () -> Unit = {},
    playerId: String? = null,
    onlineProfile: OnlineProfile = OnlineProfile(),
    onUpdateOnlineProfile: (OnlineProfile) -> Unit = {},
    localAiStats: LocalAiStats = LocalAiStats(),
    serverUrl: String = ServerConfig.DEV_URL,
    onStartAlliance: (() -> Unit)? = null,
    reduceMotion: Boolean = false,
    onToggleReduceMotion: (Boolean) -> Unit = {},
) {
    var showRules by remember { mutableStateOf(false) }
    var showLeaderboard by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val isNight = FiveLinksTheme.colors.isNight
    val effectiveReduceMotion = reduceMotion || LocalReduceMotion.current

    val hasResumeCard = savedGameSummary != null && onResumeGame != null

    ChuDauScreenFrame(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.height(if (hasResumeCard) 14.dp else 28.dp))

                // Hand-painted 15th-century Chu Đậu ceramic hero medallion
                ChuDauHeroPlate(
                    reduceMotion = effectiveReduceMotion,
                    size = if (hasResumeCard) 182.dp else 224.dp
                )

                Spacer(modifier = Modifier.height(if (hasResumeCard) 8.dp else 14.dp))

                // Graceful Vietnamese calligraphic wordmark & quiet subtitle
                Text(
                    text = "Họa Men",
                    fontFamily = ChuDauCalligraphyFont,
                    fontSize = if (hasResumeCard) 48.sp else 54.sp,
                    lineHeight = if (hasResumeCard) 58.sp else 66.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.5.sp,
                    color = if (isNight) MenTroTrauLight else CobaltInkDeep,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Gốm Hoa Lam · Chiến Thuật · Lò Nung",
                    fontFamily = ChuDauSerifFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.6.sp,
                    color = if (isNight) CobaltMist.copy(alpha = 0.8f) else CobaltMid.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(if (hasResumeCard) 14.dp else 20.dp))

                // Optional slim resume ceramic ticket when an unfinished offline match exists
                if (savedGameSummary != null && onResumeGame != null) {
                    ResumeMatchCard(
                        summary = savedGameSummary,
                        reduceMotion = effectiveReduceMotion,
                        onResume = onResumeGame,
                        onDiscard = onDiscardSavedGame ?: {},
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // 3 Sculpted Chu Đậu "Bổ Ô" Cartouche Mode Buttons
                val localOpponent = if (settings.opponentType == OpponentType.ONLINE) {
                    OpponentType.AI
                } else {
                    settings.opponentType
                }
                val startSubtitle = when (localOpponent) {
                    OpponentType.AI -> "Đấu trí AI (${settings.aiDifficulty.label()}) · ${if (settings.enableTactical) "Phối Men" else "Cổ điển"}"
                    else -> "2 người cùng máy · ${settings.sequenceToWin} mạch thắng"
                }

                BoOCartoucheButton(
                    title = "Bắt Đầu Ván Đấu",
                    subtitle = startSubtitle,
                    style = PorcelainPlaqueStyle.COBALT_PRIMARY,
                    onClick = {
                        val effectiveSettings = if (settings.opponentType == OpponentType.ONLINE) {
                            settings.copy(opponentType = OpponentType.AI)
                        } else {
                            settings
                        }
                        startGame(effectiveSettings, onStartGame)
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                BoOCartoucheButton(
                    title = "Sảnh Trực Tuyến",
                    subtitle = "Đấu trí 1v1 · Phòng mã",
                    style = PorcelainPlaqueStyle.IVORY_SECONDARY,
                    onClick = onStartOnline
                )

                Spacer(modifier = Modifier.height(if (hasResumeCard) 12.dp else 20.dp))

                // Quiet Serif Footer Links (Xếp hạng · Sổ luật · Hướng dẫn)
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FooterCeramicLink(
                        label = "Xếp hạng",
                        isNight = isNight,
                        onClick = { showLeaderboard = true }
                    )
                    FooterDot(isNight)
                    FooterCeramicLink(
                        label = "Sổ luật",
                        isNight = isNight,
                        onClick = { showRules = true }
                    )
                    FooterDot(isNight)
                    FooterCeramicLink(
                        label = "Hướng dẫn",
                        isNight = isNight,
                        onClick = onStartTutorial
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Placed AFTER scrollable Column so top-right Settings medallion always stays on top & clickable
            ChuDauSettingsButton(
                onClick = { showSettings = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 18.dp, end = 20.dp)
            )
        }

        if (showSettings) {
            CeramicSettingsDialog(
                settings = settings,
                onSettingsChange = onSettingsChange,
                glazeTheme = glazeTheme,
                onSelectGlazeTheme = onSelectGlazeTheme,
                soundEnabled = soundEnabled,
                onToggleSound = onToggleSound,
                vibrationEnabled = vibrationEnabled,
                onToggleVibration = onToggleVibration,
                reduceMotion = reduceMotion,
                onToggleReduceMotion = onToggleReduceMotion,
                onDismiss = { showSettings = false }
            )
        }

        if (showRules) {
            RulesDialog(onDismiss = { showRules = false })
        }

        if (showLeaderboard) {
            LeaderboardDialog(
                playerId = onlineProfile.publicPlayerId ?: playerId,
                onlineProfile = onlineProfile,
                onUpdateOnlineProfile = onUpdateOnlineProfile,
                localAiStats = localAiStats,
                serverUrl = serverUrl,
                onDismiss = { showLeaderboard = false }
            )
        }
    }
}

@Composable
private fun ChuDauHeroPlate(
    reduceMotion: Boolean,
    size: androidx.compose.ui.unit.Dp = 224.dp
) {
    val settle = remember { Animatable(if (reduceMotion) 1f else 0.90f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            settle.snapTo(1f)
        } else {
            settle.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow))
        }
    }
    val colors = FiveLinksTheme.colors
    // Living ceramic motion: gentle breathing glaze sheen + floating tea-mist ink petals
    val sheen = if (reduceMotion) -1f else {
        val t = rememberInfiniteTransition()
        val v by t.animateFloat(
            initialValue = -0.7f,
            targetValue = 1.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            )
        )
        v
    }
    val drift = if (reduceMotion) 0f else {
        val t = rememberInfiniteTransition()
        val v by t.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            )
        )
        v
    }

    Box(
        modifier = Modifier.size(size + 26.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft kiln spotlight halo + floating translucent cobalt petal motes
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.filigreeTint.copy(alpha = if (colors.isNight) 0.16f else 0.10f),
                        Color.Transparent
                    ),
                    radius = this.size.minDimension * 0.52f
                )
            )
            if (!reduceMotion) {
                val moteSeeds = listOf(
                    Triple(0.14f, 0.25f, 4.5f),
                    Triple(0.86f, 0.20f, 3.8f),
                    Triple(0.08f, 0.68f, 3.2f),
                    Triple(0.92f, 0.72f, 4.0f),
                    Triple(0.50f, 0.05f, 3.0f)
                )
                moteSeeds.forEachIndexed { idx, (bx, by, rDp) ->
                    val phase = (drift + idx * 0.21f) % 1f
                    val yShift = (0.5f - phase) * 26.dp.toPx()
                    val xSway = kotlin.math.sin(phase * 2.0 * kotlin.math.PI).toFloat() * 8.dp.toPx()
                    val alpha = (kotlin.math.sin(phase * kotlin.math.PI).toFloat() * 0.32f).coerceIn(0f, 0.32f)
                    drawCircle(
                        color = colors.filigreeTint.copy(alpha = alpha),
                        radius = rDp.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(
                            this.size.width * bx + xSway,
                            this.size.height * by + yShift
                        )
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = settle.value
                    scaleY = settle.value
                }
                .clip(CircleShape)
        ) {
            Image(
                painter = painterResource(Res.drawable.chudau_hero_plate),
                contentDescription = "Đĩa gốm hoa lam Chu Đậu Họa Men",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            // Sweeping glossy ceramic glaze glint across the curved dish
            if (sheen in -0.2f..1.4f) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = this.size.width * sheen
                    val band = this.size.width * 0.26f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                PureWhite.copy(alpha = 0.26f),
                                Color.Transparent
                            ),
                            start = androidx.compose.ui.geometry.Offset(cx - band, 0f),
                            end = androidx.compose.ui.geometry.Offset(cx + band, this.size.height)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterCeramicLink(
    label: String,
    isNight: Boolean,
    onClick: () -> Unit
) {
    Text(
        text = label,
        fontFamily = ChuDauSerifFamily,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        color = if (isNight) CobaltMist else CobaltInkDeep,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    )
}

@Composable
private fun FooterDot(isNight: Boolean) {
    Text(
        text = "·",
        fontFamily = ChuDauSerifFamily,
        fontSize = 14.sp,
        color = if (isNight) CobaltWash else CobaltWash,
        modifier = Modifier.padding(horizontal = 2.dp)
    )
}

@Composable
private fun CeramicSettingsDialog(
    settings: MenuSettings,
    onSettingsChange: (MenuSettings) -> Unit,
    glazeTheme: GlazeTheme,
    onSelectGlazeTheme: (GlazeTheme) -> Unit,
    soundEnabled: Boolean,
    onToggleSound: (Boolean) -> Unit,
    vibrationEnabled: Boolean,
    onToggleVibration: (Boolean) -> Unit,
    reduceMotion: Boolean,
    onToggleReduceMotion: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val difficulties = Difficulty.entries
    val glazeOptions = GlazeTheme.entries
    val localModeIndex = if (settings.opponentType == OpponentType.LOCAL_PASS_AND_PLAY) 1 else 0

    ChuDauDialogFrame(
        onDismiss = onDismiss,
        eyebrow = "THIẾT LẬP",
        title = "Tùy Chỉnh Xưởng Gốm",
        maxWidth = 430.dp,
        maxHeight = 670.dp,
        footer = {
            BoOCartoucheButton(
                title = "Xong",
                style = PorcelainPlaqueStyle.COBALT_PRIMARY,
                onClick = onDismiss
            )
        }
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            SectionLabel("CHẾ ĐỘ VÁN CHƠI CỤC BỘ")
            SegmentedSelector(
                options = listOf("Đấu với AI", "2 người cùng máy"),
                selectedIndex = localModeIndex,
                onSelect = { idx ->
                    val next = if (idx == 0) OpponentType.AI else OpponentType.LOCAL_PASS_AND_PLAY
                    onSettingsChange(settings.copy(opponentType = next))
                }
            )

            AnimatedVisibility(
                visible = localModeIndex == 0,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    SectionLabel("ĐỘ KHÓ AI")
                    SegmentedSelector(
                        options = difficulties.map { it.label() },
                        selectedIndex = difficulties.indexOf(settings.aiDifficulty),
                        onSelect = { index ->
                            onSettingsChange(settings.copy(aiDifficulty = difficulties[index]))
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            SectionLabel("MỤC TIÊU KẾT MẠCH")
            SegmentedSelector(
                options = listOf("1 mạch · Nhanh", "2 mạch · Chuẩn"),
                selectedIndex = settings.sequenceToWin - 1,
                onSelect = { index ->
                    onSettingsChange(settings.copy(sequenceToWin = index + 1))
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
            SectionLabel("DÒNG MEN GỐM")
            SegmentedSelector(
                options = glazeOptions.map { it.label },
                selectedIndex = glazeOptions.indexOf(glazeTheme).coerceAtLeast(0),
                onSelect = { idx -> onSelectGlazeTheme(glazeOptions[idx]) }
            )

            Spacer(modifier = Modifier.height(10.dp))
            PanelDivider()
            SettingToggle(
                icon = LineIcon.KilnFlame,
                title = "Luật Phối Men & Lò Nung",
                subtitle = "Phối Men, Tứ Quý Khai Lò, Hỏa Biến & Hỏa Lực",
                checked = settings.enableTactical,
                onCheckedChange = { onSettingsChange(settings.copy(enableTactical = it)) }
            )

            PanelDivider()
            SettingToggle(
                icon = LineIcon.Sparkle,
                title = "Âm thanh gốm sứ",
                subtitle = "Tiếng gốm & chuông ngũ cung",
                checked = soundEnabled,
                onCheckedChange = onToggleSound
            )

            PanelDivider()
            SettingToggle(
                icon = LineIcon.Haptic,
                title = "Rung phản hồi",
                subtitle = "Rung nhẹ khi điểm men",
                checked = vibrationEnabled,
                onCheckedChange = onToggleVibration
            )

            PanelDivider()
            SettingToggle(
                icon = LineIcon.Stillness,
                title = "Giảm chuyển động",
                subtitle = "Giữ mặt đĩa tĩnh khi chơi",
                checked = reduceMotion,
                onCheckedChange = onToggleReduceMotion,
            )
        }
    }
}

@Composable
private fun ResumeMatchCard(
    summary: String,
    reduceMotion: Boolean,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
) {
    val cardShape = RoundedCornerShape(14.dp)
    val isNight = FiveLinksTheme.colors.isNight
    val cleanSummary = remember(summary) {
        summary.replace("Độ khó: ", "AI ")
    }

    val dotAlpha = if (reduceMotion) {
        0.9f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "resumePulse")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dotAlpha"
        )
        animated
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isNight) 6.dp else 6.dp,
                shape = cardShape,
                ambientColor = CobaltInkDeep.copy(alpha = 0.14f),
                spotColor = CobaltInkDeep.copy(alpha = 0.18f)
            )
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.1.dp, VanhNauSoCoLa.copy(alpha = 0.55f), cardShape)
            .clickable(role = Role.Button, onClick = onResume)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(44.dp),
            contentAlignment = Alignment.Center
        ) {
            PlayingCardFace(
                card = Card(Suit.SPADES, Rank.TEN),
                width = 23.dp,
                showJackRole = true,
                modifier = Modifier.graphicsLayer {
                    translationX = -5.dp.toPx()
                    rotationZ = -8f
                    shadowElevation = 3.dp.toPx()
                    shape = RoundedCornerShape(4.dp)
                }
            )
            PlayingCardFace(
                card = Card(Suit.HEARTS, Rank.NINE),
                width = 23.dp,
                showJackRole = true,
                modifier = Modifier.graphicsLayer {
                    translationX = 5.dp.toPx()
                    translationY = 2.dp.toPx()
                    rotationZ = 8f
                    shadowElevation = 5.dp.toPx()
                    shape = RoundedCornerShape(4.dp)
                }
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(TamThaiSon)
                        .alpha(dotAlpha)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "VÁN ĐANG DỞ",
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = TamThaiSon
                )
            }
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = "Tiếp tục ván đấu",
                fontFamily = ChuDauSerifFamily,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = cleanSummary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(role = Role.Button, onClick = onDiscard),
            contentAlignment = Alignment.Center
        ) {
            LineIconView(
                icon = LineIcon.Close,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
                strokeWidth = 2.2f
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(CobaltMid)
                .clickable(role = Role.Button, onClick = onResume),
            contentAlignment = Alignment.Center
        ) {
            LineIconView(
                icon = LineIcon.ArrowRight,
                color = MenTroTrauLight,
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.4f
            )
        }
    }
}

private fun startGame(
    settings: MenuSettings,
    onStartGame: (GameConfig, List<Player>, Difficulty) -> Unit
) {
    val baseConfig = if (settings.enableTactical) {
        GameConfig.tactical(playerCount = 2, teams = 2)
    } else {
        GameConfig.soloVsAi()
    }
    val config = baseConfig.copy(sequenceToWin = settings.sequenceToWin, seed = Random.nextLong())

    val players = if (settings.opponentType == OpponentType.AI) {
        listOf(
            Player(id = "p0", name = "Người chơi", team = Team.BLUE, isAi = false),
            Player(id = "p1", name = "AI (${settings.aiDifficulty.label()})", team = Team.RED, isAi = true)
        )
    } else {
        listOf(
            Player(id = "p0", name = "Xưởng Hoa Lam", team = Team.BLUE, isAi = false),
            Player(id = "p1", name = "Xưởng Tam Thái Son", team = Team.RED, isAi = false)
        )
    }
    onStartGame(config, players, settings.aiDifficulty)
}

private fun Difficulty.label(): String = when (this) {
    Difficulty.EASY -> "Dễ"
    Difficulty.MEDIUM -> "Vừa"
    Difficulty.HARD -> "Khó"
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
    )
}

@Composable
private fun PanelDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun SettingToggle(
    icon: LineIcon,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val isNight = FiveLinksTheme.colors.isNight
    val accent = if (isNight) CobaltMist else CobaltMid

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = if (isNight) 0.14f else 0.09f)),
            contentAlignment = Alignment.Center
        ) {
            LineIconView(icon = icon, color = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MenTroTrauLight,
                checkedTrackColor = CobaltMid,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
fun MenuScreenPreview() {
    FiveLinksTheme {
        MenuScreen(
            onStartGame = { _, _, _ -> },
            onStartAlliance = {}
        )
    }
}

@Composable
@Preview(showBackground = true, showSystemUi = true)
fun MenuScreenNightPreview() {
    FiveLinksTheme(darkTheme = true) {
        MenuScreen(
            onStartGame = { _, _, _ -> },
            onStartAlliance = {},
            isNightTheme = true
        )
    }
}
