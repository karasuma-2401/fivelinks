package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMist
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GoldAccent
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiLuc
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon

@Composable
fun BoardCell(
    card: Card?,
    chipTeam: Team?,
    isCorner: Boolean,
    isValidPlacement: Boolean,
    isValidSnipeTarget: Boolean,
    isDimmed: Boolean,
    isLastMove: Boolean,
    cellSize: Dp,
    pulse: State<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLockedSequence: Boolean = false,
    isGlazed: Boolean = false,
    isValidGlazeTarget: Boolean = false,
    isHoveredDrop: Boolean = false,
    interactive: Boolean = true,
    animateChipIn: Boolean = true,
) {
    val colors = FiveLinksTheme.colors
    val background = if (isCorner || card == null) colors.cornerCell else card.suit.cardBackground()
    // Harmonize valid placement glow with the tile's Tứ Quý pigment (Son Đỏ for Mai/Cúc, Hoa Lam for Trúc/Tùng)
    val placementAccent = card?.suit?.color() ?: CobaltMid

    val description = buildString {
        if (isCorner) {
            append("Ô góc tự do hoa lam")
        } else if (card != null) {
            append("Ô ${card.rank.porcelainName()} ${card.suit.tuQuyName()}")
        } else {
            append("Ô bàn cờ")
        }
        if (chipTeam != null) {
            append(", có quân của đội ${chipTeam.displayName()}")
        }
        if (isGlazed) {
            append(", đã Tráng Men Khóa bảo hộ")
        }
        if (isValidPlacement) {
            append(", có thể đặt quân")
        }
        if (isValidSnipeTarget) {
            append(", có thể gỡ quân này")
        }
        if (isValidGlazeTarget) {
            append(", có thể Tráng Men Khóa quân này")
        }
        if (isLastMove) {
            append(", nước đi vừa rồi")
        }
    }

    val tileShape = RoundedCornerShape(cellSize * 0.13f)
    val isFocusedTarget = isValidPlacement || isValidSnipeTarget || isValidGlazeTarget || isHoveredDrop
    val reduceMotion = LocalReduceMotion.current
    val targetScale by animateFloatAsState(
        targetValue = when {
            reduceMotion -> 1f
            isHoveredDrop -> 1.12f
            isFocusedTarget -> 1.065f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .zIndex(if (isHoveredDrop) 20f else if (isFocusedTarget) 8f else 0f)
            .graphicsLayer {
                scaleX = targetScale
                scaleY = targetScale
            }
            .padding(0.8.dp)
            .then(
                if (isFocusedTarget) {
                    val focusGlow = when {
                        isValidSnipeTarget -> TamThaiSon
                        isValidGlazeTarget -> GoldAccent
                        else -> placementAccent
                    }
                    Modifier.shadow(
                        elevation = if (isHoveredDrop) 8.dp else 4.dp,
                        shape = tileShape,
                        ambientColor = focusGlow,
                        spotColor = focusGlow
                    )
                } else Modifier
            )
            .clip(tileShape)
            .background(background)
            .border(0.75.dp, colors.cardEdge, tileShape)
            .semantics {
                this.contentDescription = description
                if (interactive) this.role = Role.Button
            }
            .then(if (interactive) Modifier.focusable().clickable(
                interactionSource = null, indication = null, onClick = onClick,
            ) else Modifier)
            .drawWithContent {
                drawContent()
                // Tactile ceramic tile bevel lip along the bottom edge
                drawLine(
                    color = colors.cardEdge.copy(alpha = 0.85f),
                    start = Offset(2.dp.toPx(), size.height - 0.8.dp.toPx()),
                    end = Offset(size.width - 2.dp.toPx(), size.height - 0.8.dp.toPx()),
                    strokeWidth = 1.4.dp.toPx()
                )
                when {
                    isHoveredDrop -> {
                        drawCircle(
                            color = CobaltInkDeep,
                            radius = size.minDimension * 0.45f,
                            style = Stroke(width = size.minDimension * 0.10f)
                        )
                        drawCircle(
                            color = if (isValidSnipeTarget) TamThaiSon.copy(alpha = 0.42f) else TamThaiLuc.copy(alpha = 0.42f),
                            radius = size.minDimension * 0.39f
                        )
                    }
                    isValidPlacement -> drawPlacementGlow(pulse.value, placementAccent)
                    isValidSnipeTarget -> drawCrosshair(pulse.value)
                    isValidGlazeTarget -> drawPlacementGlow(pulse.value, GoldAccent)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        when {
            isCorner -> CornerStarVector(modifier = Modifier.size(cellSize * 0.46f))
            card != null -> BoardCellCardView(card = card, cellSize = cellSize)
        }

        // Dim the card but not the chip, so the position stays readable.
        if (isDimmed) {
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.cellScrim)
            )
        }

        if (chipTeam != null) {
            ChipView(
                team = chipTeam,
                isLastMove = isLastMove,
                isLockedSequence = isLockedSequence,
                isGlazed = isGlazed,
                pulse = pulse,
                animateIn = animateChipIn,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun DrawScope.drawPlacementGlow(pulse: Float, accent: Color) {
    drawRect(accent.copy(alpha = 0.13f + 0.13f * pulse))
    // Translucent pulsing ghost ceramic stone preview harmonized with the Tứ Quý suit pigment
    val stoneR = size.minDimension * (0.24f + 0.04f * pulse)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = 0.34f + 0.18f * pulse),
                accent.copy(alpha = 0.10f + 0.08f * pulse),
                Color.Transparent
            ),
            center = center,
            radius = stoneR * 1.35f
        ),
        radius = stoneR * 1.35f,
        center = center
    )
    val stroke = 2.dp.toPx()
    drawRoundRect(
        color = accent.copy(alpha = 0.68f + 0.32f * pulse),
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(size.minDimension * 0.13f),
        style = Stroke(width = stroke)
    )
}

/**
 * Lock-on brackets in the cell corners around an opponent ceramic stone that can be
 * removed with Rạn Men; they breathe gently in Tam Thái Son pigment.
 */
private fun DrawScope.drawCrosshair(pulse: Float) {
    val color = TamThaiSon.copy(alpha = 0.72f + 0.28f * pulse)
    val stroke = 2.2.dp.toPx()
    val inset = stroke / 2 + size.minDimension * (0.03f + 0.06f * (1f - pulse))
    val arm = size.minDimension * 0.24f
    val left = inset
    val top = inset
    val right = size.width - inset
    val bottom = size.height - inset
    listOf(
        Offset(left, top) to Offset(1f, 1f),
        Offset(right, top) to Offset(-1f, 1f),
        Offset(left, bottom) to Offset(1f, -1f),
        Offset(right, bottom) to Offset(-1f, -1f)
    ).forEach { (corner, dir) ->
        drawLine(color, corner, Offset(corner.x + dir.x * arm, corner.y), stroke, StrokeCap.Round)
        drawLine(color, corner, Offset(corner.x, corner.y + dir.y * arm), stroke, StrokeCap.Round)
    }
}
