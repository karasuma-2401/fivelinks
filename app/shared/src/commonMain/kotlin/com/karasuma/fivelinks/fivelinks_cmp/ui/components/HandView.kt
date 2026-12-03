package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GoldAccent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.karasuma.fivelinks.fivelinks_cmp.audio.LocalSoundController
import com.karasuma.fivelinks.fivelinks_cmp.audio.LocalVibrationEnabled
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.Hand
import com.karasuma.fivelinks.fivelinks_cmp.domain.Player
import com.karasuma.fivelinks.fivelinks_cmp.domain.isJack
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiLuc
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.primaryColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HandView(
    hand: Hand,
    owner: Player,
    selectedIndices: Set<Int>,
    gameState: GameState,
    isInteractive: Boolean,
    onCardClick: (Int) -> Unit,
    onSwapDeadCard: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabledIndices: Set<Int>? = null,
    guidedIndices: Set<Int>? = null,
    guideLabel: String? = null,
    onReorderHand: ((fromIndex: Int, toIndex: Int) -> Unit)? = null,
    onCardDragHover: ((cardIndex: Int, globalOffset: Offset) -> Unit)? = null,
    onCardDrop: ((cardIndex: Int, globalOffset: Offset) -> Unit)? = null,
) {
    fun isCardDead(card: Card): Boolean {
        if (card.isJack()) return false
        val positions = gameState.board.positionsOf(card)
        if (positions.isEmpty()) return false
        return positions.all { gameState.chips.contains(it) } && !gameState.deck.isEmpty()
    }

    // Smart Phối Men discovery: detect craftable pair or suited-connector indices in hand
    val craftableIndices = remember(hand.cards, gameState.config.enableTacticalCrafting, isInteractive) {
        if (!isInteractive || !gameState.config.enableTacticalCrafting) return@remember emptySet<Int>()
        val result = mutableSetOf<Int>()
        val cards = hand.cards
        for (i in cards.indices) {
            if (cards[i].isJack()) continue
            for (j in i + 1 until cards.size) {
                if (cards[j].isJack()) continue
                val sameRank = cards[i].rank == cards[j].rank
                val suitedConn = cards[i].suit == cards[j].suit &&
                    abs(cards[i].rank.value - cards[j].rank.value) == 1
                if (sameRank || suitedConn) {
                    result += i
                    result += j
                }
            }
        }
        result
    }

    val singleSelectedIndex = if (selectedIndices.size == 1) selectedIndices.first() else null
    val deadCardIndex = singleSelectedIndex?.takeIf { isInteractive && isCardDead(hand[it]) }
    // The hand stays visible during the opponent's turn, just quieter.
    val handAlpha by animateFloatAsState(if (isInteractive) 1f else 0.6f)
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val soundController = LocalSoundController.current

    val reduceMotion = LocalReduceMotion.current
    val infiniteTransition = rememberInfiniteTransition()
    val bounceOffset by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    val fusionPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    val currentSelectedIndices by rememberUpdatedState(selectedIndices)
    val currentOnCardClick by rememberUpdatedState(onCardClick)
    val currentOnReorderHand by rememberUpdatedState(onReorderHand)
    val currentOnCardDragHover by rememberUpdatedState(onCardDragHover)
    val currentOnCardDrop by rememberUpdatedState(onCardDrop)
    val currentVibrationEnabled by rememberUpdatedState(vibrationEnabled)

    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var touchInCard by remember { mutableStateOf(Offset.Zero) }
    var cardPositions by remember { mutableStateOf(mapOf<Int, Offset>()) }
    var didReorderDuringDrag by remember { mutableStateOf(false) }
    var autoSelectedIndex by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = deadCardIndex != null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f)
        ) {
            Button(
                onClick = { deadCardIndex?.let(onSwapDeadCard) },
                colors = ButtonDefaults.buttonColors(containerColor = TamThaiSon, contentColor = MenTroTrauLight),
                shape = CircleShape,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .height(36.dp)
            ) {
                Text(
                    text = "ĐỔI THẺ KHÓA",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        // Fanned hand: cards overlap like physical cards and follow a gentle arc.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(HandCardWidth * 1.5f + 48.dp)
                .alpha(handAlpha)
                .padding(top = 26.dp)
        ) {
            val totalCards = hand.cards.size
            val currentTotalCards by rememberUpdatedState(totalCards)
            if (totalCards > 0) {
                val cardWidth = HandCardWidth
                val available = maxWidth - cardWidth - 56.dp
                val idealStep = 44.dp
                val step = if (totalCards > 1) minOf(idealStep, available / (totalCards - 1)) else idealStep
                val startX = (maxWidth - (cardWidth + step * (totalCards - 1))) / 2
                val middle = (totalCards - 1) / 2f

                // Hiệu ứng "Hòa Men" (Glaze Fusion Swirl): glowing cobalt-jade/cinnabar ribbon bridging valid Phối Men combos
                val sortedSelected = selectedIndices.filter { it in hand.cards.indices }.sorted()
                val validComboKind = if (sortedSelected.size >= 2 && draggingIndex == null && gameState.config.enableTacticalCrafting) {
                    val chosen = sortedSelected.map { hand.cards[it] }
                    when {
                        chosen.size == 2 && chosen.none { it.isJack() } && chosen[0].rank == chosen[1].rank -> 1 // Hợp Đôi (Phóng Bút)
                        chosen.size == 2 && chosen.none { it.isJack() } && chosen[0].suit == chosen[1].suit &&
                            abs(chosen[0].rank.value - chosen[1].rank.value) == 1 -> 2 // Liền Mạch (Rạn Men)
                        chosen.size == 5 && chosen.none { it.isJack() } && chosen.all { it.suit == chosen[0].suit } &&
                            chosen.map { it.rank.value }.sorted().zipWithNext().all { (a, b) -> b - a == 1 } -> 3 // Hỏa Biến
                        else -> 0
                    }
                } else 0
                if (validComboKind != 0) {
                    val glowA = if (validComboKind == 1) CobaltMid else TamThaiSon
                    val glowB = if (validComboKind == 1) TamThaiLuc else GoldAccent
                    val pulseAlpha = if (reduceMotion) 0.78f else (0.58f + 0.36f * fusionPhase)
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(75f)
                    ) {
                        val firstIdx = sortedSelected.first()
                        val lastIdx = sortedSelected.last()
                        val x1 = (startX + step * firstIdx + cardWidth / 2f).toPx()
                        val x2 = (startX + step * lastIdx + cardWidth / 2f).toPx()
                        val crownY = size.height - (cardWidth * 1.48f).toPx() - 28.dp.toPx()
                        val midX = (x1 + x2) / 2f
                        val lift = 26.dp.toPx() + (if (reduceMotion) 0f else sin(fusionPhase * PI.toFloat()) * 4.dp.toPx())
                        val bridge = Path().apply {
                            moveTo(x1, crownY)
                            quadraticTo(midX, crownY - lift, x2, crownY)
                        }
                        // Wide translucent watercolor glaze halo
                        drawPath(
                            path = bridge,
                            brush = Brush.horizontalGradient(listOf(glowA.copy(alpha = 0.24f * pulseAlpha), glowB.copy(alpha = 0.36f * pulseAlpha), glowA.copy(alpha = 0.24f * pulseAlpha))),
                            style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                        )
                        // Crisp luminous core silk thread
                        drawPath(
                            path = bridge,
                            brush = Brush.horizontalGradient(listOf(glowA.copy(alpha = 0.88f * pulseAlpha), MenTroTrauLight.copy(alpha = 0.94f * pulseAlpha), glowB.copy(alpha = 0.88f * pulseAlpha))),
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        // Ceramic glaze pearls at both card crowns & glowing fusion apex
                        drawCircle(glowA.copy(alpha = 0.90f * pulseAlpha), radius = 3.8.dp.toPx(), center = Offset(x1, crownY))
                        drawCircle(glowB.copy(alpha = 0.90f * pulseAlpha), radius = 3.8.dp.toPx(), center = Offset(x2, crownY))
                        drawCircle(MenTroTrauLight.copy(alpha = 0.96f * pulseAlpha), radius = 4.5.dp.toPx(), center = Offset(midX, crownY - lift * 0.50f))
                        drawCircle(glowB.copy(alpha = 0.48f * pulseAlpha), radius = 9.dp.toPx(), center = Offset(midX, crownY - lift * 0.50f))
                    }
                }

                hand.cards.forEachIndexed { index, card ->
                    val isSelected = index in selectedIndices
                    val isCardEnabled = isInteractive && (enabledIndices == null || index in enabledIndices)
                    val isGuided = guidedIndices != null && index in guidedIndices && !isSelected
                    val cardAlpha = if (enabledIndices != null && index !in enabledIndices) 0.35f else 1f
                    val fromMiddle = index - middle
                    val isDraggingThis = draggingIndex == index
                    val dragY = if (isDraggingThis) dragOffset.y else 0f
                    val dragX = if (isDraggingThis) dragOffset.x else 0f

                    val targetX = startX + step * index
                    val animatedX by animateDpAsState(
                        targetValue = targetX,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                    )
                    val effectiveX = if (isDraggingThis) targetX else animatedX

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = effectiveX, y = (fromMiddle * fromMiddle * 1.4f).dp - 10.dp)
                            .zIndex(if (isDraggingThis) 150f else if (isSelected) 50f else if (isGuided) 45f else index.toFloat())
                            .onGloballyPositioned { coordinates ->
                                if (draggingIndex == null) {
                                    cardPositions = cardPositions + (index to coordinates.positionInRoot())
                                }
                            }
                            .pointerInput(index, isCardEnabled) {
                                if (!isCardEnabled) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        draggingIndex = index
                                        dragOffset = Offset.Zero
                                        touchInCard = offset
                                        didReorderDuringDrag = false
                                        autoSelectedIndex = null
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffset += dragAmount

                                        var curIdx = draggingIndex ?: index
                                        val rootPos = cardPositions[curIdx] ?: cardPositions[index] ?: Offset.Zero
                                        val globalPos = rootPos + dragOffset + touchInCard

                                        if (dragOffset.y < -35f && !didReorderDuringDrag) {
                                            if (curIdx !in currentSelectedIndices) {
                                                for (oldIdx in currentSelectedIndices.toList()) {
                                                    currentOnCardClick(oldIdx)
                                                }
                                                currentOnCardClick(curIdx)
                                                autoSelectedIndex = curIdx
                                            }
                                            currentOnCardDragHover?.invoke(curIdx, globalPos)
                                        } else {
                                            // Reset board hover if finger is back down into hand
                                            currentOnCardDragHover?.invoke(curIdx, Offset(-1000f, -1000f))

                                            // If we auto-selected while dragging upward, undo it when back in hand
                                            val autoIdx = autoSelectedIndex
                                            if (autoIdx != null && dragOffset.y > -20f) {
                                                if (autoIdx in currentSelectedIndices) {
                                                    currentOnCardClick(autoIdx)
                                                }
                                                autoSelectedIndex = null
                                            }

                                            // Real-time card reordering (Tiến Lên Miền Nam style)
                                            val stepPx = step.toPx()
                                            val reorder = currentOnReorderHand
                                            if (reorder != null && stepPx > 0f && abs(dragOffset.y) < 70f) {
                                                val total = currentTotalCards
                                                var curDragX = dragOffset.x
                                                val threshold = stepPx * 0.55f
                                                while (curDragX > threshold && curIdx < total - 1) {
                                                    val nextIdx = curIdx + 1
                                                    if (currentVibrationEnabled) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                                    }
                                                    didReorderDuringDrag = true
                                                    reorder(curIdx, nextIdx)
                                                    curIdx = nextIdx
                                                    draggingIndex = nextIdx
                                                    curDragX -= stepPx
                                                    dragOffset = dragOffset.copy(x = curDragX)
                                                }
                                                while (curDragX < -threshold && curIdx > 0) {
                                                    val prevIdx = curIdx - 1
                                                    if (currentVibrationEnabled) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                                    }
                                                    didReorderDuringDrag = true
                                                    reorder(curIdx, prevIdx)
                                                    curIdx = prevIdx
                                                    draggingIndex = prevIdx
                                                    curDragX += stepPx
                                                    dragOffset = dragOffset.copy(x = curDragX)
                                                }
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        val finalOffset = dragOffset
                                        val curIdx = draggingIndex ?: index
                                        val rootPos = cardPositions[curIdx] ?: cardPositions[index] ?: Offset.Zero
                                        val finalGlobal = rootPos + finalOffset + touchInCard
                                        currentOnCardDragHover?.invoke(curIdx, Offset(-1000f, -1000f))
                                        val wasReordered = didReorderDuringDrag
                                        draggingIndex = null
                                        dragOffset = Offset.Zero
                                        didReorderDuringDrag = false
                                        autoSelectedIndex = null

                                        if (finalOffset.y < -50f && !wasReordered) {
                                            currentOnCardDrop?.invoke(curIdx, finalGlobal)
                                        }
                                    },
                                    onDragCancel = {
                                        val curIdx = draggingIndex ?: index
                                        currentOnCardDragHover?.invoke(curIdx, Offset(-1000f, -1000f))
                                        draggingIndex = null
                                        dragOffset = Offset.Zero
                                        didReorderDuringDrag = false
                                        autoSelectedIndex = null
                                    }
                                )
                            }
                            .offset {
                                if (isDraggingThis) {
                                    IntOffset(dragX.roundToInt(), dragY.roundToInt())
                                } else {
                                    IntOffset.Zero
                                }
                            }
                    ) {
                        HandCardView(
                            card = card,
                            isSelected = isSelected,
                            isDead = isCardDead(card),
                            isCraftHighlight = isSelected && selectedIndices.size >= 2,
                            isGuided = isGuided,
                            enabled = isCardEnabled,
                            onClick = {
                                if (vibrationEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                                soundController.playCardSelect()
                                currentOnCardClick(index)
                            },
                            modifier = Modifier
                                .alpha(cardAlpha)
                                .graphicsLayer {
                                    if (isDraggingThis) {
                                        scaleX = 1.12f
                                        scaleY = 1.12f
                                        rotationZ = 0f
                                    } else {
                                        rotationZ = fromMiddle * 2.6f
                                    }
                                    transformOrigin = TransformOrigin(0.5f, 1f)
                                }
                        )

                        if (isGuided) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = (-40).dp + bounceOffset.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CobaltMid,
                                    shadowElevation = 8.dp
                                ) {
                                    Text(
                                        text = guideLabel ?: "CHỌN",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MenTroTrauLight,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                Text(
                                    text = "▼",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CobaltMid,
                                    modifier = Modifier.offset(y = (-3).dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Whose hand this is + subtle Smart Phối Men indicator when a combo is ready in hand.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, owner.team.primaryColor().copy(alpha = 0.4f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                ChipView(
                    team = owner.team,
                    animateIn = false,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = owner.name.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            if (craftableIndices.isNotEmpty() && selectedIndices.isEmpty()) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CobaltMid.copy(alpha = 0.11f))
                        .border(0.9.dp, CobaltMid.copy(alpha = 0.42f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LineIconView(
                        icon = LineIcon.Sparkle,
                        color = CobaltMid,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Phối Men",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = CobaltMid,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
