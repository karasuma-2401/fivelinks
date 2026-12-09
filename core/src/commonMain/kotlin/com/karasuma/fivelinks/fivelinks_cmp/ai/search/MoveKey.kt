package com.karasuma.fivelinks.fivelinks_cmp.ai.search

import com.karasuma.fivelinks.fivelinks_cmp.domain.BoardPosition
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.Move
import com.karasuma.fivelinks.fivelinks_cmp.domain.PlayerId

sealed interface MoveKey {
    data class Place(val card: Card, val position: BoardPosition): MoveKey
    data class Remove(val card: Card, val position: BoardPosition): MoveKey
    data class Swap(val card: Card): MoveKey
    data class CraftPlace(val card1: Card, val card2: Card, val position: BoardPosition): MoveKey
    data class CraftRemove(val card1: Card, val card2: Card, val position: BoardPosition): MoveKey
    data class CraftTuQuy(val cards: List<Card>, val position: BoardPosition): MoveKey
    data class DivineWipe(val cards: List<Card>): MoveKey
    data class KilnPlace(val position: BoardPosition): MoveKey
    data class KilnRemove(val position: BoardPosition): MoveKey
    data class KilnGlaze(val position: BoardPosition): MoveKey

    companion object {
        fun from(move: Move): MoveKey = when (move) {
            is Move.Place -> Place(move.card, move.position)
            is Move.Remove -> Remove(move.card, move.position)
            is Move.SwapDeadCard -> Swap(move.card)
            is Move.CraftPlace -> CraftPlace(move.card1, move.card2, move.position)
            is Move.CraftRemove -> CraftRemove(move.card1, move.card2, move.position)
            is Move.CraftTuQuy -> CraftTuQuy(move.cards, move.position)
            is Move.DivineWipe -> DivineWipe(move.cards)
            is Move.KilnPlace -> KilnPlace(move.position)
            is Move.KilnRemove -> KilnRemove(move.position)
            is Move.KilnGlaze -> KilnGlaze(move.position)
        }
    }
}

fun MoveKey.toMove(playerId: PlayerId): Move = when (this) {
    is MoveKey.Place -> Move.Place(playerId, card, position)
    is MoveKey.Remove -> Move.Remove(playerId, card, position)
    is MoveKey.Swap -> Move.SwapDeadCard(playerId, card)
    is MoveKey.CraftPlace -> Move.CraftPlace(playerId, card1, card2, position)
    is MoveKey.CraftRemove -> Move.CraftRemove(playerId, card1, card2, position)
    is MoveKey.CraftTuQuy -> Move.CraftTuQuy(playerId, cards, position)
    is MoveKey.DivineWipe -> Move.DivineWipe(playerId, cards)
    is MoveKey.KilnPlace -> Move.KilnPlace(playerId, position)
    is MoveKey.KilnRemove -> Move.KilnRemove(playerId, position)
    is MoveKey.KilnGlaze -> Move.KilnGlaze(playerId, position)
}
