package com.karasuma.fivelinks.fivelinks_cmp.ui.theme

import androidx.compose.ui.graphics.Color
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team

// =============================================================================
// Five Links — 15th-Century Vietnamese Chu Đậu & Bát Tràng Ceramic Palette
// (Men Tro Trấu · Bút Pháp Lam Dưới Men · Vành Nâu Sô-cô-la · Gốm Tam Thái)
// =============================================================================

// Underglaze Cobalt Wash Scale (Bút Pháp Lam Đậm – Nhạt)
val CobaltInkDeep = Color(0xFF153161)
val CobaltMid = Color(0xFF245299)
val CobaltWash = Color(0xFF5F84B8)
val CobaltMist = Color(0xFFB8CBE3)
val CobaltSpecular = Color(0xFF6994D1)

// Tam Thái Second-Fire Mineral Overglaze (Oxit Sắt Son & Oxit Đồng Lục)
val TamThaiSon = Color(0xFFA83828)
val TamThaiSonLight = Color(0xFFD46652)
val TamThaiSonDeep = Color(0xFF6D1D12)

val TamThaiLuc = Color(0xFF2F6D59)
val TamThaiLucLight = Color(0xFF66A38E)
val TamThaiLucDeep = Color(0xFF164032)

// Rice-Husk Ash Glaze (Men Tro Trấu), Tea-Rubbed Crackle (Men Rạn) & Iron-Brown Kiln Lip
val MenTroTrauLight = Color(0xFFF4F5F0)
val MenTroTrauBase = Color(0xFFEAECE6)
val MenTroTrauEdge = Color(0xFFDCE0D8)
val VanhNauSoCoLa = Color(0xFF7B5C47)
val MenRanTeaInk = Color(0xFF786D5F)
val HoaBienEmber = Color(0xFFC45132)
val HoaBienGlow = Color(0xFFE8A47C)
val PureWhite = Color(0xFFFFFFFF)

// Backwards-compatible semantic porcelain aliases (zero synthetic gold)
val PorcelainCobalt = CobaltMid
val PorcelainCobaltDeep = CobaltInkDeep
val PorcelainCobaltLight = CobaltSpecular
val PorcelainCinnabar = TamThaiSon
val PorcelainCinnabarDeep = TamThaiSonDeep
val PorcelainCinnabarLight = TamThaiSonLight
val PorcelainJade = TamThaiLuc
val PorcelainJadeLight = TamThaiLucLight
val PorcelainJadeDeep = TamThaiLucDeep
val PorcelainIvory = MenTroTrauLight
val PorcelainIvoryWarm = MenTroTrauBase
val PorcelainRim = Color(0xFFCBD2CE)
val MenRanCrackle = MenRanTeaInk
val KintsugiGold = VanhNauSoCoLa
val KintsugiGoldGlow = HoaBienGlow

val BrandRed = TamThaiSon
val BrandRedDeep = TamThaiSonDeep
val BrandDark = CobaltInkDeep

// Day theme — Men Tro Trấu Chu Đậu (Luminous Rice-Husk Ash Glaze)
val BackgroundLight = MenTroTrauBase
val SurfaceLight = MenTroTrauLight
val SurfaceLightElevated = MenTroTrauEdge
val BorderLight = Color(0xFFC7CEC9)
val TextMutedLight = Color(0xFF536580)

// Night theme — Phòng Trà Gỗ Gụ & Men Đêm
val BackgroundNight = Color(0xFF1A1512)
val SurfaceNight = Color(0xFF241D18)
val SurfaceNightElevated = Color(0xFF302721)
val BorderNight = Color(0xFF4D3D32)
val TextOnNight = MenTroTrauLight
val TextMutedNight = Color(0xFFAFA59B)

// Celadon theme — Men Ngọc Lý–Trần (12th–14th Century Vietnamese Jade Celadon Glaze)
val CeladonLight = Color(0xFFEDF3EE)
val CeladonBase = Color(0xFFDDE7E0)
val CeladonEdge = Color(0xFFCBD9D0)
val CeladonInkDeep = Color(0xFF173D34)
val CeladonMid = Color(0xFF2B6756)
val CeladonWash = Color(0xFF5D8E7E)
val CeladonRim = Color(0xFFB3C5BA)
val TextMutedCeladon = Color(0xFF496A60)

// Porcelain tile card stock: luminous Men Tro Trấu on both warm (Son) & cool (Lam) suits
val CardBgRed = MenTroTrauLight
val CardBgBlack = MenTroTrauLight
val CardContentWhite = PureWhite

// Kiln fire (Hỏa Biến) & iron-rim accent (replaces synthetic gold)
val GoldAccent = HoaBienEmber
val GoldGlow = HoaBienGlow

// Teams — Hoa Lam vs Tam Thái Son vs Tam Thái Lục
val TeamBlue = CobaltMid
val TeamRed = TamThaiSon
val TeamGreen = TamThaiLuc

fun Team.primaryColor(): Color = when (this) {
    Team.BLUE -> TeamBlue
    Team.RED -> TeamRed
    Team.GREEN -> TeamGreen
}

/** Top-left specular glaze highlight of the domed ceramic stone. */
fun Team.chipHighlight(): Color = when (this) {
    Team.BLUE -> CobaltSpecular
    Team.RED -> TamThaiSonLight
    Team.GREEN -> TamThaiLucLight
}

/** Bottom-right pooled glaze shade of the domed ceramic stone. */
fun Team.chipShade(): Color = when (this) {
    Team.BLUE -> CobaltInkDeep
    Team.RED -> TamThaiSonDeep
    Team.GREEN -> TamThaiLucDeep
}
