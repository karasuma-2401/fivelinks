package com.karasuma.hoamen.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.karasuma.hoamen.ui.theme.CobaltMid
import hoamen_cmp.app.shared.generated.resources.Res
import hoamen_cmp.app.shared.generated.resources.corner_cuc_lam
import org.jetbrains.compose.resources.painterResource

/**
 * Hand-painted Chu Đậu cobalt floral rosette (`Hoa Cúc Tâm`) for the 4 free corner tiles.
 */
@Composable
fun CornerStarVector(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") color: Color = CobaltMid
) {
    Image(
        painter = painterResource(Res.drawable.corner_cuc_lam),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}
