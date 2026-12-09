package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.Rank
import com.karasuma.fivelinks.fivelinks_cmp.domain.isJack
import com.karasuma.fivelinks.fivelinks_cmp.domain.isTwoEyedJack
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauSerifFamily
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltWash
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GoldAccent
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.HoaBienEmber
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenRanTeaInk
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauBase
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.PorcelainRim
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.PureWhite
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.VanhNauSoCoLa
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.art_card_back
import fivelinks_cmp.app.shared.generated.resources.art_phong_but
import fivelinks_cmp.app.shared.generated.resources.art_ran_men
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val HandCardWidth = 68.dp

/** Authentic 15th-century Chu Đậu ceramic card back (*vảy cá* + lotus medallion on *men tro trấu*). */
@Composable
fun PorcelainCardBack(
    width: Dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(width * 0.12f)
    Box(
        modifier = modifier
            .size(width, width * 1.48f)
            .clip(shape)
            .background(MenTroTrauLight)
            .border(1.1.dp, VanhNauSoCoLa.copy(alpha = 0.72f), shape)
    ) {
        Image(
            painter = painterResource(Res.drawable.art_card_back),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Authentic 15th-century Vietnamese Chu Đậu porcelain tile-card face:
 * - Standard tiles rest on luminous Men Tro Trấu ash-glaze with tea-rubbed Men Rạn crackle,
 *   Serif numerals, and genuine hand-painted Tứ Quý brushwork (`Hoa Mai / Hoa Cúc / Lá Trúc / Tán Tùng`).
 * - Two-eyed Jacks render as **PHÓNG BÚT** (hand-painted calligraphy brush & swirling cobalt ink bloom).
 * - One-eyed Jacks render as **RẠN MEN** (hand-painted Tam Thái ceramic disc splitting along cobalt crackle veins).
 */
@Composable
fun PlayingCardFace(
    card: Card,
    width: Dp,
    modifier: Modifier = Modifier,
    showJackRole: Boolean = true
) {
    if (showJackRole && card.isJack()) {
        ChuDauPowerTileFace(
            card = card,
            width = width,
            modifier = modifier
        )
        return
    }

    val density = LocalDensity.current
    val indexRankSize = with(density) { (width * 0.25f).toSp() }
    val cornerRankSize = with(density) { (width * 0.16f).toSp() }
    val royalLabelSize = with(density) { (width * 0.125f).toSp() }
    val shape = RoundedCornerShape(width * 0.12f)
    val isRoyal = card.rank.isRoyalChuDau()
    val rimColor = when (card.rank) {
        Rank.ACE -> TamThaiSon.copy(alpha = 0.85f)
        Rank.KING -> VanhNauSoCoLa.copy(alpha = 0.85f)
        Rank.QUEEN -> card.suit.color().copy(alpha = 0.72f)
        else -> FiveLinksTheme.colors.cardEdge
    }

    Box(
        modifier = modifier
            .size(width, width * 1.48f)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = when (card.rank) {
                        Rank.ACE -> listOf(Color(0xFFFFFDF7), Color(0xFFF6EFE0), Color(0xFFECE0C8))
                        Rank.KING -> listOf(Color(0xFFFFFCF5), Color(0xFFF3ECDD), Color(0xFFE7DEC9))
                        Rank.QUEEN -> listOf(PureWhite, Color(0xFFF2F5F7), Color(0xFFE3EAF0))
                        else -> listOf(PureWhite, MenTroTrauLight, MenTroTrauBase)
                    }
                )
            )
            .border(if (isRoyal) 1.35.dp else 1.dp, rimColor, shape)
    ) {
        // Tea-rubbed Men Rạn crackle + distinct Chu Đậu collector medallion architecture for Tam Quý (1 · 11 · 12)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawMenRanCrackle(alpha = if (isRoyal) 0.18f else 0.13f)
            val suitInk = card.suit.color()
            val inset = 2.6.dp.toPx()
            drawRoundRect(
                color = (if (card.rank == Rank.ACE) TamThaiSon else suitInk).copy(alpha = if (isRoyal) 0.52f else 0.18f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius((width * 0.08f).toPx()),
                style = Stroke(width = if (isRoyal) 1.0.dp.toPx() else 0.65.dp.toPx())
            )
            if (isRoyal) {
                val inner = 4.9.dp.toPx()
                drawRoundRect(
                    color = VanhNauSoCoLa.copy(alpha = 0.44f),
                    topLeft = Offset(inner, inner),
                    size = Size(size.width - inner * 2f, size.height - inner * 2f),
                    cornerRadius = CornerRadius((width * 0.06f).toPx()),
                    style = Stroke(width = 0.6.dp.toPx())
                )
                val cx = size.width / 2f
                val cy = size.height * 0.50f
                val haloR = size.width * 0.34f
                when (card.rank) {
                    Rank.QUEEN -> {
                        // 11 Trân: luminous watered Bổ Ô lotus halo behind the blossom
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(suitInk.copy(alpha = 0.13f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = haloR * 1.18f
                            ),
                            radius = haloR * 1.18f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = suitInk.copy(alpha = 0.34f),
                            radius = haloR,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                        drawCircle(
                            color = VanhNauSoCoLa.copy(alpha = 0.28f),
                            radius = haloR * 0.86f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.55.dp.toPx())
                        )
                    }
                    Rank.KING -> {
                        // 12 Kiệt: 12-petal Chu Đậu Băng Cánh Sen lotus halo ring around the emblem
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(GoldAccent.copy(alpha = 0.18f), suitInk.copy(alpha = 0.06f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = haloR * 1.25f
                            ),
                            radius = haloR * 1.25f,
                            center = Offset(cx, cy)
                        )
                        val petals = 12
                        for (i in 0 until petals) {
                            val ang = (i * 2.0 * PI / petals).toFloat()
                            val px = cx + cos(ang) * haloR
                            val py = cy + sin(ang) * haloR
                            drawCircle(
                                color = suitInk.copy(alpha = 0.24f),
                                radius = haloR * 0.22f,
                                center = Offset(px, py),
                                style = Stroke(width = 0.75.dp.toPx())
                            )
                        }
                        drawCircle(
                            color = VanhNauSoCoLa.copy(alpha = 0.45f),
                            radius = haloR * 0.92f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.85.dp.toPx())
                        )
                    }
                    Rank.ACE -> {
                        // 1 Độc Bản: faint Chu Đậu vảy cá arc wash + imperial double-ring medallion
                        val scaleR = size.width * 0.16f
                        for (row in 1..4) {
                            val y = size.height * (0.20f + row * 0.15f)
                            val xOff = if (row % 2 == 0) scaleR * 0.5f else 0f
                            for (col in 0..3) {
                                val x = inner + col * scaleR * 1.5f + xOff
                                if (x < size.width - inner) {
                                    drawCircle(
                                        color = suitInk.copy(alpha = 0.07f),
                                        radius = scaleR,
                                        center = Offset(x, y),
                                        style = Stroke(width = 0.6.dp.toPx())
                                    )
                                }
                            }
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(TamThaiSon.copy(alpha = 0.14f), GoldAccent.copy(alpha = 0.12f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = haloR * 1.32f
                            ),
                            radius = haloR * 1.32f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = TamThaiSon.copy(alpha = 0.48f),
                            radius = haloR * 1.06f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.05.dp.toPx())
                        )
                        drawCircle(
                            color = suitInk.copy(alpha = 0.42f),
                            radius = haloR * 0.92f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.65.dp.toPx())
                        )
                    }
                    else -> Unit
                }
            }
        }

        CardIndex(
            card = card,
            rankSize = indexRankSize,
            suitSize = width * 0.19f,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = width * 0.09f, top = width * 0.08f)
        )

        // Top-right kiln-fire Tam Quý seal badge (+1 Hỏa Lực cue!) so 1 · 11 · 12 are unmistakably special
        if (isRoyal && width >= 48.dp) {
            val sealBg = if (card.rank == Rank.ACE) TamThaiSon else VanhNauSoCoLa
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = width * 0.10f, end = width * 0.10f)
                    .size(width * 0.22f)
                    .clip(RoundedCornerShape(width * 0.055f))
                    .background(sealBg.copy(alpha = 0.14f))
                    .border(0.75.dp, sealBg.copy(alpha = 0.72f), RoundedCornerShape(width * 0.055f)),
                contentAlignment = Alignment.Center
            ) {
                LineIconView(
                    icon = LineIcon.KilnFlame,
                    color = if (card.rank == Rank.ACE) TamThaiSon else GoldAccent,
                    modifier = Modifier.size(width * 0.145f)
                )
            }
        }

        SuitVector(
            suit = card.suit,
            modifier = Modifier
                .align(Alignment.Center)
                .size(if (card.rank == Rank.ACE) width * 0.60f else width * 0.56f),
            color = card.suit.color()
        )

        if (isRoyal && width >= 52.dp) {
            val plaqueBg = when (card.rank) {
                Rank.ACE -> TamThaiSon
                Rank.KING -> VanhNauSoCoLa
                else -> card.suit.color()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = width * 0.09f, bottom = width * 0.085f)
                    .clip(RoundedCornerShape(width * 0.06f))
                    .background(plaqueBg.copy(alpha = 0.13f))
                    .border(0.65.dp, plaqueBg.copy(alpha = 0.55f), RoundedCornerShape(width * 0.06f))
                    .padding(horizontal = width * 0.065f, vertical = width * 0.022f)
            ) {
                Text(
                    text = card.rank.porcelainName(),
                    fontFamily = ChuDauSerifFamily,
                    fontSize = royalLabelSize * 0.92f,
                    lineHeight = royalLabelSize,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.25.sp,
                    color = plaqueBg,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        CardIndex(
            card = card,
            rankSize = cornerRankSize,
            suitSize = width * 0.13f,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = width * 0.09f, bottom = width * 0.08f)
                .rotate(180f)
        )
    }
}

@Composable
private fun ChuDauPowerTileFace(
    card: Card,
    width: Dp,
    modifier: Modifier = Modifier
) {
    val isWild = card.isTwoEyedJack()
    val density = LocalDensity.current
    val cornerSize = with(density) { (width * 0.11f).toSp() }
    val subSize = with(density) { (width * 0.105f).toSp() }
    val shape = RoundedCornerShape(width * 0.12f)
    val accentColor = if (isWild) CobaltMid else TamThaiSon
    val outerRim = if (isWild) CobaltInkDeep else VanhNauSoCoLa

    Box(
        modifier = modifier
            .size(width, width * 1.48f)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(PureWhite, MenTroTrauLight, MenTroTrauBase)
                )
            )
            .border(1.3.dp, outerRim.copy(alpha = 0.85f), shape)
    ) {
        // Chỉ Lam Đôi / Tam Thái double inner ceramic frame + Men Rạn crackle
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawMenRanCrackle(alpha = if (isWild) 0.14f else 0.22f)
            val inset = 3.dp.toPx()
            drawRoundRect(
                color = accentColor.copy(alpha = 0.55f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius((width * 0.08f).toPx()),
                style = Stroke(width = 0.8.dp.toPx())
            )
        }

        // Top-left compact seal stays 100% visible even when cards are fanned in hand
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = width * 0.085f, top = width * 0.08f),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = if (isWild) "PHÓNG" else "RẠN",
                fontFamily = ChuDauSerifFamily,
                fontSize = cornerSize,
                lineHeight = cornerSize * 1.05f,
                fontWeight = FontWeight.Bold,
                color = if (isWild) CobaltInkDeep else TamThaiSon,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = if (isWild) "BÚT" else "MEN",
                fontFamily = ChuDauSerifFamily,
                fontSize = cornerSize,
                lineHeight = cornerSize * 1.05f,
                fontWeight = FontWeight.Bold,
                color = if (isWild) CobaltMid else VanhNauSoCoLa,
                maxLines = 1,
                softWrap = false
            )
        }

        SuitVector(
            suit = card.suit,
            modifier = Modifier.align(Alignment.TopEnd)
                .padding(top = width * 0.085f, end = width * 0.085f)
                .size(width * 0.25f),
        )

        Image(
            painter = painterResource(if (isWild) Res.drawable.art_phong_but else Res.drawable.art_ran_men),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = width * 0.06f)
                .size(width * 0.64f)
        )

        Text(
            text = if (isWild) "Điểm Tự Do" else "Gỡ Quân",
            fontFamily = ChuDauSerifFamily,
            fontSize = subSize,
            lineHeight = subSize * 1.15f,
            fontWeight = FontWeight.Bold,
            color = if (isWild) CobaltWash else VanhNauSoCoLa,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = width * 0.075f)
        )
    }
}

internal fun DrawScope.drawMenRanCrackle(alpha: Float) {
    val w = size.width
    val h = size.height
    val crackle = Path().apply {
        moveTo(0f, h * 0.22f)
        lineTo(w * 0.32f, h * 0.29f)
        lineTo(w * 0.66f, h * 0.15f)
        lineTo(w, h * 0.26f)

        moveTo(w * 0.32f, h * 0.29f)
        lineTo(w * 0.42f, h * 0.58f)
        lineTo(w * 0.18f, h * 0.78f)
        lineTo(0f, h * 0.72f)

        moveTo(w * 0.42f, h * 0.58f)
        lineTo(w * 0.80f, h * 0.52f)
        lineTo(w, h * 0.63f)

        moveTo(w * 0.18f, h * 0.78f)
        lineTo(w * 0.58f, h * 0.89f)
        lineTo(w, h * 0.84f)
    }
    drawPath(
        path = crackle,
        color = MenRanTeaInk.copy(alpha = alpha),
        style = Stroke(width = 0.75f)
    )
}

@Composable
private fun CardIndex(
    card: Card,
    rankSize: TextUnit,
    suitSize: Dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = card.rank.shortName(),
            fontFamily = ChuDauSerifFamily,
            fontSize = rankSize,
            lineHeight = rankSize,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            color = card.suit.color(),
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.height(suitSize * 0.14f))
        SuitVector(
            suit = card.suit,
            modifier = Modifier.size(suitSize),
            color = card.suit.color()
        )
    }
}

@Composable
fun HandCardView(
    card: Card,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    width: Dp = HandCardWidth,
    isDead: Boolean = false,
    isCraftHighlight: Boolean = false,
    isPartnerHint: Boolean = false,
    isGuided: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit = {}
) {
    val reduceMotion = LocalReduceMotion.current
    val targetLift = when {
        isSelected -> (-14).dp
        isPartnerHint -> (-6).dp
        else -> 0.dp
    }
    val lift by animateDpAsState(
        targetValue = targetLift,
        animationSpec = if (reduceMotion) spring(stiffness = Spring.StiffnessHigh) else spring(
            dampingRatio = 0.7f,
            stiffness = Spring.StiffnessMediumLow
        )
    )
    val shape = RoundedCornerShape(width * 0.12f)
    val (borderWidth, borderColor) = when {
        isCraftHighlight -> 2.3.dp to HoaBienEmber
        isGuided -> 2.3.dp to CobaltMid
        isSelected -> 2.2.dp to CobaltInkDeep
        isPartnerHint -> 2.dp to Color(0xFFDAA43E)
        else -> 1.dp to PorcelainRim
    }

    val cardDesc = buildString {
        if (card.isJack()) {
            append("Thẻ ${card.porcelainLabel()}")
            append(if (card.isTwoEyedJack()) ", đặt quân tự do" else ", gỡ quân đối thủ")
        } else {
            append("Thẻ mẫu ${card.porcelainLabel()}")
        }
        if (isSelected) append(", đang chọn")
        if (isDead) append(", thẻ hết ô có thể đổi")
        if (!enabled) append(", chưa tới lượt")
    }

    // Physical thick glazed ceramic tile (3dp stoneware bottom bevel lip + specular top edge)
    val bevelColor = when {
        isCraftHighlight -> HoaBienEmber.copy(alpha = 0.72f)
        isSelected -> CobaltInkDeep.copy(alpha = 0.75f)
        else -> VanhNauSoCoLa.copy(alpha = 0.42f)
    }
    Box(
        modifier = modifier
            .offset(y = if (reduceMotion) targetLift else lift)
            .shadow(
                elevation = if (isSelected || isGuided) 14.dp else 5.dp,
                shape = shape,
                ambientColor = if (isSelected || isGuided) CobaltInkDeep else Color.Black.copy(alpha = 0.45f),
                spotColor = if (isSelected || isGuided) CobaltInkDeep else Color.Black.copy(alpha = 0.55f)
            )
            .clip(shape)
            .background(bevelColor)
            .padding(bottom = 3.dp)
            .semantics {
                this.contentDescription = cardDesc
                this.role = Role.Button
            }
            .focusable(enabled = enabled)
            .clickable(
                interactionSource = null,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        PlayingCardFace(card = card, width = width)

        if (isDead) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(Color(0xFF1A1512).copy(alpha = 0.56f))
            ) {
                val deadSize = with(LocalDensity.current) { (width * 0.13f).toSp() }
                Text(
                    text = "ĐỔI",
                    fontFamily = ChuDauSerifFamily,
                    fontSize = deadSize,
                    lineHeight = deadSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MenTroTrauLight,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = width * 0.09f, bottom = width * 0.12f)
                )
            }
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .border(borderWidth, borderColor, shape)
        )
    }
}

/** Small glazed porcelain tile used inline in banners and the Phối Men bar. */
@Composable
fun MiniCard(
    card: Card,
    modifier: Modifier = Modifier,
    width: Dp = 26.dp
) {
    val shape = RoundedCornerShape(width * 0.18f)
    val edge = FiveLinksTheme.colors.cardEdge
    Box(
        modifier = modifier
            .size(width, width * 1.25f)
            .clip(shape)
            .background(card.suit.cardBackground())
            .then(if (edge.alpha > 0f) Modifier.border(1.dp, edge, shape) else Modifier)
    ) {
        BoardCellCardView(card = card, cellSize = width * 1.08f)
    }
}

/**
 * Rank + hand-painted Tứ Quý emblem printed on a clean Men Tro Trấu 10×10 board tile
 * (2-tier legibility: generous Lưu Bạch breathing room inside tiny 32dp tiles).
 */
@Composable
fun BoardCellCardView(
    card: Card,
    cellSize: Dp,
    modifier: Modifier = Modifier
) {
    val rankSize = with(LocalDensity.current) { (cellSize * 0.34f).toSp() }
    val isMaster = card.rank.isRoyalChuDau()
    Box(modifier = modifier.fillMaxSize()) {
        if (isMaster) {
            // Subtle warm kiln-gold dot in top-right marks Độc Bản (1), Trân Phẩm (11), Kiệt Tác (12)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = (size.minDimension * 0.065f).coerceAtLeast(1.4f)
                drawCircle(
                    color = Color(0xFFD89F38).copy(alpha = 0.85f),
                    radius = r,
                    center = Offset(size.width - r * 2.1f, r * 2.1f)
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = card.rank.shortName(),
                fontFamily = ChuDauSerifFamily,
                fontSize = rankSize,
                lineHeight = rankSize,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                color = card.suit.color(),
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(cellSize * 0.04f))
            SuitVector(
                suit = card.suit,
                modifier = Modifier.size(cellSize * 0.34f),
                color = card.suit.color()
            )
        }
    }
}
