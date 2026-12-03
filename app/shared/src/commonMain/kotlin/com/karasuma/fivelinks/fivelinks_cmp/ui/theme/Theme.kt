package com.karasuma.fivelinks.fivelinks_cmp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = CobaltMid,
    onPrimary = MenTroTrauLight,
    primaryContainer = CobaltMist.copy(alpha = 0.32f),
    onPrimaryContainer = CobaltInkDeep,
    secondary = TamThaiSon,
    onSecondary = MenTroTrauLight,
    tertiary = TamThaiLuc,
    onTertiary = MenTroTrauLight,
    background = BackgroundLight,
    onBackground = CobaltInkDeep,
    surface = SurfaceLight,
    onSurface = CobaltInkDeep,
    surfaceVariant = SurfaceLightElevated,
    onSurfaceVariant = TextMutedLight,
    surfaceTint = Color.Transparent,
    inverseSurface = CobaltInkDeep,
    inverseOnSurface = MenTroTrauLight,
    outline = BorderLight,
    outlineVariant = Color(0xFFD5DCD7),
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = MenTroTrauLight,
    surfaceContainer = MenTroTrauBase,
    surfaceContainerHigh = SurfaceLightElevated,
    surfaceContainerHighest = Color(0xFFD0D6D0),
    error = TamThaiSon,
    onError = MenTroTrauLight
)

private val NightColorScheme = darkColorScheme(
    primary = CobaltSpecular,
    onPrimary = MenTroTrauLight,
    primaryContainer = CobaltMid.copy(alpha = 0.30f),
    onPrimaryContainer = CobaltMist,
    secondary = TamThaiSonLight,
    onSecondary = BackgroundNight,
    tertiary = TamThaiLucLight,
    onTertiary = BackgroundNight,
    background = BackgroundNight,
    onBackground = TextOnNight,
    surface = SurfaceNight,
    onSurface = TextOnNight,
    surfaceVariant = SurfaceNightElevated,
    onSurfaceVariant = TextMutedNight,
    surfaceTint = Color.Transparent,
    inverseSurface = MenTroTrauLight,
    inverseOnSurface = CobaltInkDeep,
    outline = BorderNight,
    outlineVariant = Color(0xFF3A2E26),
    surfaceContainerLowest = Color(0xFF130F0C),
    surfaceContainerLow = Color(0xFF1F1814),
    surfaceContainer = SurfaceNight,
    surfaceContainerHigh = SurfaceNightElevated,
    surfaceContainerHighest = Color(0xFF3E322A),
    error = TamThaiSonLight,
    onError = BackgroundNight
)

enum class GlazeTheme(val label: String) {
    HOA_LAM("Hoa Lam"),
    MEN_NGOC("Men Ngọc"),
    TRA_DEM("Trà Đêm");

    val isNight: Boolean get() = this == TRA_DEM
    val isCeladon: Boolean get() = this == MEN_NGOC
}

private val CeladonColorScheme = lightColorScheme(
    primary = CeladonMid,
    onPrimary = CeladonLight,
    primaryContainer = CeladonWash.copy(alpha = 0.24f),
    onPrimaryContainer = CeladonInkDeep,
    secondary = TamThaiSon,
    onSecondary = MenTroTrauLight,
    tertiary = CobaltMid,
    onTertiary = MenTroTrauLight,
    background = CeladonBase,
    onBackground = CeladonInkDeep,
    surface = CeladonLight,
    onSurface = CeladonInkDeep,
    surfaceVariant = CeladonEdge,
    onSurfaceVariant = TextMutedCeladon,
    surfaceTint = Color.Transparent,
    inverseSurface = CeladonInkDeep,
    inverseOnSurface = CeladonLight,
    outline = CeladonRim,
    outlineVariant = Color(0xFFC2D3C8),
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = CeladonLight,
    surfaceContainer = CeladonBase,
    surfaceContainerHigh = CeladonEdge,
    surfaceContainerHighest = Color(0xFFBDCEC3),
    error = TamThaiSon,
    onError = MenTroTrauLight
)

/** Game-specific Chu Đậu / Lý–Trần ceramic & tea-table tokens that have no Material 3 slot. */
@Immutable
data class FiveLinksColors(
    val glazeTheme: GlazeTheme,
    val isNight: Boolean,
    val boardFrame: Color,
    val boardHairline: Color,
    val kilnLip: Color,
    val cellScrim: Color,
    val cornerCell: Color,
    val cardEdge: Color,
    val goldAccent: Color,
    val trayWoodTop: Color,
    val trayWoodBottom: Color,
    val filigreeTint: Color,
)

private val LightGameColors = FiveLinksColors(
    glazeTheme = GlazeTheme.HOA_LAM,
    isNight = false,
    boardFrame = MenTroTrauLight,
    boardHairline = CobaltMid.copy(alpha = 0.48f),
    kilnLip = VanhNauSoCoLa,
    cellScrim = MenTroTrauBase.copy(alpha = 0.56f),
    cornerCell = Color(0xFFE9EDE8),
    cardEdge = Color(0xFFCBD4D1),
    goldAccent = VanhNauSoCoLa,
    trayWoodTop = Color(0xFF8C6B53),
    trayWoodBottom = Color(0xFF5D4332),
    filigreeTint = CobaltMid,
)

private val CeladonGameColors = FiveLinksColors(
    glazeTheme = GlazeTheme.MEN_NGOC,
    isNight = false,
    boardFrame = CeladonLight,
    boardHairline = CeladonMid.copy(alpha = 0.50f),
    kilnLip = VanhNauSoCoLa,
    cellScrim = CeladonBase.copy(alpha = 0.56f),
    cornerCell = Color(0xFFDFEBE3),
    cardEdge = CeladonRim,
    goldAccent = VanhNauSoCoLa,
    trayWoodTop = Color(0xFF6B5A49),
    trayWoodBottom = Color(0xFF45382C),
    filigreeTint = CeladonMid,
)

private val NightGameColors = FiveLinksColors(
    glazeTheme = GlazeTheme.TRA_DEM,
    isNight = true,
    boardFrame = MenTroTrauLight,
    boardHairline = CobaltMid.copy(alpha = 0.56f),
    kilnLip = VanhNauSoCoLa,
    cellScrim = BackgroundNight.copy(alpha = 0.54f),
    cornerCell = Color(0xFFE9EDE8),
    cardEdge = Color(0xFFCBD4D1),
    goldAccent = VanhNauSoCoLa,
    trayWoodTop = Color(0xFF4A372B),
    trayWoodBottom = Color(0xFF261B14),
    filigreeTint = CobaltMist,
)

private val LocalFiveLinksColors = staticCompositionLocalOf { LightGameColors }

object FiveLinksTheme {
    val colors: FiveLinksColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFiveLinksColors.current
}

@Composable
fun FiveLinksTheme(
    darkTheme: Boolean = false,
    glazeTheme: GlazeTheme = if (darkTheme) GlazeTheme.TRA_DEM else GlazeTheme.HOA_LAM,
    content: @Composable () -> Unit
) {
    val calligraphy = chuDauCalligraphyFontFamily()
    val scheme = when (glazeTheme) {
        GlazeTheme.HOA_LAM -> LightColorScheme
        GlazeTheme.MEN_NGOC -> CeladonColorScheme
        GlazeTheme.TRA_DEM -> NightColorScheme
    }
    val gameColors = when (glazeTheme) {
        GlazeTheme.HOA_LAM -> LightGameColors
        GlazeTheme.MEN_NGOC -> CeladonGameColors
        GlazeTheme.TRA_DEM -> NightGameColors
    }
    CompositionLocalProvider(
        LocalFiveLinksColors provides gameColors,
        LocalChuDauDisplayFont provides calligraphy
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = fiveLinksTypography(display = calligraphy),
            content = content
        )
    }
}
