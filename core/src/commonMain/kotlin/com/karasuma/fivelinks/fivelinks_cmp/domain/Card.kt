package com.karasuma.fivelinks.fivelinks_cmp.domain

import kotlinx.serialization.Serializable

@Serializable
enum class Suit(val symbol: String, val code: String) {
    CLUBS("♣", "C"),
    DIAMONDS("♦", "D"),
    HEARTS("♥", "H"),
    SPADES("♠", "S")
}

fun Suit.vietnameseName(): String = when (this) {
    Suit.CLUBS -> "chuồn"
    Suit.DIAMONDS -> "rô"
    Suit.HEARTS -> "cơ"
    Suit.SPADES -> "bích"
}

@Serializable
enum class Rank(val short: String, val value: Int) {
    TWO("2", 2),
    THREE("3", 3),
    FOUR("4", 4),
    FIVE("5", 5),
    SIX("6", 6),
    SEVEN("7", 7),
    EIGHT("8", 8),
    NINE("9", 9),
    TEN("10", 10),
    JACK("J", 11),
    QUEEN("Q", 12),
    KING("K", 13),
    ACE("A", 14)
}

fun Rank.vietnameseName(): String = when (this) {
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
    Rank.QUEEN -> "Q"
    Rank.KING -> "K"
    Rank.ACE -> "A"
}

fun Rank.isTamQuy(): Boolean = this == Rank.ACE || this == Rank.QUEEN || this == Rank.KING

@Serializable
data class Card(val suit: Suit, val rank: Rank) {
    override fun toString(): String {
        return "${rank.short}${suit.symbol}"
    }
    val code: String get() = "${rank.short}${suit.code}"
}

object Cards {
    val nonJackCards = buildList {
        Suit.entries.forEach { suit ->
            Rank.entries.forEach { rank ->
                if (rank != Rank.JACK)
                    add(Card(suit, rank))
            }
        }
    }
    val fullDeck = buildList {
        Suit.entries.forEach { suit ->
            Rank.entries.forEach { rank ->
                add(Card(suit, rank))
            }
        }
    }
}

fun Card.isJack(): Boolean = rank == Rank.JACK
fun Card.isTwoEyedJack(): Boolean = isJack() && (suit == Suit.CLUBS || suit == Suit.DIAMONDS)
fun Card.isOneEyedJack(): Boolean = isJack() && (suit == Suit.SPADES || suit == Suit.HEARTS)

/**
 * 12-rank continuous ceramic ring for Họa Men 2.0:
 * `1` (Độc Bản / ACE) -> `2..10` -> `11` (Trân Phẩm / QUEEN) -> `12` (Kiệt Tác / KING) -> `1`.
 * Technique cards (`JACK` = Phóng Bút / Rạn Men) live outside the 1..12 ceramic ring (`null`).
 */
val Rank.ceramicOrder: Int?
    get() = when (this) {
        Rank.ACE -> 1
        Rank.TWO -> 2
        Rank.THREE -> 3
        Rank.FOUR -> 4
        Rank.FIVE -> 5
        Rank.SIX -> 6
        Rank.SEVEN -> 7
        Rank.EIGHT -> 8
        Rank.NINE -> 9
        Rank.TEN -> 10
        Rank.QUEEN -> 11
        Rank.KING -> 12
        Rank.JACK -> null
    }
