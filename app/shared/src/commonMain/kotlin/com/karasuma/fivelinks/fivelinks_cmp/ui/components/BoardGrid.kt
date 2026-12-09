package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.isTwoEyedJack
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiLuc
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.VanhNauSoCoLa
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.art_bua_gom
import fivelinks_cmp.app.shared.generated.resources.art_but_long
import fivelinks_cmp.app.shared.generated.resources.seal_hoa_luc
import fivelinks_cmp.app.shared.generated.resources.seal_phoi_men
import fivelinks_cmp.app.shared.generated.resources.seal_phong_but
import fivelinks_cmp.app.shared.generated.resources.seal_ran_men
import fivelinks_cmp.app.shared.generated.resources.seal_trien_son
import fivelinks_cmp.app.shared.generated.resources.seal_tu_quy
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasuma.fivelinks.fivelinks_cmp.NoImpactHaptics
import com.karasuma.fivelinks.fivelinks_cmp.audio.LocalSoundController
import com.karasuma.fivelinks.fivelinks_cmp.audio.LocalVibrationEnabled
import com.karasuma.fivelinks.fivelinks_cmp.domain.BoardPosition
import com.karasuma.fivelinks.fivelinks_cmp.domain.ChipSequence
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.Move
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.rememberImpactHaptics
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.BrandDark
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.BrandRed
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GoldAccent
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GoldGlow
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.PureWhite
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.primaryColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun BoardGrid(
    gameState: GameState,
    validPlacementPositions: Set<BoardPosition>,
    validSnipePositions: Set<BoardPosition>,
    onCellClick: (BoardPosition) -> Unit,
    modifier: Modifier = Modifier,
    validGlazePositions: Set<BoardPosition> = emptySet(),
    guidedPosition: BoardPosition? = null,
    guidedLabel: String? = null,
    hoveredPosition: BoardPosition? = null,
    onBoardPositioned: ((Rect) -> Unit)? = null,
    interactive: Boolean = true,
    playMoveEffects: Boolean = true,
) {
    val lastMovePos: BoardPosition? = when (val lm = gameState.lastMove) {
        is Move.Place -> lm.position
        is Move.CraftPlace -> lm.position
        is Move.CraftTuQuy -> lm.position
        is Move.Remove -> lm.position
        is Move.CraftRemove -> lm.position
        is Move.KilnPlace -> lm.position
        is Move.KilnRemove -> lm.position
        is Move.KilnGlaze -> lm.position
        else -> null
    }
    // While a card or kiln power is selected everything that is not a legal target is dimmed.
    val hasTargets = validPlacementPositions.isNotEmpty() || validSnipePositions.isNotEmpty() || validGlazePositions.isNotEmpty()
    val reduceMotion = LocalReduceMotion.current
    val needsPulse = hasTargets || gameState.completedSequence.isNotEmpty() || lastMovePos != null

    // One shared pulse for targets & "Ngọc Đã Nung Chín" locked-sequence jade luster.
    val pulse = if (reduceMotion || !needsPulse) remember { mutableStateOf(0.5f) }
    else rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (hasTargets) 750 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    val colors = FiveLinksTheme.colors
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val soundController = LocalSoundController.current
    val impact = if (vibrationEnabled) rememberImpactHaptics() else NoImpactHaptics

    // Tactile porcelain & calligraphy ceremony animatables
    val scope = rememberCoroutineScope()
    val vanishing = remember { mutableStateOf<Map<Int, Team>>(emptyMap()) }
    val burstIsWipe = remember { mutableStateOf(false) }
    val vanish = remember { Animatable(1f) }
    val wave = remember { Animatable(1f) }
    val strikeTarget = remember { mutableStateOf<BoardPosition?>(null) }
    val strikeProgress = remember { Animatable(1f) }
    val brushSweepSeq = remember { mutableStateOf<ChipSequence?>(null) }
    val brushSweepProgress = remember { Animatable(1f) }
    val sealKind = remember { mutableStateOf<CeremonySealKind?>(null) }
    val sealProgress = remember { Animatable(1f) }
    val flyingCard = remember { mutableStateOf<Pair<Card, BoardPosition>?>(null) }
    val flyProgress = remember { Animatable(1f) }
    val lastSeen = remember { arrayOf(gameState) }
    LaunchedEffect(gameState) {
        val before = lastSeen[0]
        lastSeen[0] = gameState
        if (!playMoveEffects) return@LaunchedEffect
        val move = gameState.lastMove
        if (gameState.turnNumber <= before.turnNumber) return@LaunchedEffect
        // A passed turn repeats the previous move; do not replay its effects.
        if (gameState.lastMove == before.lastMove) return@LaunchedEffect

        // Play sound cues for state changes
        when (move) {
            is Move.Place, is Move.CraftPlace, is Move.CraftTuQuy, is Move.KilnPlace, is Move.KilnGlaze -> soundController.playChipPlace()
            is Move.Remove, is Move.CraftRemove, is Move.KilnRemove -> soundController.playChipSnipe()
            is Move.DivineWipe -> soundController.playDivineWipe()
            else -> Unit
        }
        val completedNewSeq = gameState.completedSequence.size > before.completedSequence.size
        if (completedNewSeq) {
            soundController.playSequenceComplete()
        }

        // Ghost porcelain card gliding into the landing cell (skip only on reduceMotion)
        val flightData: Pair<Card, BoardPosition>? = if (reduceMotion) null else when (move) {
            is Move.Place -> move.card to move.position
            is Move.CraftPlace -> move.card1 to move.position
            is Move.CraftTuQuy -> move.cards.first() to move.position
            else -> null
        }
        if (flightData != null) {
            scope.launch {
                flyingCard.value = flightData
                flyProgress.snapTo(0f)
                flyProgress.animateTo(1f, tween(durationMillis = 390, easing = FastOutSlowInEasing))
                flyingCard.value = null
            }
        }

        // Sweep the real bamboo-and-porcelain calligraphy brush across any newly completed 5-link!
        if (completedNewSeq) {
            val newestSeq = gameState.completedSequence.lastOrNull()
            if (newestSeq != null) {
                scope.launch {
                    brushSweepSeq.value = newestSeq
                    brushSweepProgress.snapTo(0f)
                    brushSweepProgress.animateTo(1f, tween(durationMillis = 1480, easing = LinearEasing))
                    brushSweepSeq.value = null
                }
            }
        }

        // 6 Distinct Hand-Carved Ceramic Kiln Seals for signature Họa Men 2.0 moments
        val ceremonySeal = when {
            completedNewSeq -> CeremonySealKind.KET_MACH
            move is Move.CraftTuQuy -> CeremonySealKind.TU_QUY
            move is Move.KilnPlace || move is Move.KilnRemove || move is Move.KilnGlaze || move is Move.DivineWipe -> CeremonySealKind.HOA_LUC
            move is Move.CraftPlace || move is Move.CraftRemove -> CeremonySealKind.PHOI_MEN
            move is Move.Remove -> CeremonySealKind.RAN_MEN
            move is Move.Place && move.card.isTwoEyedJack() -> CeremonySealKind.PHONG_BUT
            else -> null
        }
        val hasMalletStrike = move is Move.Remove || move is Move.CraftRemove || move is Move.KilnRemove
        if (ceremonySeal != null) {
            scope.launch {
                sealKind.value = ceremonySeal
                sealProgress.snapTo(0f)
                // Always let the wooden mallet smash OR calligraphy brush 5-link sweep shine unobstructed first!
                val stampDelay = when {
                    hasMalletStrike -> MalletImpactMillis + 280
                    ceremonySeal == CeremonySealKind.KET_MACH -> 1080
                    else -> 0
                }
                sealProgress.animateTo(1f, tween(durationMillis = 1200, delayMillis = stampDelay, easing = LinearEasing))
                sealKind.value = null
            }
        }

        if (move !is Move.Remove && move !is Move.CraftRemove && move !is Move.KilnRemove && move !is Move.DivineWipe) return@LaunchedEffect

        val isWipe = move is Move.DivineWipe
        val gone = before.chips.chips.filterKeys { it !in gameState.chips.chips }
        val snipeTarget = when (move) {
            is Move.Remove -> move.position
            is Move.CraftRemove -> move.position
            is Move.KilnRemove -> move.position
            else -> null
        }
        // Launched outside this effect so the next move cannot cut the animation short.
        if (isWipe) {
            impact.quake()
            scope.launch {
                wave.snapTo(0f)
                wave.animateTo(1f, tween(durationMillis = 1800, easing = LinearEasing))
            }
        }
        if (snipeTarget != null) {
            scope.launch {
                strikeTarget.value = snipeTarget
                strikeProgress.snapTo(0f)
                strikeProgress.animateTo(1f, tween(durationMillis = MalletStrikeMillis, easing = LinearEasing))
                strikeTarget.value = null
            }
            scope.launch {
                delay(MalletImpactMillis.toLong())
                impact.strike()
            }
        }
        if (gone.isNotEmpty()) {
            scope.launch {
                vanishing.value = gone
                burstIsWipe.value = isWipe
                vanish.snapTo(0f)
                if (!isWipe) {
                    // Vibrate the moment the cracked ceramic stone breaks into shards.
                    launch {
                        snapshotFlow { vanish.value }.first { it >= ShatterCrackPhase }
                        impact.shatter()
                    }
                }
                // Struck ceramic stone holds until the wooden mallet hits it, then cracks & shatters!
                val spec = if (isWipe) {
                    tween<Float>(durationMillis = 1400, easing = LinearEasing)
                } else {
                    tween(durationMillis = 950, delayMillis = MalletImpactMillis, easing = LinearEasing)
                }
                vanish.animateTo(1f, spec)
                vanishing.value = emptyMap()
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val boardDim = when {
            maxWidth > 10.dp && maxHeight > 10.dp -> minOf(maxWidth, maxHeight)
            maxWidth > 10.dp -> maxWidth
            else -> 320.dp
        }
        val woodTrayPad = 4.dp
        val innerLipPad = 4.dp
        val framePadding = woodTrayPad + innerLipPad
        val cellSize = (boardDim - framePadding * 2) / 10
        val outerTrayShape = RoundedCornerShape(20.dp)
        val innerPorcelainShape = RoundedCornerShape(16.dp)

        // Outer unclipped container lets the wooden mallet & kiln seals overhang cleanly above the tray rim
        Box(modifier = Modifier.size(boardDim)) {
            // Sculpted 3D Rosewood & Chu Đậu Porcelain Tea-Table Tray
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Keep the board tray completely still when Reduce Motion is enabled
                        if (reduceMotion) return@graphicsLayer
                        // Hỏa Biến: a deep kiln quake. Rạn Men: a sharp ceramic crack & shatter shake.
                        val quake = wave.value / 0.5f
                        val shatter = if (!burstIsWipe.value && vanishing.value.isNotEmpty()) {
                            (vanish.value - ShatterCrackPhase) / 0.4f
                        } else {
                            1f
                        }
                        val bump = (strikeProgress.value - MalletImpactFraction) / 0.14f
                        val quakePx = 11.dp.toPx()
                        val shatterPx = 7.dp.toPx()
                        translationX = shake(quake, 12f, 0f) * quakePx + shake(shatter, 7f, 0f) * shatterPx
                        translationY = shake(quake, 9f, 0.3f) * quakePx * 0.6f +
                            shake(shatter, 5f, 0.25f) * shatterPx * 0.7f +
                            bump(bump) * 3.dp.toPx()
                        rotationZ = shake(quake, 7f, 0.15f) * 1.6f + shake(shatter, 6f, 0.1f) * 1.1f
                    }
                    .shadow(
                        elevation = if (colors.isNight) 14.dp else 18.dp,
                        shape = outerTrayShape,
                        ambientColor = Color.Black.copy(alpha = 0.38f),
                        spotColor = Color.Black.copy(alpha = 0.45f)
                    )
                    .clip(outerTrayShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(colors.trayWoodTop, colors.trayWoodBottom)
                        )
                    )
                    .padding(start = woodTrayPad, end = woodTrayPad, top = woodTrayPad - 1.dp, bottom = woodTrayPad + 2.dp)
                    .clip(innerPorcelainShape)
                    .background(colors.boardFrame)
                    .border(1.1.dp, colors.boardHairline, innerPorcelainShape)
                    .padding(innerLipPad)
            ) {
            val lockedPositions = remember(gameState.completedSequence) {
                gameState.completedSequence.flatMapTo(mutableSetOf()) { it.positions }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coordinates ->
                        val pos = coordinates.positionInRoot()
                        val size = coordinates.size
                        onBoardPositioned?.invoke(Rect(pos.x, pos.y, pos.x + size.width, pos.y + size.height))
                    }
            ) {
                for (r in 0 until 10) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        for (c in 0 until 10) {
                            // Shared instances keep the click lambdas stable across recompositions.
                            val pos = BoardPosition.all[r * 10 + c]
                            val isCorner = gameState.board.isCorner(pos)
                            val isValidPlacement = pos in validPlacementPositions
                            val isValidSnipe = pos in validSnipePositions
                            val isValidGlaze = pos in validGlazePositions

                            BoardCell(
                                card = if (isCorner) null else gameState.board.cardAt(pos),
                                chipTeam = gameState.chips.at(pos),
                                isCorner = isCorner,
                                isValidPlacement = isValidPlacement,
                                isValidSnipeTarget = isValidSnipe,
                                isValidGlazeTarget = isValidGlaze,
                                isDimmed = hasTargets && !isValidPlacement && !isValidSnipe && !isValidGlaze,
                                isLastMove = pos == lastMovePos,
                                isLockedSequence = pos in lockedPositions,
                                isGlazed = pos in gameState.glazedPositions,
                                cellSize = cellSize,
                                pulse = pulse,
                                isHoveredDrop = pos == hoveredPosition,
                                interactive = interactive,
                                animateChipIn = playMoveEffects,
                                onClick = {
                                    if (isValidPlacement || isValidSnipe || isValidGlaze) {
                                        if (vibrationEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        }
                                    }
                                    onCellClick(pos)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            SequenceLinks(
                sequences = gameState.completedSequence,
                activeBrushSeq = brushSweepSeq.value,
                brushSweepProgress = { brushSweepProgress.value },
                modifier = Modifier.matchParentSize()
            )

            if (guidedPosition != null) {
                val r = guidedPosition.row
                val c = guidedPosition.column
                val cellCenterX = cellSize * c + cellSize / 2
                val boardBounce by if (reduceMotion) remember { mutableStateOf(0f) }
                else rememberInfiniteTransition().animateFloat(
                    initialValue = -5f,
                    targetValue = 5f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
                val badgeColor = if (guidedPosition in validSnipePositions) BrandRed else Color(0xFF1976D2)
                val isTopRow = r <= 1
                val badgeX = (cellCenterX - 45.dp).coerceIn(4.dp, boardDim - 94.dp)
                val badgeY = if (isTopRow) {
                    cellSize * (r + 1) + 2.dp + boardBounce.dp
                } else {
                    cellSize * r - 36.dp + boardBounce.dp
                }

                Box(
                    modifier = Modifier
                        .offset(x = badgeX, y = badgeY)
                        .zIndex(100f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(90.dp)
                    ) {
                        if (isTopRow) {
                            Text(
                                text = "▲",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = badgeColor,
                                modifier = Modifier.offset(y = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeColor,
                            shadowElevation = 8.dp
                        ) {
                            Text(
                                text = guidedLabel ?: "ĐẶT VÀO ĐÂY",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                letterSpacing = 0.4.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (!isTopRow) {
                            Text(
                                text = "▼",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = badgeColor,
                                modifier = Modifier.offset(y = (-3).dp)
                            )
                        }
                    }
                }
            }

            // Thiên Phạt: each chip swells and fades, rippling out from the centre.
            // (Sniped chips shatter instead; they are drawn on the canvas below.)
            if (burstIsWipe.value) vanishing.value.forEach { (index, team) ->
                val row = index / 10
                val col = index % 10
                key(index) {
                    ChipView(
                        team = team,
                        animateIn = false,
                        modifier = Modifier
                            .offset(x = cellSize * col + 0.8.dp, y = cellSize * row + 0.8.dp)
                            .size(cellSize - 1.6.dp)
                            .graphicsLayer {
                                val t = burstProgress(vanish.value, row, col)
                                val scale = 1f + 0.9f * FastOutSlowInEasing.transform(t)
                                scaleX = scale
                                scaleY = scale
                                alpha = 1f - ((t - 0.25f) / 0.75f).coerceIn(0f, 1f)
                            }
                    )
                }
            }

            // Shattering and sparks, the lightning bolt, then the Thiên Phạt shockwave.
            Canvas(modifier = Modifier.matchParentSize()) {
                val cell = size.width / 10f
                val gone = vanishing.value
                if (gone.isNotEmpty()) {
                    val isWipe = burstIsWipe.value
                    val sparkColor = if (isWipe) GoldGlow else PureWhite
                    val progress = vanish.value
                    val chipRadius = (cell - 1.6.dp.toPx()) / 2f * 0.8f
                    gone.forEach { (index, team) ->
                        val row = index / 10
                        val col = index % 10
                        // A snipe hits one chip at once; Thiên Phạt ripples outwards.
                        val t = if (isWipe) burstProgress(progress, row, col) else progress
                        val center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell)
                        if (!isWipe) drawShatteringChip(team, center, chipRadius, t, seed = index)
                        // Sparks fly when the chip breaks: at once for Thiên Phạt, after the cracks for a snipe.
                        val spark = if (isWipe) t else (t - ShatterCrackPhase) / (1f - ShatterCrackPhase)
                        if (spark <= 0f || spark >= 1f) return@forEach
                        val reach = cell * (0.3f + 0.95f * LinearOutSlowInEasing.transform(spark))
                        repeat(8) { k ->
                            val angle = k * (PI.toFloat() / 4f) + index * 0.7f
                            drawCircle(
                                color = sparkColor.copy(alpha = 1f - spark),
                                radius = cell * 0.075f * (1f - spark) + 1f,
                                center = center + Offset(cos(angle) * reach, sin(angle) * reach)
                            )
                        }
                    }
                }

                strikeTarget.value?.let { drawMalletImpact(it, strikeProgress.value, cell) }

                val t = wave.value
                if (t >= 1f) return@Canvas
                val maxRadius = size.maxDimension * 0.75f
                val flash = 1f - (t / 0.35f).coerceIn(0f, 1f)
                drawRect(GoldAccent.copy(alpha = 0.5f * flash * flash * flash))
                val ring = LinearOutSlowInEasing.transform((t / 0.75f).coerceIn(0f, 1f))
                val ringFade = 1f - ring
                // A soft glow under a bright core.
                listOf(3.2f to 0.18f, 1.8f to 0.35f, 1f to 1f).forEach { (widthScale, alpha) ->
                    drawCircle(
                        color = GoldGlow.copy(alpha = alpha * ringFade),
                        radius = maxRadius * ring,
                        style = Stroke(width = size.minDimension * 0.05f * widthScale * ringFade)
                    )
                }
                val echo = LinearOutSlowInEasing.transform(((t - 0.12f) / 0.75f).coerceIn(0f, 1f))
                if (echo > 0f) {
                    drawCircle(
                        color = PureWhite.copy(alpha = 0.8f * (1f - echo)),
                        radius = maxRadius * echo,
                        style = Stroke(width = size.minDimension * 0.02f * (1f - echo))
                    )
                }
            }

            WipeEmblem(
                progress = { wave.value },
                modifier = Modifier.align(Alignment.Center)
            )

            // Ghost porcelain card gliding into the landing cell on Place / CraftPlace
            val flight = flyingCard.value
            if (flight != null && flyProgress.value < 1f) {
                val (card, dest) = flight
                val t = flyProgress.value
                val destX = cellSize * dest.column + cellSize / 2
                val destY = cellSize * dest.row + cellSize / 2
                val startY = (destY - cellSize * 2.2f).coerceAtLeast(0.dp)
                val curY = startY + (destY - startY) * t
                val cardW = cellSize * 1.45f
                Box(
                    modifier = Modifier
                        .offset(x = destX - cardW / 2, y = curY - cardW * 0.74f)
                        .zIndex(90f)
                        .graphicsLayer {
                            val s = 1.08f - 0.52f * t
                            scaleX = s
                            scaleY = s
                            rotationZ = (1f - t) * -9f
                            alpha = (1f - t * t).coerceIn(0f, 0.92f)
                        }
                ) {
                    PlayingCardFace(card = card, width = cardW)
                }
            }
            } // end clipped rosewood & porcelain board tray

            // Hand-Painted Chu Đậu Wooden Potter's Mallet swinging unclipped above the board tray
            val malletTarget = strikeTarget.value
            if (malletTarget != null && strikeProgress.value < 1f) {
                BuaGomStrikeOverlay(
                    target = malletTarget,
                    cellSize = cellSize,
                    boardOriginX = framePadding,
                    boardOriginY = framePadding - 1.dp,
                    progress = strikeProgress.value,
                    modifier = Modifier.zIndex(110f)
                )
            }

            // Hand-Painted Chu Đậu Bamboo Calligraphy Brush sweeping unclipped across a newly completed 5-link
            val activeBrushSeq = brushSweepSeq.value
            if (activeBrushSeq != null && brushSweepProgress.value < 1f) {
                CalligraphyBrushSweepOverlay(
                    sequence = activeBrushSeq,
                    cellSize = cellSize,
                    boardOriginX = framePadding,
                    boardOriginY = framePadding - 1.dp,
                    progress = brushSweepProgress.value,
                    modifier = Modifier.zIndex(112f)
                )
            }

            // Ceremonial Hand-Carved Ceramic Kiln Seal Stamp (4 distinct seals for 4 techniques)
            val activeSeal = sealKind.value
            if (activeSeal != null && sealProgress.value > 0f && sealProgress.value < 1f) {
                CeramicKilnSealStamp(
                    kind = activeSeal,
                    progress = sealProgress.value,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .zIndex(120f)
                )
            }
        }
    }
}

/** Full duration of the wooden Chu Đậu potter's mallet 3D smash & ceramic impact. */
private const val MalletStrikeMillis = 1150

/** Normalized time (0..1) when the flat wooden face slams face-down onto the stone. */
private const val MalletImpactFraction = 0.34f

/** Milliseconds from trigger until mallet face-down contact, syncing haptic + stone crack. */
private const val MalletImpactMillis = (MalletStrikeMillis * MalletImpactFraction).toInt()

/**
 * Hand-painted rosewood & Chu Đậu porcelain-collared potter's mallet performing a physical
 * 3D face-down smash:
 * - 0.00..0.24: Wind-up high toward camera (+24° -> +48°, scale 0.94 -> 1.24, pitch toward viewer)
 * - 0.24..0.34: Violent cubic downswing (+48° -> -44° so the flat circular wood face slams
 *               100% face-down dead-center onto the ceramic stone!)
 * - 0.34..0.44: Crisp 115ms hit-stop squash pressed flat on the cracking stone
 * - 0.44..0.78: Heavy rebound & graceful fade out
 */
@Composable
private fun BuaGomStrikeOverlay(
    target: BoardPosition,
    cellSize: Dp,
    boardOriginX: Dp,
    boardOriginY: Dp,
    progress: Float,
    modifier: Modifier = Modifier
) {
    // Mirror horizontally if target is near the right edge so the mallet swings cleanly from the left.
    val mirrorLeft = target.column >= 6
    val malletSize = cellSize * 3.65f
    val targetX = boardOriginX + cellSize * target.column + cellSize / 2
    val targetY = boardOriginY + cellSize * target.row + cellSize / 2

    // Mathematically aligned for art_bua_gom.png:
    // Pivot = handle grip (0.86, 0.86), flat wooden striking face = (0.17, 0.42).
    // At rotationZ = -44°, handle turns horizontal and striking face turns 100% face-down
    // at normalized (0.06, 0.99) of the composable box (or (0.94, 0.99) when mirrored).
    val offsetX = if (mirrorLeft) targetX - malletSize * 0.94f else targetX - malletSize * 0.06f
    val offsetY = targetY - malletSize * 0.96f

    val swingAngle: Float
    val depthScale: Float
    val squashX: Float
    val squashY: Float
    val liftYDp: Dp
    val pitchX: Float

    when {
        progress < 0.22f -> {
            // Phase 1: Lift high toward viewer & cock mallet back
            val u = FastOutSlowInEasing.transform(progress / 0.22f)
            swingAngle = 24f + 24f * u
            depthScale = 0.94f + 0.30f * u
            squashX = 1f
            squashY = 1f
            liftYDp = -cellSize * (0.25f + 0.65f * u)
            pitchX = -14f * u
        }
        progress < MalletImpactFraction -> {
            // Phase 2: Cubic gravity downswing — rotates all the way to -44° (flat face-down!)
            val raw = (progress - 0.22f) / (MalletImpactFraction - 0.22f)
            val u = raw * raw * raw
            swingAngle = 48f - 92f * u
            depthScale = 1.24f - 0.26f * u
            squashX = 1f
            squashY = 1f
            liftYDp = -cellSize * (0.90f * (1f - u))
            pitchX = -14f + 26f * u
        }
        progress < 0.44f -> {
            // Phase 3: Crisp ~115ms hit-stop pressed flat onto the cracking stone
            val u = (progress - MalletImpactFraction) / 0.10f
            val bounce = sin(u * PI.toFloat())
            swingAngle = -44f - 3f * bounce
            depthScale = 0.98f
            squashX = 1f + 0.06f * bounce
            squashY = 1f - 0.07f * bounce
            liftYDp = cellSize * 0.04f * bounce
            pitchX = 12f
        }
        else -> {
            // Phase 4: Rebound upward & dissolve cleanly
            val u = LinearOutSlowInEasing.transform(((progress - 0.44f) / 0.34f).coerceIn(0f, 1f))
            swingAngle = -44f + 34f * u
            depthScale = 0.98f + 0.12f * u
            squashX = 1f
            squashY = 1f
            liftYDp = -cellSize * (0.38f * u)
            pitchX = 12f - 12f * u
        }
    }

    val enterAlpha = (progress / 0.08f).coerceIn(0f, 1f)
    val exitAlpha = (1f - ((progress - 0.56f) / 0.24f)).coerceIn(0f, 1f)
    val malletAlpha = (enterAlpha * exitAlpha).coerceIn(0f, 1f)
    if (malletAlpha <= 0.01f) return

    Box(
        modifier = modifier
            .offset(x = offsetX, y = offsetY + liftYDp)
            .size(malletSize)
            .graphicsLayer {
                alpha = malletAlpha
                cameraDistance = 14f * density
                scaleX = depthScale * squashX
                scaleY = depthScale * squashY
                transformOrigin = TransformOrigin(if (mirrorLeft) 0.14f else 0.86f, 0.86f)
                rotationZ = if (mirrorLeft) -swingAngle else swingAngle
                rotationX = pitchX
            }
    ) {
        Image(
            painter = painterResource(Res.drawable.art_bua_gom),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (mirrorLeft) scaleX = -1f
                }
        )
    }
}

/**
 * Dynamic shadow on the stone during wind-up, curved air-swoosh arc during the downswing,
 * and tactile stoneware impact ring + radial fracture sparks the instant the flat face slams down!
 */
private fun DrawScope.drawMalletImpact(target: BoardPosition, t: Float, cell: Float) {
    if (t >= 1f) return
    val center = Offset((target.column + 0.5f) * cell, (target.row + 0.5f) * cell)
    val mirrorLeft = target.column >= 6

    // 1. Growing dark contact shadow on the stone as the mallet drops down
    if (t < 0.48f) {
        val shadowAlpha = when {
            t < 0.22f -> (t / 0.22f) * 0.22f
            t < MalletImpactFraction -> 0.22f + ((t - 0.22f) / (MalletImpactFraction - 0.22f)) * 0.30f
            else -> 0.52f * (1f - (t - MalletImpactFraction) / 0.16f).coerceIn(0f, 1f)
        }
        val shadowRadius = cell * (0.58f - 0.16f * (t / MalletImpactFraction).coerceIn(0f, 1f))
        if (shadowAlpha > 0.01f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = shadowAlpha), Color.Transparent),
                    center = center,
                    radius = shadowRadius
                ),
                radius = shadowRadius,
                center = center
            )
        }
    }

    // 2. Sweeping wind-swoosh motion arc trailing behind the slamming mallet head
    if (t in 0.23f..0.42f) {
        val swooshT = ((t - 0.23f) / 0.19f).coerceIn(0f, 1f)
        val swooshAlpha = sin(swooshT * PI.toFloat()) * 0.72f
        val arcR = cell * 2.15f
        val pivotX = if (mirrorLeft) center.x - arcR * 0.88f else center.x + arcR * 0.88f
        val pivotY = center.y - cell * 0.10f
        val startAngle = if (mirrorLeft) -85f else 265f
        val sweepAngle = if (mirrorLeft) 75f else -75f
        drawArc(
            color = MenTroTrauLight.copy(alpha = swooshAlpha),
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = Offset(pivotX - arcR, pivotY - arcR),
            size = androidx.compose.ui.geometry.Size(arcR * 2f, arcR * 2f),
            style = Stroke(width = cell * 0.32f * (1f - swooshT * 0.4f), cap = StrokeCap.Round)
        )
        drawArc(
            color = CobaltMid.copy(alpha = swooshAlpha * 0.55f),
            startAngle = startAngle,
            sweepAngle = sweepAngle * 0.82f,
            useCenter = false,
            topLeft = Offset(pivotX - arcR * 0.92f, pivotY - arcR * 0.92f),
            size = androidx.compose.ui.geometry.Size(arcR * 1.84f, arcR * 1.84f),
            style = Stroke(width = cell * 0.12f, cap = StrokeCap.Round)
        )
    }

    // 3. Face-down impact explosion at exact contact moment
    if (t < MalletImpactFraction) return
    val impact = ((t - MalletImpactFraction) / 0.50f).coerceIn(0f, 1f)
    if (impact <= 0f || impact >= 1f) return
    val eased = LinearOutSlowInEasing.transform(impact)

    // Sharp stoneware impact flash right beneath the flat wood face
    val flash = (1f - impact / 0.24f).coerceIn(0f, 1f)
    if (flash > 0f) {
        drawCircle(
            color = PureWhite.copy(alpha = 0.85f * flash * flash),
            radius = cell * (0.38f + 0.42f * eased),
            center = center
        )
    }

    // Concentric ceramic shockwave rings (Tam Thái Son + kiln-dust Vành Nâu)
    drawCircle(
        color = TamThaiSon.copy(alpha = (1f - impact) * 0.90f),
        radius = cell * (0.38f + 1.45f * eased),
        center = center,
        style = Stroke(width = cell * 0.13f * (1f - impact))
    )
    drawCircle(
        color = VanhNauSoCoLa.copy(alpha = (1f - impact) * 0.60f),
        radius = cell * (0.28f + 1.95f * eased),
        center = center,
        style = Stroke(width = cell * 0.065f * (1f - impact))
    )

    // 12 radial glaze splinters & dust rays shooting out from underneath the mallet face
    val sparkFade = 1f - impact
    repeat(12) { i ->
        val angle = i * (2f * PI.toFloat() / 12f) + target.flatIndex * 0.37f
        val r0 = cell * (0.30f + 0.62f * eased)
        val r1 = cell * (0.62f + 1.32f * eased)
        val dir = Offset(cos(angle), sin(angle))
        drawLine(
            color = if (i % 2 == 0) TamThaiSon.copy(alpha = 0.82f * sparkFade) else MenTroTrauLight.copy(alpha = 0.90f * sparkFade),
            start = center + dir * r0,
            end = center + dir * r1,
            strokeWidth = cell * 0.06f * sparkFade + 0.9f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * One axis of a decaying shake at [t] (0..1, still outside): [cycles] wobbles
 * that fade out quadratically, offset by [phase] (a fraction of a cycle).
 */
private fun shake(t: Float, cycles: Float, phase: Float): Float {
    if (t <= 0f || t >= 1f) return 0f
    val fade = (1f - t) * (1f - t)
    return sin((t * cycles + phase) * 2f * PI.toFloat()) * fade
}

/** A single push down and back at [t] (0..1, still outside). */
private fun bump(t: Float): Float = if (t <= 0f || t >= 1f) 0f else sin(t * PI.toFloat())

/** A chip's own burst progress: chips near the centre go first. */
private fun burstProgress(progress: Float, row: Int, col: Int): Float {
    val delay = hypot(row - 4.5f, col - 4.5f) / 6.4f * BurstStagger
    return ((progress - delay) / (1f - BurstStagger)).coerceIn(0f, 1f)
}

/** "THIÊN PHẠT / HOÀNG KIM" emblem that punches in over the board, then fades. */
@Composable
private fun WipeEmblem(progress: () -> Float, modifier: Modifier = Modifier) {
    val glow = LocalTextStyle.current.merge(
        TextStyle(shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), offset = Offset(0f, 4f), blurRadius = 18f))
    )
    Column(
        modifier = modifier.graphicsLayer {
            val t = progress()
            val appear = (t / 0.15f).coerceIn(0f, 1f)
            val leave = ((t - 0.6f) / 0.25f).coerceIn(0f, 1f)
            alpha = if (t >= 1f) 0f else appear * (1f - leave)
            val scale = 0.55f + 0.5f * FastOutSlowInEasing.transform(appear) + 0.12f * leave
            scaleX = scale
            scaleY = scale
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .shadow(16.dp, CircleShape)
                .clip(CircleShape)
                .background(TamThaiSon)
                .border(1.5.dp, MenTroTrauLight.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            LineIconView(icon = LineIcon.KilnFlame, color = MenTroTrauLight, modifier = Modifier.size(34.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Hỏa Biến",
            fontFamily = ChuDauCalligraphyFont,
            style = glow,
            fontSize = 38.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = MenTroTrauLight
        )
        Text(
            text = "LÒ NUNG NGŨ LIÊN",
            style = glow,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 5.sp,
            color = GoldGlow
        )
    }
}

/** Share of the burst animation spent rippling from the centre to the corners. */
private const val BurstStagger = 0.35f

/** Draws a calligraphic ink-brush flourish sweeping across all 5 stones of every completed sequence. */
@Composable
private fun SequenceLinks(
    sequences: List<ChipSequence>,
    activeBrushSeq: ChipSequence?,
    brushSweepProgress: () -> Float,
    modifier: Modifier = Modifier
) {
    sequences.forEach { sequence ->
        key(sequence) {
            SequenceLink(
                sequence = sequence,
                isActiveSweep = sequence == activeBrushSeq,
                brushSweepProgress = brushSweepProgress,
                modifier = modifier
            )
        }
    }
}

private enum class CeremonySealKind(
    val label: String,
    val accent: Color,
    val rotationDeg: Float,
) {
    KET_MACH("Kết Mạch Ngũ Liên", TamThaiSon, -4.5f),
    PHONG_BUT("Phóng Bút", CobaltMid, 4.0f),
    RAN_MEN("Rạn Men", TamThaiSon, -6.5f),
    PHOI_MEN("Phối Men", TamThaiLuc, 3.5f),
    TU_QUY("Tứ Quý Khai Lò", TamThaiLuc, -3.5f),
    HOA_LUC("Hỏa Lực Lò Nung", TamThaiSon, 4.5f);

    fun drawable(): DrawableResource = when (this) {
        KET_MACH -> Res.drawable.seal_trien_son
        PHONG_BUT -> Res.drawable.seal_phong_but
        RAN_MEN -> Res.drawable.seal_ran_men
        PHOI_MEN -> Res.drawable.seal_phoi_men
        TU_QUY -> Res.drawable.seal_tu_quy
        HOA_LUC -> Res.drawable.seal_hoa_luc
    }
}

/**
 * Ceremonial Chu Đậu Ceramic Kiln Seal Stamp (4 unique hand-carved seals):
 * - Kết Mạch Ngũ Liên: Square Vermilion Lotus-Knot Seal
 * - Phóng Bút: Oval Cobalt Brush-Cloud Seal
 * - Rạn Men: Octagonal Iron-Red Fracture Seal
 * - Phối Men: Circular Copper-Jade Glaze Fusion Seal
 */
@Composable
private fun CeramicKilnSealStamp(
    kind: CeremonySealKind,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val enter = (progress / 0.16f).coerceIn(0f, 1f)
    val exit = ((1f - progress) / 0.24f).coerceIn(0f, 1f)
    val alpha = (enter * exit).coerceIn(0f, 1f)
    val scale = 1.48f - 0.48f * FastOutSlowInEasing.transform(enter)

    Column(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            scaleX = scale
            scaleY = scale
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(kind.drawable()),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(82.dp)
                .graphicsLayer { rotationZ = kind.rotationDeg }
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MenTroTrauLight.copy(alpha = 0.95f),
            shadowElevation = 10.dp,
            border = androidx.compose.foundation.BorderStroke(1.3.dp, kind.accent.copy(alpha = 0.78f))
        ) {
            Text(
                text = kind.label,
                fontFamily = ChuDauCalligraphyFont,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Normal,
                color = kind.accent,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }
    }
}

/** Silky calligraphic S-curve easing shared by both the brush tip & the ink ribbon for 100% frame-locked sync. */
private val CalligraphySweepEasing = CubicBezierEasing(0.24f, 0.0f, 0.16f, 1.0f)

private const val BrushTouchdownEnd = 0.16f
private const val BrushSweepEnd = 0.78f

private fun brushSweepFraction(progress: Float): Float {
    val raw = ((progress - BrushTouchdownEnd) / (BrushSweepEnd - BrushTouchdownEnd)).coerceIn(0f, 1f)
    return CalligraphySweepEasing.transform(raw)
}

/**
 * Unclipped bamboo-and-porcelain Chu Đậu calligraphy brush (`art_but_long.png`) with organic
 * master-calligrapher physics:
 * - 0.00..0.16 (Hạ Bút / Nhấn Bút): Smooth 3D descent onto Stone 1 with growing cast shadow & soft bristle-press squash.
 * - 0.16..0.78 (Hành Bút): Silky S-curve wrist glide with micro organic breath, directional wrist tilt, and
 *   soft bristle flexing as the wet goat-hair tip caresses each domed ceramic stone (100% frame-locked with ink!).
 * - 0.78..1.00 (Thu Bút / Phẩy Bút): Fluid calligraphic flick & upward lift-off as the grounded shadow separates.
 */
@Composable
private fun CalligraphyBrushSweepOverlay(
    sequence: ChipSequence,
    cellSize: Dp,
    boardOriginX: Dp,
    boardOriginY: Dp,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val ends = remember(sequence) {
        val ordered = sequence.positions.sortedWith(compareBy({ it.row }, { it.column }))
        ordered.first() to ordered.last()
    }
    val enterT = (progress / BrushTouchdownEnd).coerceIn(0f, 1f)
    val enterEase = FastOutSlowInEasing.transform(enterT)
    val sweepT = brushSweepFraction(progress)
    val liftT = ((progress - BrushSweepEnd) / (1f - BrushSweepEnd)).coerceIn(0f, 1f)
    val liftEase = liftT * liftT * (3f - 2f * liftT) // smoothstep

    val enterAlpha = (progress / 0.09f).coerceIn(0f, 1f)
    val exitAlpha = (1f - ((liftT - 0.15f) / 0.85f).coerceIn(0f, 1f))
    val alpha = (enterAlpha * exitAlpha).coerceIn(0f, 1f)
    if (alpha <= 0.01f) return

    val startX = boardOriginX + cellSize * (ends.first.column + 0.5f)
    val startY = boardOriginY + cellSize * (ends.first.row + 0.5f)
    val endX = boardOriginX + cellSize * (ends.second.column + 0.5f)
    val endY = boardOriginY + cellSize * (ends.second.row + 0.5f)

    val rawDx = (ends.second.column - ends.first.column).toFloat()
    val rawDy = (ends.second.row - ends.first.row).toFloat()
    val unitLen = hypot(rawDx, rawDy).coerceAtLeast(1f)
    val ux = rawDx / unitLen
    val uy = rawDy / unitLen
    val nx = -uy
    val ny = ux

    // Match the exact flick tail & micro organic wrist curve of SequenceLink!
    val flickEndX = endX + cellSize * (ux * 0.28f)
    val flickEndY = endY + cellSize * (uy * 0.28f)
    val organicWave = sin(sweepT * PI.toFloat()) * 0.055f
    // Slight continuous forward follow-through during wrist lift-off
    val followThrough = liftEase * 0.26f
    val tipX = startX + (flickEndX - startX) * sweepT + cellSize * (nx * organicWave + ux * followThrough)
    val tipY = startY + (flickEndY - startY) * sweepT + cellSize * (ny * organicWave + uy * followThrough)

    // Physical contact height: descends softly onto Stone 1, hugs the stone domes while sweeping, then flicks up!
    val touchdownHover = (1f - enterEase) * (1f - enterEase) * 1.10f
    val stoneDomeRide = if (progress in BrushTouchdownEnd..BrushSweepEnd) {
        -abs(sin(sweepT * 4f * PI.toFloat())) * 0.045f
    } else 0f
    val liftHover = liftEase * 1.25f
    val heightCells = touchdownHover + liftHover + stoneDomeRide

    // Soft bristle compression when touching Stone 1 & caressing each curved stone dome!
    val touchdownPress = sin(((progress - 0.10f) / 0.12f).coerceIn(0f, 1f) * PI.toFloat())
    val domeCaress = if (progress in BrushTouchdownEnd..BrushSweepEnd) {
        1f - abs(sin(sweepT * 4f * PI.toFloat()))
    } else 0f
    val bristleSquashX = 1f + 0.085f * touchdownPress + 0.045f * domeCaress - 0.04f * liftEase
    val bristleSquashY = 1f - 0.095f * touchdownPress - 0.045f * domeCaress + 0.05f * liftEase

    // 3D depth scale & forward lean (pitchX > 0 leans tip down into the porcelain surface!)
    val depthScale = 1f + 0.22f * (1f - enterEase) + 0.18f * liftEase
    val pitchX = -15f * (1f - enterEase) + 11f * enterEase * (1f - liftEase) - 16f * liftEase

    // Natural directional wrist angle following the 5-link stroke direction + graceful wrist roll
    val dirBias = (atan2(rawDy, rawDx) * (180f / PI.toFloat()) * 0.12f).coerceIn(-12f, 12f)
    val wristTilt = dirBias - 14f + 26f * sweepT + 20f * liftEase

    // art_but_long.png has its wet pointed bristle tip at normalized (0.045, 0.96)
    val brushSize = cellSize * 3.85f
    val pigment = sequence.team.primaryColor()
    val contactFactor = (1f - (heightCells / 1.15f).coerceIn(0f, 1f))

    Box(modifier = modifier) {
        // 1. Grounded cast shadow on the ceramic board + wet-ink contact ripple right where bristles touch the stones!
        Canvas(
            modifier = Modifier
                .offset(x = tipX - cellSize * 1.1f, y = tipY - cellSize * 1.1f)
                .size(cellSize * 2.2f)
        ) {
            val cellPx = cellSize.toPx()
            // Soft cast shadow shifts slightly down-right and blurs out as the brush lifts off the board
            val shadowShift = Offset(cellPx * (0.14f + heightCells * 0.30f), cellPx * (0.18f + heightCells * 0.34f))
            val shadowR = cellPx * (0.44f + heightCells * 0.22f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = (0.30f * contactFactor + 0.08f) * alpha),
                        Color.Transparent
                    ),
                    center = center + shadowShift,
                    radius = shadowR
                ),
                radius = shadowR,
                center = center + shadowShift
            )
            // Soft wet-ink contact cushion blooming directly beneath the pressing goat-hair tip
            if (contactFactor > 0.25f) {
                val wetAlpha = ((contactFactor - 0.25f) / 0.75f) * alpha
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            PureWhite.copy(alpha = 0.72f * wetAlpha),
                            pigment.copy(alpha = 0.45f * wetAlpha),
                            Color.Transparent
                        ),
                        center = center,
                        radius = cellPx * 0.56f
                    ),
                    radius = cellPx * 0.56f,
                    center = center
                )
            }
            // Touchdown ink-bloom ring expanding gently when the tip presses onto Stone 1
            if (progress in 0.11f..0.34f) {
                val ringT = ((progress - 0.11f) / 0.23f).coerceIn(0f, 1f)
                drawCircle(
                    color = pigment.copy(alpha = (1f - ringT) * 0.58f),
                    radius = cellPx * (0.18f + 0.56f * ringT),
                    center = center,
                    style = Stroke(width = cellPx * 0.08f * (1f - ringT * 0.6f))
                )
            }
        }

        // 2. Bamboo-and-porcelain Chu Đậu calligraphy brush with 3D touchdown lean & bristle-press squash
        Image(
            painter = painterResource(Res.drawable.art_but_long),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset(
                    x = tipX - brushSize * 0.045f + cellSize * (heightCells * 0.20f),
                    y = tipY - brushSize * 0.96f - cellSize * heightCells
                )
                .size(brushSize)
                .graphicsLayer {
                    this.alpha = alpha
                    cameraDistance = 14f * density
                    transformOrigin = TransformOrigin(0.045f, 0.96f)
                    rotationZ = wristTilt
                    rotationX = pitchX
                    scaleX = depthScale * bristleSquashX
                    scaleY = depthScale * bristleSquashY
                }
        )
    }
}

@Composable
private fun SequenceLink(
    sequence: ChipSequence,
    isActiveSweep: Boolean,
    brushSweepProgress: () -> Float,
    modifier: Modifier = Modifier
) {
    val ends = remember(sequence) {
        val ordered = sequence.positions.sortedWith(compareBy({ it.row }, { it.column }))
        ordered.first() to ordered.last()
    }

    Canvas(modifier = modifier) {
        val rawProgress = if (isActiveSweep) brushSweepProgress() else 1f
        val reveal = if (isActiveSweep) brushSweepFraction(rawProgress) else 1f
        val touchdownDot = if (isActiveSweep) ((rawProgress - 0.10f) / 0.08f).coerceIn(0f, 1f) else 1f
        if (touchdownDot <= 0.01f) return@Canvas

        val cell = size.width / 10f
        fun centerOf(pos: BoardPosition) = Offset((pos.column + 0.5f) * cell, (pos.row + 0.5f) * cell)

        val start = centerOf(ends.first)
        val fullEnd = centerOf(ends.second)
        val dir = fullEnd - start
        val totalLen = hypot(dir.x, dir.y).coerceAtLeast(1f)
        val ux = dir.x / totalLen
        val uy = dir.y / totalLen
        val nx = -uy
        val ny = ux

        // Match the exact flick tail & micro organic wrist curve of CalligraphyBrushSweepOverlay!
        val flickEnd = fullEnd + Offset(ux * cell * 0.28f, uy * cell * 0.28f)
        val pigment = sequence.team.primaryColor()
        val drop = Offset(0f, cell * 0.055f)

        fun pointAt(s: Float, offset: Offset = Offset.Zero): Offset {
            val wave = sin(s * PI.toFloat()) * cell * 0.055f
            return start + (flickEnd - start) * s + Offset(nx * wave, ny * wave) + offset
        }

        // Initial wet-ink press bloom as bristles touch Stone 1 before gliding
        if (reveal < 0.02f) {
            val r = cell * 0.13f * touchdownDot
            drawCircle(MenTroTrauLight.copy(alpha = 0.85f * touchdownDot), radius = r * 1.4f, center = start)
            drawCircle(pigment.copy(alpha = 0.90f * touchdownDot), radius = r, center = start)
            return@Canvas
        }

        // Smooth 32-segment organic calligraphic ink-brush ribbon using quadratic curve smoothing
        fun taperedRibbon(maxHalfWidth: Float, offset: Offset = Offset.Zero): Path {
            val segments = 32
            val leftPts = ArrayList<Offset>(segments + 1)
            val rightPts = ArrayList<Offset>(segments + 1)
            for (i in 0..segments) {
                val localFrac = i.toFloat() / segments
                val s = localFrac * reveal
                val p = pointAt(s, offset)
                // Organic pressure profile: lush pressed start -> fluid gentle swell over stones -> razor flick tail
                val pressure = when {
                    s < 0.08f -> 0.82f + 0.34f * (s / 0.08f)
                    s < 0.78f -> 1.14f - 0.16f * ((s - 0.08f) / 0.70f) + 0.06f * sin(s * 12.5f)
                    else -> {
                        val tail = ((s - 0.78f) / 0.22f).coerceIn(0f, 1f)
                        (0.98f * (1f - tail * tail)).coerceAtLeast(0.06f)
                    }
                }
                // Softly taper the leading tip right under the moving wet bristles while sweeping
                val tipTaper = if (isActiveSweep && localFrac > 0.92f) {
                    1f - ((localFrac - 0.92f) / 0.08f) * 0.55f
                } else 1f
                val hw = maxHalfWidth * pressure * tipTaper
                leftPts += p + Offset(nx * hw, ny * hw)
                rightPts += p - Offset(nx * hw, ny * hw)
            }
            return Path().apply {
                moveTo(leftPts.first().x, leftPts.first().y)
                for (i in 1 until leftPts.size - 1) {
                    val mid = (leftPts[i] + leftPts[i + 1]) * 0.5f
                    quadraticTo(leftPts[i].x, leftPts[i].y, mid.x, mid.y)
                }
                lineTo(leftPts.last().x, leftPts.last().y)
                lineTo(rightPts.last().x, rightPts.last().y)
                for (i in rightPts.lastIndex - 1 downTo 1) {
                    val mid = (rightPts[i] + rightPts[i - 1]) * 0.5f
                    quadraticTo(rightPts[i].x, rightPts[i].y, mid.x, mid.y)
                }
                lineTo(rightPts.first().x, rightPts.first().y)
                close()
            }
        }

        // 1. Soft watercolor underglaze shadow halo
        drawPath(taperedRibbon(cell * 0.205f, drop), color = pigment.copy(alpha = 0.22f))
        // 2. Luminous Men Tro Trấu halo for crisp contrast over translucent jade stones
        drawPath(taperedRibbon(cell * 0.138f), color = MenTroTrauLight.copy(alpha = 0.90f))
        // 3. Rich tapered calligraphic ink core
        drawPath(taperedRibbon(cell * 0.088f), color = pigment.copy(alpha = 0.95f))

        // 4. Dry-brush "phi bạch" (flying-white) curved bristle hair streaks following the same organic wave
        if (reveal > 0.24f) {
            fun drawPhiBachStreak(sStart: Float, sEnd: Float, normalShift: Float, strokeW: Float, alpha: Float) {
                val clampedEnd = sEnd.coerceAtMost(reveal)
                if (clampedEnd <= sStart + 0.03f) return
                val path = Path()
                val steps = 12
                for (k in 0..steps) {
                    val s = sStart + (clampedEnd - sStart) * (k.toFloat() / steps)
                    val pt = pointAt(s, Offset(nx * cell * normalShift, ny * cell * normalShift))
                    if (k == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                }
                drawPath(path, color = MenTroTrauLight.copy(alpha = alpha), style = Stroke(width = cell * strokeW, cap = StrokeCap.Round))
            }
            drawPhiBachStreak(0.22f, 0.84f, 0.032f, 0.020f, 0.46f)
            drawPhiBachStreak(0.42f, 0.92f, -0.028f, 0.015f, 0.34f)
        }

        // 5. Pressed wet-ink entry bloom & delicate scattered flick droplets near the tail
        drawCircle(pigment.copy(alpha = 0.78f), radius = cell * 0.105f, center = start)
        if (reveal > 0.65f) {
            val dropAlpha = ((reveal - 0.65f) / 0.35f).coerceIn(0f, 1f)
            val tailPt = pointAt(reveal)
            drawCircle(
                color = pigment.copy(alpha = 0.56f * dropAlpha),
                radius = cell * 0.042f,
                center = tailPt + Offset(nx * cell * 0.15f + ux * cell * 0.07f, ny * cell * 0.15f + uy * cell * 0.07f)
            )
            drawCircle(
                color = pigment.copy(alpha = 0.40f * dropAlpha),
                radius = cell * 0.028f,
                center = tailPt - Offset(nx * cell * 0.13f - ux * cell * 0.15f, ny * cell * 0.13f - uy * cell * 0.15f)
            )
            drawCircle(
                color = pigment.copy(alpha = 0.30f * dropAlpha),
                radius = cell * 0.026f,
                center = start - Offset(nx * cell * 0.18f, ny * cell * 0.18f)
            )
        }
    }
}
