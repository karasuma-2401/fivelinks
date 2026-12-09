package com.karasuma.fivelinks.fivelinks_cmp.domain

import kotlin.math.abs

object TacticalPatterns {

    /** Hợp Đôi: 2 cards of the same rank. */
    fun isPair(c1: Card, c2: Card): Boolean {
        return c1.rank == c2.rank
    }

    /**
     * Liền Mạch: 2 non-technique cards of the same Tứ Quý suit adjacent on the
     * continuous 1..12 ceramic ring (`1 Độc Bản -> 2..10 -> 11 Trân -> 12 Kiệt -> 1`).
     */
    fun isSuitedConnector(c1: Card, c2: Card): Boolean {
        if (c1.suit != c2.suit) return false
        val o1 = c1.rank.ceramicOrder ?: return false
        val o2 = c2.rank.ceramicOrder ?: return false
        val diff = abs(o1 - o2)
        return diff == 1 || (o1 == 12 && o2 == 1) || (o1 == 1 && o2 == 12)
    }

    /** Tứ Quý Khai Lò: 4 non-technique cards covering all 4 Tứ Quý suits (Mai, Cúc, Trúc, Tùng). */
    fun isTuQuy(cards: List<Card>): Boolean {
        if (cards.size != 4) return false
        if (cards.any { it.isJack() }) return false
        return cards.map { it.suit }.toSet().size == 4
    }

    /**
     * Hỏa Biến Nhất Sắc: 5 non-technique cards sharing the same Tứ Quý suit.
     * Kept aliased via [isStraightFlush] for callers migrating from v1.
     */
    fun isHoaBien(cards: List<Card>): Boolean {
        if (cards.size != 5) return false
        if (cards.any { it.isJack() }) return false
        val firstSuit = cards[0].suit
        return cards.all { it.suit == firstSuit }
    }

    fun isStraightFlush(cards: List<Card>): Boolean = isHoaBien(cards)

    fun findPairs(hand: Hand): List<Pair<Card, Card>> {
        val pairs = mutableListOf<Pair<Card, Card>>()
        val byRank = hand.cards.groupBy { it.rank }
        for ((_, cards) in byRank) {
            if (cards.size >= 2) {
                pairs.add(cards[0] to cards[1])
            }
        }
        return pairs
    }

    fun findSuitedConnectors(hand: Hand): List<Pair<Card, Card>> {
        val connectors = mutableListOf<Pair<Card, Card>>()
        val bySuit = hand.cards.filterNot { it.isJack() }.groupBy { it.suit }
        for ((_, cards) in bySuit) {
            if (cards.size < 2) continue
            for (i in 0 until cards.size - 1) {
                for (j in i + 1 until cards.size) {
                    if (isSuitedConnector(cards[i], cards[j])) {
                        connectors.add(cards[i] to cards[j])
                    }
                }
            }
        }
        return connectors
    }

    /** One canonical 4-suit Tứ Quý combination (picking lowest ceramicOrder per suit for determinism). */
    fun findTuQuy(hand: Hand): List<Card>? {
        val bySuit = hand.cards.filterNot { it.isJack() }.groupBy { it.suit }
        if (bySuit.size < 4) return null
        return Suit.entries.map { suit ->
            bySuit.getValue(suit).minBy { it.rank.ceramicOrder ?: Int.MAX_VALUE }
        }
    }

    internal fun findAllTuQuy(hand: Hand): List<List<Card>> {
        val bySuit = hand.cards.filterNot { it.isJack() }.groupBy { it.suit }
        if (bySuit.size < 4) return emptyList()
        val clubs = bySuit[Suit.CLUBS].orEmpty()
        val diamonds = bySuit[Suit.DIAMONDS].orEmpty()
        val hearts = bySuit[Suit.HEARTS].orEmpty()
        val spades = bySuit[Suit.SPADES].orEmpty()
        val result = mutableListOf<List<Card>>()
        for (c in clubs) {
            for (d in diamonds) {
                for (h in hearts) {
                    for (s in spades) {
                        result.add(listOf(c, d, h, s))
                    }
                }
            }
        }
        return result
    }

    internal fun findAllPairs(hand: Hand): List<Pair<Card, Card>> = buildList {
        for ((index, first) in hand.cards.withIndex()) {
            for (second in hand.cards.drop(index + 1)) {
                if (isPair(first, second)) add(first to second)
            }
        }
    }

    internal fun findStraightFlushes(hand: Hand): List<List<Card>> =
        hand.cards.filterNot { it.isJack() }.groupBy { it.suit }.values.flatMap { cards ->
            if (cards.size < 5) emptyList() else combinations5(cards)
        }

    fun findStraightFlush(hand: Hand): List<Card>? {
        val cardsBySuit = hand.cards.filterNot { it.isJack() }.groupBy { it.suit }
        for ((_, suitedCards) in cardsBySuit) {
            if (suitedCards.size >= 5) {
                return suitedCards.take(5)
            }
        }
        return null
    }

    private fun combinations5(list: List<Card>): List<List<Card>> {
        val result = mutableListOf<List<Card>>()
        val n = list.size
        for (i in 0 until n - 4) {
            for (j in i + 1 until n - 3) {
                for (k in j + 1 until n - 2) {
                    for (l in k + 1 until n - 1) {
                        for (m in l + 1 until n) {
                            result.add(listOf(list[i], list[j], list[k], list[l], list[m]))
                        }
                    }
                }
            }
        }
        return result
    }
}
