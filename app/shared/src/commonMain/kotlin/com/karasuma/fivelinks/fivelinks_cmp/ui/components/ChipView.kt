package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.HoaBienGlow
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.VanhNauSoCoLa
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.chipHighlight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.chipShade
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.primaryColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

/**
 * Translucent polished jade / ruby-glass ceramic cabochon ("Ngọc Thấu Quang"):
 * - Team.BLUE: Ngọc Lam Lưu Ly (sapphire-cobalt translucent glaze)
 * - Team.RED: Ngọc Son Huyết (carnelian-cinnabar translucent glaze)
 * - Team.GREEN: Phỉ Thúy Men Ngọc (Lý–Trần jadeite celadon glaze)
 * When [isLockedSequence] is true ("Ngọc Đã Nung Chín"), a gentle internal caustic luster
 * distinguishes invulnerable 5-link stones at a glance.
 */
@Composable
fun ChipView(
    team: Team,
    modifier: Modifier = Modifier,
    isLastMove: Boolean = false,
    isLockedSequence: Boolean = false,
    isGlazed: Boolean = false,
    pulse: State<Float>? = null,
    animateIn: Boolean = true
) {
    val reduceMotion = LocalReduceMotion.current
    val shouldAnimate = animateIn && !reduceMotion
    val drop = remember { Animatable(if (shouldAnimate) 0f else 1f) }
    val inkBloom = remember { Animatable(if (shouldAnimate) 0f else 1f) }
    val glazeSweep = remember { Animatable(if (isGlazed && !reduceMotion) 0f else 1f) }

    LaunchedEffect(Unit) {
        if (shouldAnimate) {
            launch {
                drop.animateTo(1f, spring(dampingRatio = 0.64f, stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                inkBloom.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
            }
        }
    }

    LaunchedEffect(isGlazed, reduceMotion) {
        if (isGlazed && !reduceMotion) {
            glazeSweep.snapTo(0f)
            glazeSweep.animateTo(1f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
        } else {
            glazeSweep.snapTo(1f)
        }
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            val t = drop.value
            scaleX = 1.24f - 0.24f * t
            scaleY = 1.24f - 0.24f * t
            alpha = t.coerceIn(0f, 1f)
        }
    ) {
        val outer = size.minDimension / 2f
        val radius = outer * 0.81f
        val shimmer = if (reduceMotion) 0.65f else (pulse?.value ?: 0.65f).coerceIn(0f, 1f)

        // Subtle watercolor ink-bloom ring expanding gently around the newly placed ceramic stone
        val bloom = inkBloom.value
        if (shouldAnimate && bloom < 1f) {
            val bloomRadius = radius * (0.85f + 0.50f * bloom)
            val bloomAlpha = (1f - bloom) * 0.42f
            drawCircle(
                color = team.primaryColor().copy(alpha = bloomAlpha),
                radius = bloomRadius,
                center = center,
                style = Stroke(width = (3.5.dp.toPx() * (1f - bloom * 0.6f)).coerceAtLeast(1f))
            )
        }

        if (isLastMove) {
            drawCircle(
                color = team.primaryColor().copy(alpha = (pulse?.value ?: 0.85f).coerceIn(0.45f, 0.95f)),
                radius = outer - 0.9.dp.toPx(),
                center = center,
                style = Stroke(width = 1.7.dp.toPx())
            )
        }

        drawChip(
            team = team,
            center = center,
            radius = radius,
            lockedShimmer = if (isLockedSequence) shimmer else -1f
        )

        // Tráng Men Khóa: lustrous kiln-gold protective ring + 4 cardinal ceramic diamonds + fired-glaze diagonal sweep
        if (isGlazed) {
            val glazeGold = Color(0xFFE7B657)
            val ringR = radius * 0.98f
            val sweepT = glazeSweep.value
            if (sweepT < 1f) {
                val clipCircle = Path().apply {
                    addOval(Rect(center - Offset(radius, radius), Size(radius * 2f, radius * 2f)))
                }
                clipPath(clipCircle) {
                    val bandShift = (sweepT * 2.6f - 1.3f) * radius
                    val bandAlpha = sin(sweepT * PI.toFloat()).coerceIn(0f, 1f) * 0.78f
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = bandAlpha),
                                glazeGold.copy(alpha = bandAlpha * 0.72f),
                                Color.Transparent
                            ),
                            start = center + Offset(bandShift - radius * 0.55f, -radius),
                            end = center + Offset(bandShift + radius * 0.55f, radius)
                        ),
                        start = center + Offset(bandShift - radius * 0.45f, -radius * 1.1f),
                        end = center + Offset(bandShift + radius * 0.45f, radius * 1.1f),
                        strokeWidth = radius * 0.48f
                    )
                }
            }
            drawCircle(
                color = glazeGold.copy(alpha = 0.80f + 0.16f * shimmer),
                radius = ringR,
                center = center,
                style = Stroke(width = (radius * 0.14f).coerceAtLeast(1.4f))
            )
            drawCircle(
                color = MenTroTrauLight.copy(alpha = 0.62f + 0.14f * shimmer),
                radius = ringR * 0.87f,
                center = center,
                style = Stroke(width = (radius * 0.055f).coerceAtLeast(0.8f))
            )
            val studR = (radius * 0.11f).coerceAtLeast(1.3f)
            val offsets = listOf(
                Offset(0f, -ringR),
                Offset(ringR, 0f),
                Offset(0f, ringR),
                Offset(-ringR, 0f)
            )
            offsets.forEach { d ->
                drawCircle(color = glazeGold, radius = studR, center = center + d)
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = studR * 0.45f, center = center + d)
            }
        }
    }
}

private fun Team.jadeCausticGlow(): Color = when (this) {
    Team.BLUE -> Color(0xFFA8D8FF)   // Luminous sapphire-sky subsurface glow
    Team.RED -> Color(0xFFFFB8A2)    // Luminous coral-carnelian subsurface glow
    Team.GREEN -> Color(0xFFAAF0D4)  // Luminous jadeite-celadon subsurface glow
}

private fun Team.jadeMidTranslucent(): Color = when (this) {
    Team.BLUE -> Color(0xFF3E72C4)
    Team.RED -> Color(0xFFD04A3D)
    Team.GREEN -> Color(0xFF3E9C7E)
}

/**
 * Draws one translucent polished jade / gem-glaze ceramic stone ("Ngọc Thấu Quang") of [radius]
 * at [center]; shared with the shatter effect.
 * When [lockedShimmer] >= 0f, renders the luminous "Ngọc Đã Nung Chín" kiln-fired luster.
 */
internal fun DrawScope.drawChip(
    team: Team,
    center: Offset,
    radius: Float,
    alpha: Float = 1f,
    shadow: Boolean = true,
    lockedShimmer: Float = -1f
) {
    val base = team.primaryColor()
    val mid = team.jadeMidTranslucent()
    val highlight = team.chipHighlight()
    val shade = team.chipShade()
    val caustic = team.jadeCausticGlow()

    // 1. Grounded contact shadow + subtle transmitted colored caustic tint on the porcelain tile
    if (shadow) {
        drawCircle(
            color = Color(0xFF141210),
            radius = radius * 1.03f,
            center = center + Offset(0f, radius * 0.12f),
            alpha = 0.24f * alpha
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(caustic.copy(alpha = 0.34f * alpha), Color.Transparent),
                center = center + Offset(radius * 0.24f, radius * 0.28f),
                radius = radius * 0.92f
            ),
            radius = radius * 0.92f,
            center = center + Offset(radius * 0.24f, radius * 0.28f)
        )
    }

    // 2. Semi-translucent gemstone body: rich deep bezel transitioning into glowing translucent heart
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to highlight.copy(alpha = 0.84f * alpha),
                0.38f to mid.copy(alpha = 0.88f * alpha),
                0.76f to base.copy(alpha = 0.93f * alpha),
                1.0f to shade.copy(alpha = 0.97f * alpha)
            ),
            center = center + Offset(-radius * 0.26f, -radius * 0.28f),
            radius = radius * 1.38f
        ),
        radius = radius,
        center = center
    )

    // 3. Signature Ngọc Thấu Quang subsurface caustic glow inside the bottom-right rim
    //    (light entering top-left refracts through the translucent jade and illuminates the opposite edge!)
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to caustic.copy(alpha = 0.68f * alpha),
                0.55f to caustic.copy(alpha = 0.24f * alpha),
                1.0f to Color.Transparent
            ),
            center = center + Offset(radius * 0.32f, radius * 0.34f),
            radius = radius * 0.72f
        ),
        radius = radius * 0.92f,
        center = center
    )

    // 4. Delicate luminous core veil (cloudy jade depth)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                MenTroTrauLight.copy(alpha = 0.28f * alpha),
                Color.Transparent
            ),
            center = center + Offset(-radius * 0.08f, -radius * 0.06f),
            radius = radius * 0.68f
        ),
        radius = radius * 0.68f,
        center = center
    )

    // 5. Crisp pooled-glaze dark outer bezel
    drawCircle(
        color = shade,
        radius = radius,
        center = center,
        alpha = 0.66f * alpha,
        style = Stroke(width = (radius * 0.085f).coerceAtLeast(0.85f))
    )

    // 6. Subtle internal translucent inner ring (brighter & softly pulsing when locked in a 5-link sequence!)
    val isLocked = lockedShimmer >= 0f
    drawCircle(
        color = if (isLocked) caustic else MenTroTrauLight,
        radius = radius * 0.70f,
        center = center,
        alpha = (if (isLocked) 0.42f + 0.34f * lockedShimmer else 0.26f) * alpha,
        style = Stroke(width = (radius * (if (isLocked) 0.09f else 0.055f)).coerceAtLeast(0.85f))
    )
    if (isLocked) {
        // "Ngọc Đã Nung Chín" diagonal translucent kiln-luster gleam across the locked jade stone
        val gleamOffset = (lockedShimmer - 0.5f) * radius * 0.45f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.34f + 0.24f * lockedShimmer) * alpha),
                    caustic.copy(alpha = 0.16f * alpha),
                    Color.Transparent
                ),
                center = center + Offset(gleamOffset, -gleamOffset * 0.7f),
                radius = radius * 0.75f
            ),
            radius = radius * 0.90f,
            center = center
        )
    }

    // 7. Glossy liquid-glass specular crescent + secondary kiln catchlight
    val arcRadius = radius * 0.64f
    drawArc(
        color = Color.White,
        startAngle = 204f,
        sweepAngle = 62f,
        useCenter = false,
        topLeft = center - Offset(arcRadius, arcRadius),
        size = Size(arcRadius * 2f, arcRadius * 2f),
        alpha = 0.76f * alpha,
        style = Stroke(width = (radius * 0.13f).coerceAtLeast(1.1f), cap = StrokeCap.Round)
    )
    // Secondary crisp lower-right caustic rim glint
    val rimR = radius * 0.76f
    drawArc(
        color = caustic,
        startAngle = 28f,
        sweepAngle = 52f,
        useCenter = false,
        topLeft = center - Offset(rimR, rimR),
        size = Size(rimR * 2f, rimR * 2f),
        alpha = 0.62f * alpha,
        style = Stroke(width = (radius * 0.08f).coerceAtLeast(0.9f), cap = StrokeCap.Round)
    )
    drawCircle(
        color = Color.White,
        radius = (radius * 0.085f).coerceAtLeast(1.05f),
        center = center + Offset(-radius * 0.34f, -radius * 0.38f),
        alpha = 0.85f * alpha
    )
}

/** Share of the shatter spent cracking before the ceramic stone breaks apart. */
internal const val ShatterCrackPhase = 0.3f

/** Authentic deep cobalt & warm kiln-ember crack line (Rạn Men / Hỏa Biến). */
private val CrackInk = CobaltInkDeep
private val CrackEmber = HoaBienGlow

/**
 * A ceramic stone fractured by Rạn Men or Hỏa Biến over [progress] (0..1):
 * dark cobalt ink cracks race outward while it trembles, then six ceramic shards fly apart.
 */
internal fun DrawScope.drawShatteringChip(
    team: Team,
    center: Offset,
    radius: Float,
    progress: Float,
    seed: Int
) {
    if (progress >= 1f) return
    val random = Random(seed)
    val cuts = List(6) { i -> i * 60f + random.nextFloat() * 26f - 13f }
    val shards = List(6) { Pair(0.8f + random.nextFloat() * 0.45f, random.nextFloat() * 2f - 1f) }

    if (progress < ShatterCrackPhase) {
        val grow = progress / ShatterCrackPhase
        val tremble = Offset(sin(progress * 240f) * radius * 0.06f * (0.3f + 0.7f * grow), 0f)
        drawChip(team, center + tremble, radius)
        cuts.forEachIndexed { i, angle ->
            val crack = crackPath(center + tremble, radius, angle, grow, Random(seed * 7 + i))
            fun stroke(width: Float) = Stroke(width = radius * width, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(crack, CrackEmber, alpha = 0.35f, style = stroke(0.20f))
            drawPath(crack, CrackInk, alpha = 0.90f, style = stroke(0.095f))
            drawPath(crack, MenTroTrauLight, alpha = 0.75f, style = stroke(0.03f))
        }
        return
    }

    val t = (progress - ShatterCrackPhase) / (1f - ShatterCrackPhase)
    val eased = FastOutSlowInEasing.transform(t)
    val fade = 1f - ((t - 0.45f) / 0.55f).coerceIn(0f, 1f)

    drawCircle(VanhNauSoCoLa, radius * 0.92f, center, alpha = 0.24f * (1f - eased))

    cuts.forEachIndexed { i, start ->
        val end = if (i == cuts.lastIndex) cuts[0] + 360f else cuts[i + 1]
        val mid = (start + end) / 2f * (PI.toFloat() / 180f)
        val dir = Offset(cos(mid), sin(mid))
        val (speed, spin) = shards[i]
        val fly = dir * (radius * (0.15f + 1.5f * eased * speed))
        val fall = Offset(0f, radius * 1.6f * t * t)
        val wedge = Path().apply {
            moveTo(center.x, center.y)
            arcTo(Rect(center, radius * 1.01f), start, end - start, false)
            close()
        }
        withTransform({
            translate(fly.x + fall.x, fly.y + fall.y)
            rotate(spin * 150f * eased, pivot = center + dir * (radius * 0.55f))
        }) {
            clipPath(wedge) { drawChip(team, center, radius, alpha = fade, shadow = false) }
            drawPath(wedge, VanhNauSoCoLa, alpha = 0.52f * fade, style = Stroke(width = radius * 0.05f))
        }
    }
}

private fun crackPath(center: Offset, radius: Float, angle: Float, grow: Float, random: Random): Path {
    val path = Path()
    val steps = 4
    for (step in 0..steps) {
        val f = 0.12f + (1f - 0.12f) * step / steps
        if (f > 0.12f + (1f - 0.12f) * grow) break
        val a = (angle + if (step == 0) 0f else random.nextFloat() * 16f - 8f) * (PI.toFloat() / 180f)
        val point = center + Offset(cos(a), sin(a)) * (radius * f)
        if (step == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    return path
}
