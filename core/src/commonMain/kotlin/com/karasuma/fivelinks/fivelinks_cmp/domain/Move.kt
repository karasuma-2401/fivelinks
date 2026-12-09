package com.karasuma.fivelinks.fivelinks_cmp.domain

import kotlinx.serialization.Serializable

@Serializable
sealed interface Move {
    val playerId: PlayerId
    val card: Card?

    @Serializable
    data class Place(override val playerId: PlayerId, override val card: Card, val position: BoardPosition): Move

    @Serializable
    data class Remove(override val playerId: PlayerId, override val card: Card, val position: BoardPosition): Move

    @Serializable
    data class SwapDeadCard(override val playerId: PlayerId, override val card: Card): Move

    @Serializable
    data class CraftPlace(
        override val playerId: PlayerId,
        val card1: Card,
        val card2: Card,
        val position: BoardPosition
    ): Move {
        override val card: Card get() = card1
    }

    @Serializable
    data class CraftRemove(
        override val playerId: PlayerId,
        val card1: Card,
        val card2: Card,
        val position: BoardPosition
    ): Move {
        override val card: Card get() = card1
    }

    /** Tứ Quý Khai Lò: 4 cards spanning all 4 Tứ Quý suits -> place 1 chip & glaze-lock it permanently. */
    @Serializable
    data class CraftTuQuy(
        override val playerId: PlayerId,
        val cards: List<Card>,
        val position: BoardPosition
    ): Move {
        override val card: Card get() = cards.first()
    }

    /** Hỏa Biến Nhất Sắc: 5 non-technique cards of the same Tứ Quý suit -> sweep all unlocked, unglazed enemy chips. */
    @Serializable
    data class DivineWipe(
        override val playerId: PlayerId,
        val cards: List<Card>
    ): Move {
        override val card: Card get() = cards.first()
    }

    /** Hỏa Lực Lò Nung (3/3): spend 3 kiln fire to place 1 free chip anywhere open. */
    @Serializable
    data class KilnPlace(
        override val playerId: PlayerId,
        val position: BoardPosition
    ): Move {
        override val card: Card? get() = null
    }

    /** Hỏa Lực Lò Nung (3/3): spend 3 kiln fire to shatter 1 unprotected opponent chip. */
    @Serializable
    data class KilnRemove(
        override val playerId: PlayerId,
        val position: BoardPosition
    ): Move {
        override val card: Card? get() = null
    }

    /** Hỏa Lực Lò Nung (3/3): spend 3 kiln fire to glaze-lock 1 own unlocked chip permanently. */
    @Serializable
    data class KilnGlaze(
        override val playerId: PlayerId,
        val position: BoardPosition
    ): Move {
        override val card: Card? get() = null
    }
}