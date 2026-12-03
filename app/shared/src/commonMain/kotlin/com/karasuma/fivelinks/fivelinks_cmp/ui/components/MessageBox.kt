package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMist
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSonLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.VanhNauSoCoLa
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.bg_corner_filigree
import org.jetbrains.compose.resources.painterResource

/**
 * Chu Đậu Porcelain confirmation plaque: Men Tro Trấu card framed with Vành Nâu Sô-cô-la,
 * calligraphic title, and two cobalt / cinnabar ceramic actions split by a Chỉ Lam hairline.
 */
@Composable
fun MessageBox(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = "Hủy",
    destructive: Boolean = true
) {
    val isNight = FiveLinksTheme.colors.isNight
    val container = MaterialTheme.colorScheme.surface
    val titleColor = MaterialTheme.colorScheme.onSurface
    val bodyColor = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = if (isNight) VanhNauSoCoLa.copy(alpha = 0.45f) else CobaltMid.copy(alpha = 0.25f)
    val rimColor = VanhNauSoCoLa.copy(alpha = if (isNight) 0.65f else 0.55f)
    val primaryActionColor = if (isNight) CobaltMist else CobaltMid
    val destructiveColor = if (isNight) TamThaiSonLight else TamThaiSon
    val shape = RoundedCornerShape(20.dp)

    Dialog(onDismissRequest = onDismiss) {
        val appear = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            appear.animateTo(1f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
        }

        val accent = MaterialTheme.colorScheme.primary
        val filigreeTint = ColorFilter.tint(if (isNight) MenTroTrauLight else accent)
        val filigreeAlpha = if (isNight) 0.10f else 0.14f

        Box(
            modifier = Modifier
                .width(304.dp)
                .graphicsLayer {
                    val t = appear.value
                    alpha = t
                    scaleX = 1.06f - 0.06f * t
                    scaleY = 1.06f - 0.06f * t
                }
                .shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = 0.28f))
                .clip(shape)
                .background(container)
                .border(1.5.dp, rimColor, shape)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawMenRanCrackle(alpha = if (isNight) 0.055f else 0.085f)
                val inset = 5.dp.toPx()
                drawRoundRect(
                    color = accent.copy(alpha = if (isNight) 0.25f else 0.22f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(15.dp.toPx()),
                    style = Stroke(width = 0.85.dp.toPx())
                )
            }
            val filigree = painterResource(Res.drawable.bg_corner_filigree)
            Image(
                painter = filigree,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = filigreeTint,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .size(44.dp)
                    .alpha(filigreeAlpha)
            )
            Image(
                painter = filigree,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = filigreeTint,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(44.dp)
                    .graphicsLayer { scaleX = -1f }
                    .alpha(filigreeAlpha)
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        fontFamily = ChuDauCalligraphyFont,
                        fontSize = 24.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.Normal,
                        color = titleColor,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = message,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = bodyColor,
                        textAlign = TextAlign.Center
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(hairline)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    AlertAction(
                        text = dismissText,
                        color = primaryActionColor,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(hairline)
                    )
                    AlertAction(
                        text = confirmText,
                        color = if (destructive) destructiveColor else primaryActionColor,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertAction(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressedTint = if (FiveLinksTheme.colors.isNight) Color.White.copy(alpha = 0.08f) else CobaltMid.copy(alpha = 0.07f)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(if (pressed) pressedTint else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1
        )
    }
}
