package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.Rank
import com.karasuma.fivelinks.fivelinks_cmp.domain.Suit
import com.karasuma.fivelinks.fivelinks_cmp.domain.isJack
import com.karasuma.fivelinks.fivelinks_cmp.domain.isTwoEyedJack
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.suit_hoa_cuc
import fivelinks_cmp.app.shared.generated.resources.suit_hoa_mai
import fivelinks_cmp.app.shared.generated.resources.suit_la_truc
import fivelinks_cmp.app.shared.generated.resources.suit_tan_tung
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

fun Suit.symbol(): String = when (this) {
    Suit.HEARTS -> "✿"
    Suit.DIAMONDS -> "❂"
    Suit.SPADES -> "🎋"
    Suit.CLUBS -> "🌲"
}

/** Vietnamese Tứ Quý ceramic suit name (1-to-1 with core Suit). */
fun Suit.tuQuyName(): String = when (this) {
    Suit.HEARTS -> "Hoa Mai"
    Suit.DIAMONDS -> "Hoa Cúc"
    Suit.SPADES -> "Lá Trúc"
    Suit.CLUBS -> "Tán Tùng"
}

fun Suit.tuQuyDrawable(): DrawableResource = when (this) {
    Suit.HEARTS -> Res.drawable.suit_hoa_mai
    Suit.DIAMONDS -> Res.drawable.suit_hoa_cuc
    Suit.SPADES -> Res.drawable.suit_la_truc
    Suit.CLUBS -> Res.drawable.suit_tan_tung
}

fun Suit.isRed(): Boolean = this == Suit.HEARTS || this == Suit.DIAMONDS

/** Luminous Men Tro Trấu rice-husk ash glaze stock shared by all porcelain tiles. */
fun Suit.cardBackground(): Color = MenTroTrauLight

/** Authentic mineral pigment: Tam Thái Son (oxit sắt) for Mai/Cúc, Hoa Lam (côban) for Trúc/Tùng. */
fun Suit.color(): Color = if (isRed()) TamThaiSon else CobaltMid

/**
 * Hoàng Triều Chu Đậu porcelain rank label:
 * 2–10, P (Phượng / Queen), L (Long / King), Ấ (Ấn / Ace), J (Power Tile).
 * The two power tile roles share the rank between 10 and Phượng.
 */
fun Rank.shortName(): String = when (this) {
    Rank.ACE -> "Ấ"
    Rank.TWO -> "2"
    Rank.THREE -> "3"
    Rank.FOUR -> "4"
    Rank.FIVE -> "5"
    Rank.SIX -> "6"
    Rank.SEVEN -> "7"
    Rank.EIGHT -> "8"
    Rank.NINE -> "9"
    Rank.TEN -> "10"
    Rank.JACK -> "J"
    Rank.QUEEN -> "P"
    Rank.KING -> "L"
}

fun Rank.porcelainName(): String = when (this) {
    Rank.ACE -> "Ấn"
    Rank.QUEEN -> "Phượng"
    Rank.KING -> "Long"
    Rank.JACK -> "Quyền năng"
    else -> shortName()
}

fun Rank.isRoyalChuDau(): Boolean = this == Rank.QUEEN || this == Rank.KING || this == Rank.ACE

internal fun Card.porcelainLabel(): String {
    val name = when {
        isTwoEyedJack() -> "Phóng Bút"
        isJack() -> "Rạn Men"
        else -> rank.porcelainName()
    }
    return "$name ${suit.tuQuyName()}"
}

/**
 * Renders the genuine hand-painted 15th-century Vietnamese Chu Đậu ink-wash Tứ Quý
 * botanical emblem (`suit_hoa_mai`, `suit_hoa_cuc`, `suit_la_truc`, `suit_tan_tung`)
 * extracted with silky watercolor alpha transparency.
 */
@Composable
fun SuitVector(
    suit: Suit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") color: Color = suit.color()
) {
    Image(
        painter = painterResource(suit.tuQuyDrawable()),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

@Composable
fun SuitText(
    suit: Suit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 14.sp
) {
    Text(
        text = suit.tuQuyName(),
        color = suit.color(),
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}
