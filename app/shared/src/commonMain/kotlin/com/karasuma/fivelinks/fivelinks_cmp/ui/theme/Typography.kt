package com.karasuma.fivelinks.fivelinks_cmp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.montserrat
import fivelinks_cmp.app.shared.generated.resources.thu_phap_giao_long
import org.jetbrains.compose.resources.Font

/**
 * Crisp classical Serif family (Noto Serif on Android, Georgia/Serif on Desktop & Web)
 * reserved for legible small board tile ranks (`1..10, H, V`) and compact ceramic labels.
 */
val ChuDauSerifFamily: FontFamily = FontFamily.Serif

/**
 * Backwards-compatible static alias; prefer [ChuDauCalligraphyFont] inside Composables
 * to render the bundled Vietnamese brush calligraphy typeface (`Thư Pháp Giao Long`).
 */
val ChuDauDisplayFamily: FontFamily = ChuDauSerifFamily

val LocalChuDauDisplayFont = staticCompositionLocalOf<FontFamily> { ChuDauSerifFamily }

/**
 * Authentic Vietnamese calligraphic brushstroke family (`Fz Thư Pháp Giao Long`)
 * used for Hero titles (`Five Links`), Bổ Ô cartouche buttons, screen headers,
 * and ceremonial moments (`Hỏa Biến`, `Chiến Thắng`).
 *
 * Note: Avoid `·`, `–`, `—`, `…` inside calligraphy strings (use `-` or `...` instead).
 */
val ChuDauCalligraphyFont: FontFamily
    @Composable
    @ReadOnlyComposable
    get() = LocalChuDauDisplayFont.current

@Composable
fun chuDauCalligraphyFontFamily(): FontFamily {
    val regular = Font(Res.font.thu_phap_giao_long, FontWeight.Normal)
    val medium = Font(Res.font.thu_phap_giao_long, FontWeight.Medium)
    val semiBold = Font(Res.font.thu_phap_giao_long, FontWeight.SemiBold)
    val bold = Font(Res.font.thu_phap_giao_long, FontWeight.Bold)
    val extraBold = Font(Res.font.thu_phap_giao_long, FontWeight.ExtraBold)
    val black = Font(Res.font.thu_phap_giao_long, FontWeight.Black)
    return remember(regular, medium, semiBold, bold, extraBold, black) {
        FontFamily(regular, medium, semiBold, bold, extraBold, black)
    }
}

@Composable
fun montserratFontFamily(): FontFamily {
    val light = Font(Res.font.montserrat, FontWeight.Light)
    val regular = Font(Res.font.montserrat, FontWeight.Normal)
    val medium = Font(Res.font.montserrat, FontWeight.Medium)
    val semiBold = Font(Res.font.montserrat, FontWeight.SemiBold)
    val bold = Font(Res.font.montserrat, FontWeight.Bold)
    val extraBold = Font(Res.font.montserrat, FontWeight.ExtraBold)
    val black = Font(Res.font.montserrat, FontWeight.Black)
    return remember(light, regular, medium, semiBold, bold, extraBold, black) {
        FontFamily(light, regular, medium, semiBold, bold, extraBold, black)
    }
}

@Composable
fun fiveLinksTypography(display: FontFamily = chuDauCalligraphyFontFamily()): Typography {
    val sans = montserratFontFamily()
    return remember(sans, display) {
        fun style(family: FontFamily, weight: FontWeight, size: Int, lineHeight: TextUnit, letterSpacing: Double) = TextStyle(
            fontFamily = family,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = lineHeight,
            letterSpacing = letterSpacing.sp
        )
        Typography(
            displayLarge = style(display, FontWeight.Bold, 50, 58.sp, 0.5),
            displayMedium = style(display, FontWeight.Bold, 42, 50.sp, 0.4),
            displaySmall = style(display, FontWeight.Bold, 36, 44.sp, 0.4),
            headlineLarge = style(display, FontWeight.Bold, 30, 38.sp, 0.3),
            headlineMedium = style(display, FontWeight.Bold, 25, 32.sp, 0.25),
            headlineSmall = style(display, FontWeight.Bold, 22, 29.sp, 0.2),
            titleLarge = style(display, FontWeight.Bold, 21, 27.sp, 0.2),
            titleMedium = style(sans, FontWeight.SemiBold, 15, 21.sp, 0.15),
            titleSmall = style(sans, FontWeight.SemiBold, 13, 18.sp, 0.1),
            // Default style for bare Text(): leave lineHeight unspecified so one-off font sizes never clip.
            bodyLarge = style(sans, FontWeight.Normal, 15, TextUnit.Unspecified, 0.15),
            bodyMedium = style(sans, FontWeight.Normal, 13, 19.sp, 0.15),
            bodySmall = style(sans, FontWeight.Normal, 11, 16.sp, 0.2),
            labelLarge = style(sans, FontWeight.Bold, 13, 17.sp, 0.8),
            labelMedium = style(sans, FontWeight.Bold, 11, 15.sp, 0.8),
            labelSmall = style(sans, FontWeight.SemiBold, 9, 13.sp, 0.5)
        )
    }
}
