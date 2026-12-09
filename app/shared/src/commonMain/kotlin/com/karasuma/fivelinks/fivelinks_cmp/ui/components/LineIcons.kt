package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.icon_brush_alert
import fivelinks_cmp.app.shared.generated.resources.icon_brush_arrow_right
import fivelinks_cmp.app.shared.generated.resources.icon_brush_bolt
import fivelinks_cmp.app.shared.generated.resources.icon_brush_chip
import fivelinks_cmp.app.shared.generated.resources.icon_brush_close
import fivelinks_cmp.app.shared.generated.resources.icon_brush_crack
import fivelinks_cmp.app.shared.generated.resources.icon_brush_haptic
import fivelinks_cmp.app.shared.generated.resources.icon_brush_help
import fivelinks_cmp.app.shared.generated.resources.icon_brush_kiln_flame
import fivelinks_cmp.app.shared.generated.resources.icon_brush_menu
import fivelinks_cmp.app.shared.generated.resources.icon_brush_moon
import fivelinks_cmp.app.shared.generated.resources.icon_brush_restart
import fivelinks_cmp.app.shared.generated.resources.icon_brush_sparkle
import fivelinks_cmp.app.shared.generated.resources.icon_brush_stillness
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

enum class LineIcon {
    ArrowRight,
    Restart,
    Menu,
    Help,
    Moon,
    Bolt,
    KilnFlame,
    Stillness,
    Haptic,
    Close,
    Crosshair,
    Sparkle,
    Star,
    Chip,
    Alert
}

private fun LineIcon.brushDrawable(): DrawableResource? = when (this) {
    LineIcon.ArrowRight -> Res.drawable.icon_brush_arrow_right
    LineIcon.Alert -> Res.drawable.icon_brush_alert
    LineIcon.Chip -> Res.drawable.icon_brush_chip
    LineIcon.Help -> Res.drawable.icon_brush_help
    LineIcon.Restart -> Res.drawable.icon_brush_restart
    LineIcon.Menu -> Res.drawable.icon_brush_menu
    LineIcon.Bolt -> Res.drawable.icon_brush_bolt
    LineIcon.KilnFlame -> Res.drawable.icon_brush_kiln_flame
    LineIcon.Stillness -> Res.drawable.icon_brush_stillness
    LineIcon.Haptic -> Res.drawable.icon_brush_haptic
    LineIcon.Close -> Res.drawable.icon_brush_close
    LineIcon.Sparkle, LineIcon.Star -> Res.drawable.icon_brush_sparkle
    LineIcon.Moon -> Res.drawable.icon_brush_moon
    LineIcon.Crosshair -> Res.drawable.icon_brush_crack
}

/**
 * Hand-painted Chu Đậu cobalt ink-brush UI icons (transparent watercolor PNGs)
 * with graceful Canvas fallbacks for micro utility marks (ArrowRight, Close, Chip, Alert).
 */
@Composable
fun LineIconView(
    icon: LineIcon,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 2f
) {
    val brushRes = icon.brushDrawable()
    if (brushRes != null) {
        // Keep authentic multi-tone cobalt watercolor when drawn in deep blue ink;
        // apply tint when rendered in light/white/cinnabar/celadon accent colors.
        val isNaturalCobalt = color.blue > color.red + 0.12f && color.luminance() < 0.35f
        Image(
            painter = painterResource(brushRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = if (isNaturalCobalt) null else ColorFilter.tint(color),
            modifier = modifier
        )
        return
    }

    Canvas(modifier = modifier) {
        val unit = size.minDimension / 24f
        translate((size.width - 24f * unit) / 2f, (size.height - 24f * unit) / 2f) {
            val stroke = Stroke(width = strokeWidth * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun p(x: Float, y: Float) = Offset(x * unit, y * unit)
            when (icon) {
                LineIcon.ArrowRight -> {
                    drawLine(color, p(4f, 12f), p(19.5f, 12f), stroke.width, StrokeCap.Round)
                    drawPath(polyline(unit, 13.5f to 6f, 19.5f to 12f, 13.5f to 18f), color, style = stroke)
                }
                LineIcon.Close -> {
                    drawLine(color, p(6.5f, 6.5f), p(17.5f, 17.5f), stroke.width, StrokeCap.Round)
                    drawLine(color, p(17.5f, 6.5f), p(6.5f, 17.5f), stroke.width, StrokeCap.Round)
                }
                LineIcon.Chip -> {
                    drawCircle(color, radius = 8.5f * unit, center = p(12f, 12f), style = stroke)
                    drawCircle(color, radius = 4f * unit, center = p(12f, 12f))
                }
                LineIcon.Alert -> {
                    drawLine(color, p(12f, 5f), p(12f, 13.5f), stroke.width * 1.2f, StrokeCap.Round)
                    drawCircle(color, radius = 1.6f * unit, center = p(12f, 18.5f))
                }
                else -> Unit
            }
        }
    }
}

private fun polyline(unit: Float, vararg points: Pair<Float, Float>) = Path().apply {
    points.forEachIndexed { index, (x, y) ->
        if (index == 0) moveTo(x * unit, y * unit) else lineTo(x * unit, y * unit)
    }
}
