package com.karasuma.fivelinks.fivelinks_cmp.ai.encode

import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.Cards
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameEngine
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.Move
import com.karasuma.fivelinks.fivelinks_cmp.domain.PlayerId

class ActionCodec (
    private val cardIndex: Map<Card, Int> = Cards.fullDeck.withIndex().associate { it.value to it.index }
) {
    val numCards: Int get() = Cards.fullDeck.size
    val placeSize: Int get() = numCards * 100
    val removeSize: Int get() = numCards * 100
    val swapSize: Int get() = numCards
    val maxActions: Int get() = placeSize + removeSize + swapSize

    /** The current neural policy was trained only on Classic actions. */
    fun supports(move: Move): Boolean = when (move) {
        is Move.Place, is Move.Remove, is Move.SwapDeadCard -> true
        is Move.CraftPlace, is Move.CraftRemove, is Move.CraftTuQuy, is Move.DivineWipe,
        is Move.KilnPlace, is Move.KilnRemove, is Move.KilnGlaze -> false
    }

    /** Null lets callers deliberately use another prior for Tactical-only actions. */
    fun encodeOrNull(move: Move): Int? = if (supports(move)) encode(move) else null

    fun encode(move: Move): Int {
        return when (move) {
            is Move.Place -> cardIndex.getValue(move.card) * 100 + move.position.flatIndex
            is Move.Remove -> placeSize + cardIndex.getValue(move.card) * 100 + move.position.flatIndex
            is Move.SwapDeadCard -> placeSize + removeSize + cardIndex.getValue(move.card)
            is Move.CraftPlace, is Move.CraftRemove, is Move.CraftTuQuy, is Move.DivineWipe,
            is Move.KilnPlace, is Move.KilnRemove, is Move.KilnGlaze ->
                throw UnsupportedOperationException("Crafting and kiln moves are not supported in classic Neural ActionCodec")
        }
    }
    fun legalMask (state: GameState, playerId: PlayerId): BooleanArray {
        val mask = BooleanArray(maxActions)
        for (move in GameEngine.legalMoves(state, playerId)) {
            if (move is Move.Place || move is Move.Remove || move is Move.SwapDeadCard) {
                mask[encode(move)] = true
            }
        }
        return mask
    }
}
