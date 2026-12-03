package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.corner_cuc_lam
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
