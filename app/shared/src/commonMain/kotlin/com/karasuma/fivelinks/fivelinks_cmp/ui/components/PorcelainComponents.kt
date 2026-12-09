package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CeladonBase
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CeladonEdge
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CeladonInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CeladonLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CeladonMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauSerifFamily
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMist
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltWash
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GlazeTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenRanTeaInk
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauBase
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.PorcelainRim
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.PureWhite
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSonDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.VanhNauSoCoLa
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.bg_corner_filigree
import fivelinks_cmp.app.shared.generated.resources.icon_brush_settings
import org.jetbrains.compose.resources.painterResource

enum class PorcelainPlaqueStyle {
    COBALT_PRIMARY,
    IVORY_SECONDARY,
    CINNABAR_ACCENT,
}

/**
 * Full-bleed Chu Đậu porcelain canvas framed like an heirloom ceramic plate:
 * - Luminous Men Tro Trấu ash-glaze (Day) or warm tea-table dark wood (Night)
 * - Ultra-delicate tea-rubbed Men Rạn craquelure across the glaze
 * - Authentic outer iron-brown kiln lip (Vành Nâu Sô-cô-la) + inner Chỉ Lam Đôi hairline.
 */
@Composable
fun ChuDauScreenFrame(
    modifier: Modifier = Modifier,
    showRimFrame: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = FiveLinksTheme.colors
    val glaze = colors.glazeTheme
    val isNight = colors.isNight
    val bgBrush = when (glaze) {
        GlazeTheme.TRA_DEM -> Brush.verticalGradient(
            colors = listOf(Color(0xFF241B16), Color(0xFF1A1512), Color(0xFF120E0B))
        )
        GlazeTheme.MEN_NGOC -> Brush.verticalGradient(
            colors = listOf(CeladonLight, CeladonBase, CeladonEdge)
        )
        GlazeTheme.HOA_LAM -> Brush.verticalGradient(
            colors = listOf(Color(0xFFF3F4EF), MenTroTrauBase, Color(0xFFE1E5DD))
        )
    }
    val rimInnerAccent = when (glaze) {
        GlazeTheme.MEN_NGOC -> CeladonMid
        else -> CobaltMid
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .drawWithContent {
                drawContent()
                if (!isNight) {
                    // Subtle Men Rạn tea-ink glaze veins + kiln ash micro-flecks
                    val w = size.width
                    val h = size.height
                    val veins = Path().apply {
                        moveTo(0f, h * 0.14f)
                        lineTo(w * 0.24f, h * 0.19f)
                        lineTo(w * 0.56f, h * 0.11f)
                        lineTo(w, h * 0.18f)

                        moveTo(w * 0.24f, h * 0.19f)
                        lineTo(w * 0.34f, h * 0.44f)
                        lineTo(w * 0.12f, h * 0.62f)
                        lineTo(0f, h * 0.56f)

                        moveTo(w * 0.56f, h * 0.11f)
                        lineTo(w * 0.78f, h * 0.38f)
                        lineTo(w, h * 0.34f)

                        moveTo(w * 0.78f, h * 0.38f)
                        lineTo(w * 0.68f, h * 0.72f)
                        lineTo(w, h * 0.80f)

                        moveTo(w * 0.12f, h * 0.62f)
                        lineTo(w * 0.42f, h * 0.84f)
                        lineTo(w * 0.68f, h * 0.72f)
                    }
                    drawPath(
                        path = veins,
                        color = MenRanTeaInk.copy(alpha = if (glaze == GlazeTheme.MEN_NGOC) 0.065f else 0.055f),
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                    // Subtle warm ceramic iron-mineral kiln specks
                    val fleckColor = VanhNauSoCoLa.copy(alpha = 0.07f)
                    val flecks = listOf(
                        0.12f to 0.08f, 0.87f to 0.12f, 0.28f to 0.31f, 0.73f to 0.26f,
                        0.09f to 0.52f, 0.91f to 0.48f, 0.22f to 0.78f, 0.81f to 0.86f,
                        0.48f to 0.93f, 0.61f to 0.06f, 0.39f to 0.67f, 0.16f to 0.91f
                    )
                    flecks.forEachIndexed { idx, (fx, fy) ->
                        drawCircle(
                            color = fleckColor,
                            radius = (if (idx % 3 == 0) 1.3f else 0.85f).dp.toPx(),
                            center = Offset(w * fx, h * fy)
                        )
                    }
                }

                if (showRimFrame) {
                    val lipInset = 5.dp.toPx()
                    val cobaltOuter = 8.5.dp.toPx()
                    val cobaltInner = 11.5.dp.toPx()
                    // Vành miệng nâu sô-cô-la (authentic iron-brown kiln lip)
                    drawRect(
                        color = VanhNauSoCoLa.copy(alpha = if (isNight) 0.48f else 0.58f),
                        topLeft = Offset(lipInset, lipInset),
                        size = Size(size.width - lipInset * 2f, size.height - lipInset * 2f),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    // Chỉ Lam Đôi / Chỉ Ngọc Đôi
                    drawRect(
                        color = rimInnerAccent.copy(alpha = if (isNight) 0.35f else 0.48f),
                        topLeft = Offset(cobaltOuter, cobaltOuter),
                        size = Size(size.width - cobaltOuter * 2f, size.height - cobaltOuter * 2f),
                        style = Stroke(width = 1.1.dp.toPx())
                    )
                    drawRect(
                        color = rimInnerAccent.copy(alpha = if (isNight) 0.20f else 0.26f),
                        topLeft = Offset(cobaltInner, cobaltInner),
                        size = Size(size.width - cobaltInner * 2f, size.height - cobaltInner * 2f),
                        style = Stroke(width = 0.65.dp.toPx())
                    )
                }
            }
    ) {
        // Hand-painted Chu Đậu lotus & auspicious cloud corner brushwork (mirrored softly in 4 corners)
        run {
            val filigreePainter = painterResource(Res.drawable.bg_corner_filigree)
            val filigreeTint = when (glaze) {
                GlazeTheme.MEN_NGOC -> ColorFilter.tint(CeladonMid)
                GlazeTheme.TRA_DEM -> ColorFilter.tint(CobaltMist)
                GlazeTheme.HOA_LAM -> null
            }
            val baseAlpha = when (glaze) {
                GlazeTheme.TRA_DEM -> 0.14f
                GlazeTheme.MEN_NGOC -> 0.15f
                GlazeTheme.HOA_LAM -> 0.18f
            }
            val filigreeAlpha = if (showRimFrame) baseAlpha else baseAlpha * 0.45f
            val cornerSize = if (showRimFrame) 116.dp else 94.dp
            val cornerPad = if (showRimFrame) 14.dp else 8.dp
            // Top-Left
            Image(
                painter = filigreePainter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = filigreeTint,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = cornerPad, top = cornerPad + 24.dp)
                    .size(cornerSize)
                    .alpha(filigreeAlpha)
            )
            // Top-Right (mirrored X)
            Image(
                painter = filigreePainter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = filigreeTint,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = cornerPad, top = cornerPad + 24.dp)
                    .size(cornerSize)
                    .graphicsLayer { scaleX = -1f }
                    .alpha(filigreeAlpha)
            )
            // Bottom-Left (mirrored Y)
            Image(
                painter = filigreePainter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = filigreeTint,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = cornerPad, bottom = cornerPad + 24.dp)
                    .size(cornerSize)
                    .graphicsLayer { scaleY = -1f }
                    .alpha(filigreeAlpha)
            )
            // Bottom-Right (mirrored XY)
            Image(
                painter = filigreePainter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = filigreeTint,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = cornerPad, bottom = cornerPad + 24.dp)
                    .size(cornerSize)
                    .graphicsLayer { scaleX = -1f; scaleY = -1f }
                    .alpha(filigreeAlpha)
            )
        }
        content()
    }
}

/**
 * Authentic 15th-century Chu Đậu "Bổ Ô" cartouche silhouette:
 * scalloped side cloud-lobes & gently notched shoulder curves — replacing flat Material rectangles.
 */
private fun buildBoOCartouchePath(width: Float, height: Float, inset: Float = 0f): Path {
    val l = inset
    val t = inset
    val r = width - inset
    val b = height - inset
    val w = r - l
    val h = b - t
    val midY = t + h / 2f
    val shoulderX = (h * 0.36f).coerceAtMost(w * 0.16f)
    val pinchX = (h * 0.16f).coerceAtMost(w * 0.08f)
    val curveY = h * 0.24f

    return Path().apply {
        moveTo(l + shoulderX, t)
        lineTo(r - shoulderX, t)
        // Top-right scalloped shoulder down into right cloud lobe
        cubicTo(r - pinchX, t, r - pinchX, t + curveY, r, midY)
        // Right cloud lobe down into bottom-right shoulder
        cubicTo(r - pinchX, b - curveY, r - pinchX, b, r - shoulderX, b)
        lineTo(l + shoulderX, b)
        // Bottom-left shoulder up into left cloud lobe
        cubicTo(l + pinchX, b, l + pinchX, b - curveY, l, midY)
        // Left cloud lobe up into top-left shoulder
        cubicTo(l + pinchX, t + curveY, l + pinchX, t, l + shoulderX, t)
        close()
    }
}

private val BoOCartoucheShape = GenericShape { size, _ ->
    addPath(buildBoOCartouchePath(size.width, size.height, inset = 0f))
}

/**
 * Authentic Chu Đậu "Bổ Ô" Cartouche Button:
 * - Primary: rich brushed cobalt ink-wash fill with milky ash-glaze Serif title.
 * - Secondary: luminous Men Tro Trấu cartouche framed by Chỉ Lam Đôi double hairline & corner lotus ticks.
 * - Accent: Tam Thái iron-red glaze wash.
 */
@Composable
fun BoOCartoucheButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    style: PorcelainPlaqueStyle = PorcelainPlaqueStyle.COBALT_PRIMARY,
    enabled: Boolean = true,
) {
    val colors = FiveLinksTheme.colors
    val isNight = colors.isNight
    val isCeladon = colors.glazeTheme == GlazeTheme.MEN_NGOC
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
    )

    // Subtle diagonal ceramic glaze specular sheen gliding across primary buttons
    val sheenProgress = if (!reduceMotion && style == PorcelainPlaqueStyle.COBALT_PRIMARY && enabled) {
        val transition = rememberInfiniteTransition()
        val p by transition.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            )
        )
        p
    } else -1f

    val bgBrush = when (style) {
        PorcelainPlaqueStyle.COBALT_PRIMARY -> if (isCeladon) {
            Brush.horizontalGradient(
                colors = listOf(CeladonInkDeep, CeladonMid, Color(0xFF245C4D), CeladonInkDeep)
            )
        } else {
            Brush.horizontalGradient(
                colors = listOf(CobaltInkDeep, CobaltMid, Color(0xFF1B4182), CobaltInkDeep)
            )
        }
        PorcelainPlaqueStyle.CINNABAR_ACCENT -> Brush.horizontalGradient(
            colors = listOf(TamThaiSonDeep, TamThaiSon, TamThaiSonDeep)
        )
        PorcelainPlaqueStyle.IVORY_SECONDARY -> if (isCeladon) {
            Brush.verticalGradient(colors = listOf(PureWhite, CeladonLight, CeladonBase))
        } else {
            Brush.verticalGradient(colors = listOf(PureWhite, MenTroTrauLight, MenTroTrauBase))
        }
    }

    val bevelBottomColor = when (style) {
        PorcelainPlaqueStyle.COBALT_PRIMARY -> if (isCeladon) Color(0xFF0E2922) else Color(0xFF0C1E3F)
        PorcelainPlaqueStyle.CINNABAR_ACCENT -> Color(0xFF4F130B)
        PorcelainPlaqueStyle.IVORY_SECONDARY -> if (isCeladon) Color(0xFF9EB5A8) else Color(0xFFB7C2BE)
    }

    val titleColor = when (style) {
        PorcelainPlaqueStyle.IVORY_SECONDARY -> if (isCeladon) CeladonInkDeep else CobaltInkDeep
        else -> MenTroTrauLight
    }

    val subtitleColor = when (style) {
        PorcelainPlaqueStyle.IVORY_SECONDARY -> if (isCeladon) CeladonMid.copy(alpha = 0.85f) else CobaltMid.copy(alpha = 0.82f)
        else -> CobaltMist.copy(alpha = 0.92f)
    }

    // Sculpted 3D porcelain plaque thickness (bottom kiln lip visible beneath button)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = if (enabled) 1f else 0.44f
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (pressed && enabled) 2.dp.toPx() else 0f
            }
            .shadow(
                elevation = if (!enabled) 0.dp else if (pressed) 2.dp else if (style == PorcelainPlaqueStyle.IVORY_SECONDARY) 5.dp else 9.dp,
                shape = BoOCartoucheShape,
                ambientColor = if (isNight) Color.Black else CobaltInkDeep.copy(alpha = 0.24f),
                spotColor = if (isNight) Color.Black else CobaltInkDeep.copy(alpha = 0.30f)
            )
            .clip(BoOCartoucheShape)
            .background(bevelBottomColor)
            .padding(bottom = if (pressed && enabled) 1.dp else 3.dp)
            .clip(BoOCartoucheShape)
            .background(bgBrush)
            .drawWithContent {
                drawContent()
                val primaryBorder = if (isCeladon) CeladonMid else CobaltMid
                val outerStroke = if (style == PorcelainPlaqueStyle.IVORY_SECONDARY) {
                    primaryBorder.copy(alpha = 0.78f)
                } else {
                    CobaltMist.copy(alpha = 0.48f)
                }
                val innerStroke = if (style == PorcelainPlaqueStyle.IVORY_SECONDARY) {
                    primaryBorder.copy(alpha = 0.36f)
                } else {
                    MenTroTrauLight.copy(alpha = 0.28f)
                }
                // Top ceramic glaze specular rim highlight
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, PureWhite.copy(alpha = if (style == PorcelainPlaqueStyle.IVORY_SECONDARY) 0.75f else 0.30f), Color.Transparent)
                    ),
                    start = Offset(size.width * 0.16f, 2.dp.toPx()),
                    end = Offset(size.width * 0.84f, 2.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
                // Gliding glaze sheen across cobalt plaque
                if (sheenProgress in -0.2f..1.3f) {
                    val cx = size.width * sheenProgress
                    val bandW = size.width * 0.28f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, PureWhite.copy(alpha = 0.13f), Color.Transparent),
                            start = Offset(cx - bandW, 0f),
                            end = Offset(cx + bandW, size.height)
                        )
                    )
                }
                // Chỉ Lam Đôi double scalloped cartouche border
                drawPath(
                    path = buildBoOCartouchePath(size.width, size.height, inset = 1.6.dp.toPx()),
                    color = outerStroke,
                    style = Stroke(width = 1.35.dp.toPx(), join = StrokeJoin.Round)
                )
                drawPath(
                    path = buildBoOCartouchePath(size.width, size.height, inset = 4.6.dp.toPx()),
                    color = innerStroke,
                    style = Stroke(width = 0.8.dp.toPx(), join = StrokeJoin.Round)
                )
                // Delicate hand-brushed lobe dots inside left & right cartouche tips
                val lobeOffset = 10.dp.toPx()
                val midY = size.height / 2f
                val dotColor = if (style == PorcelainPlaqueStyle.IVORY_SECONDARY) {
                    primaryBorder.copy(alpha = 0.58f)
                } else {
                    CobaltMist.copy(alpha = 0.65f)
                }
                drawCircle(dotColor, 2.dp.toPx(), Offset(lobeOffset, midY))
                drawCircle(dotColor, 2.dp.toPx(), Offset(size.width - lobeOffset, midY))
            }
            .semantics { this.role = Role.Button }
            .focusable(enabled = enabled)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 28.dp, vertical = if (subtitle != null) 11.dp else 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                fontFamily = ChuDauCalligraphyFont,
                fontSize = 22.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.2.sp,
                color = titleColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtitleColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Backwards-compatible delegate forwarding to [BoOCartoucheButton]. */
@Composable
fun PorcelainPlaqueButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    style: PorcelainPlaqueStyle = PorcelainPlaqueStyle.COBALT_PRIMARY,
    @Suppress("UNUSED_PARAMETER") trailingIcon: LineIcon? = LineIcon.ArrowRight,
    enabled: Boolean = true,
) {
    BoOCartoucheButton(
        title = title,
        onClick = onClick,
        modifier = modifier,
        subtitle = subtitle,
        style = style,
        enabled = enabled
    )
}

/** Quiet top-right hand-painted 8-petal Chu Đậu lotus medallion for opening Settings. */
@Composable
fun ChuDauSettingsButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FiveLinksTheme.colors
    val isNight = colors.isNight
    val isCeladon = colors.glazeTheme == GlazeTheme.MEN_NGOC
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
    )
    Box(
        modifier = modifier
            .size(44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(4.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.16f))
            .clip(CircleShape)
            .background(
                when {
                    isNight -> Color(0xFF28201B)
                    isCeladon -> CeladonLight
                    else -> MenTroTrauLight
                }
            )
            .border(
                1.1.dp,
                when {
                    isNight -> VanhNauSoCoLa.copy(alpha = 0.65f)
                    isCeladon -> CeladonMid.copy(alpha = 0.50f)
                    else -> CobaltMid.copy(alpha = 0.45f)
                },
                CircleShape
            )
            .semantics {
                this.contentDescription = "Cài đặt"
                this.role = Role.Button
            }
            .focusable()
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(Res.drawable.icon_brush_settings),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = when {
                isNight -> ColorFilter.tint(CobaltMist)
                isCeladon -> ColorFilter.tint(CeladonInkDeep)
                else -> null
            },
            modifier = Modifier.size(26.dp)
        )
    }
}

/**
 * Shared Men Tro Trấu (Day) or dark tea-table (Night) surface panel
 * framed with subtle Chỉ Lam Đôi hairline.
 */
@Composable
fun PorcelainSurfacePanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val isNight = FiveLinksTheme.colors.isNight
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isNight) 8.dp else 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (isNight) 0.35f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (isNight) 0.45f else 0.12f)
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 10.dp),
        content = content
    )
}

/**
 * White Men Tro Trấu porcelain tea saucer ("Đĩa Chuyền Men · Tiếp Sức") for Alliance 2v2,
 * framed with Vành Nâu Sô-cô-la outer lip & Chỉ Lam Đôi inner ring.
 */
@Composable
fun PorcelainRelaySaucer(
    card: Card?,
    modifier: Modifier = Modifier,
    diameter: Dp = 132.dp,
    label: String = "TIẾP SỨC"
) {
    Box(
        modifier = modifier
            .size(diameter)
            .shadow(8.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.28f))
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(PureWhite, MenTroTrauLight, MenTroTrauBase)
                )
            )
            .border(1.5.dp, VanhNauSoCoLa.copy(alpha = 0.72f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(diameter)) {
            drawCircle(
                color = CobaltMid.copy(alpha = 0.42f),
                radius = size.minDimension * 0.44f,
                style = Stroke(width = 1.1.dp.toPx())
            )
            drawCircle(
                color = CobaltWash.copy(alpha = 0.26f),
                radius = size.minDimension * 0.405f,
                style = Stroke(width = 0.65.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (card != null) {
                PlayingCardFace(
                    card = card,
                    width = diameter * 0.34f,
                    showJackRole = true
                )
            } else {
                Text(
                    text = "Trống",
                    fontFamily = ChuDauSerifFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = CobaltWash.copy(alpha = 0.7f)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontFamily = ChuDauSerifFamily,
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = CobaltInkDeep,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact ceramic scoreboard rail embedding miniature glazed stones (Hoa Lam vs Tam Thái Son).
 */
@Composable
fun PorcelainScoreRail(
    blueScore: Int,
    redScore: Int,
    targetSequences: Int,
    modifier: Modifier = Modifier,
    clockLabel: String? = null
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .shadow(4.dp, shape, ambientColor = Color.Black.copy(alpha = 0.16f))
            .clip(shape)
            .background(MenTroTrauLight)
            .border(1.dp, CobaltMid.copy(alpha = 0.35f), shape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChipView(team = Team.BLUE, animateIn = false, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$blueScore/$targetSequences",
                fontFamily = ChuDauSerifFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = CobaltInkDeep
            )
        }

        Text(
            text = "·",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = CobaltWash
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            ChipView(team = Team.RED, animateIn = false, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$redScore/$targetSequences",
                fontFamily = ChuDauSerifFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TamThaiSon
            )
        }

        if (clockLabel != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MenTroTrauBase)
                    .border(1.dp, PorcelainRim, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = clockLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CobaltInkDeep
                )
            }
        }
    }
}

/** Delicate cobalt-wash brush divider (replaces synthetic gold rule). */
@Composable
fun KintsugiGoldRule(
    modifier: Modifier = Modifier,
    width: Dp = 148.dp
) {
    Canvas(modifier = modifier.width(width).height(4.dp)) {
        val y = size.height / 2f
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, CobaltWash, CobaltMid, CobaltWash, Color.Transparent)
            ),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Hand-painted Chu Đậu cobalt lotus-hairline divider separating dialog headers and sections.
 */
@Composable
fun ChuDauLotusDivider(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, accent.copy(alpha = 0.36f))
                    )
                )
        )
        Canvas(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .size(width = 16.dp, height = 8.dp)
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val diamond = Path().apply {
                moveTo(cx, 0.5f)
                lineTo(cx + 5.dp.toPx(), cy)
                lineTo(cx, size.height - 0.5f)
                lineTo(cx - 5.dp.toPx(), cy)
                close()
            }
            drawPath(diamond, accent.copy(alpha = 0.55f))
            drawCircle(accent.copy(alpha = 0.40f), radius = 1.6.dp.toPx(), center = Offset(cx - 7.dp.toPx(), cy))
            drawCircle(accent.copy(alpha = 0.40f), radius = 1.6.dp.toPx(), center = Offset(cx + 7.dp.toPx(), cy))
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.36f), Color.Transparent)
                    )
                )
        )
    }
}

/**
 * Tactile Chu Đậu glazed medallion close button using the hand-painted calligraphic `×` brush stroke.
 */
@Composable
fun ChuDauDialogCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Đóng"
) {
    val isNight = FiveLinksTheme.colors.isNight
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (isNight) Color(0xFF2B241E) else MenTroTrauLight)
            .border(1.1.dp, accent.copy(alpha = 0.36f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        LineIconView(
            icon = LineIcon.Close,
            color = if (isNight) MenTroTrauLight else accent,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Unified 15th-century Chu Đậu Ceramic Plaque Dialog Frame shared by every dialog in the game:
 * - Warm Men Tro Trấu / Men Ngọc / Trà Đêm glaze surface with delicate Men Rạn tea-crackle
 * - Sculpted Vành Nâu Sô-cô-la outer kiln rim + inset Chỉ Lam Đôi hairline border
 * - 4-corner mirrored hand-painted Chu Đậu lotus-cloud filigree (`bg_corner_filigree`)
 * - Optional consistent calligraphic header + hand-painted close medallion + anchored footer
 */
@Composable
fun ChuDauDialogFrame(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    title: String? = null,
    showCloseButton: Boolean = true,
    maxWidth: Dp = 440.dp,
    maxHeight: Dp = 680.dp,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isNight = FiveLinksTheme.colors.isNight
    val accent = MaterialTheme.colorScheme.primary
    val outerShape = RoundedCornerShape(24.dp)
    val rimColor = VanhNauSoCoLa.copy(alpha = if (isNight) 0.72f else 0.58f)
    val innerBorder = accent.copy(alpha = if (isNight) 0.28f else 0.24f)
    val filigreeAlpha = if (isNight) 0.10f else 0.14f
    val filigreeTint = ColorFilter.tint(if (isNight) MenTroTrauLight else accent)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .shadow(
                        elevation = if (isNight) 16.dp else 20.dp,
                        shape = outerShape,
                        ambientColor = Color.Black.copy(alpha = 0.28f),
                        spotColor = Color.Black.copy(alpha = 0.34f)
                    )
                    .clip(outerShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.5.dp, rimColor, outerShape)
            ) {
                // Tea-rubbed Men Rạn glaze crackle + inset Chỉ Lam hairline ceramic frame
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawMenRanCrackle(alpha = if (isNight) 0.055f else 0.085f)
                    val inset = 6.dp.toPx()
                    drawRoundRect(
                        color = innerBorder,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(18.dp.toPx()),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }

                // 4-corner mirrored hand-painted Chu Đậu filigree ornaments
                val filigreePainter = painterResource(Res.drawable.bg_corner_filigree)
                val filigreeSize = 68.dp
                Image(
                    painter = filigreePainter,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = filigreeTint,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(filigreeSize)
                        .alpha(filigreeAlpha)
                )
                Image(
                    painter = filigreePainter,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = filigreeTint,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(filigreeSize)
                        .graphicsLayer { scaleX = -1f }
                        .alpha(filigreeAlpha)
                )
                Image(
                    painter = filigreePainter,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = filigreeTint,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .size(filigreeSize)
                        .graphicsLayer { scaleY = -1f }
                        .alpha(filigreeAlpha)
                )
                Image(
                    painter = filigreePainter,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = filigreeTint,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(filigreeSize)
                        .graphicsLayer { scaleX = -1f; scaleY = -1f }
                        .alpha(filigreeAlpha)
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    if (title != null || eyebrow != null || showCloseButton) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (eyebrow != null) {
                                    Text(
                                        text = eyebrow,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 2.2.sp,
                                        color = accent
                                    )
                                }
                                if (title != null) {
                                    Text(
                                        text = title,
                                        fontFamily = ChuDauCalligraphyFont,
                                        fontSize = 27.sp,
                                        lineHeight = 34.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (showCloseButton) {
                                ChuDauDialogCloseButton(onClick = onDismiss)
                            }
                        }
                        ChuDauLotusDivider(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 2.dp),
                            accent = accent
                        )
                    }

                    content()

                    if (footer != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 18.dp)
                        ) {
                            footer()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hiệu Đề Nghệ Nhân — Authentic carved vermilion square potter's chop stamped onto
 * finished Chu Đậu ceramic masterpieces (Victory screen & Hồ Sơ Nghệ Nhân).
 */
@Composable
fun ArtisanSealStamp(
    playerName: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val monogram = remember(playerName) {
        val parts = playerName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
            parts.size == 1 && parts.first().length >= 2 -> parts.first().take(2).uppercase()
            parts.size == 1 -> parts.first().uppercase()
            else -> "HM"
        }
    }
    val shape = RoundedCornerShape(size * 0.16f)
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = -6f }
            .clip(shape)
            .background(TamThaiSon.copy(alpha = 0.11f))
            .border(1.4.dp, TamThaiSon.copy(alpha = 0.86f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = 2.6.dp.toPx()
            drawRoundRect(
                color = TamThaiSon.copy(alpha = 0.56f),
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - inset * 2f, this.size.height - inset * 2f),
                cornerRadius = CornerRadius(inset, inset),
                style = Stroke(width = 0.75.dp.toPx())
            )
        }
        Text(
            text = monogram,
            fontFamily = ChuDauSerifFamily,
            fontSize = (size.value * 0.36f).sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp,
            color = TamThaiSon,
            maxLines = 1,
        )
    }
}
