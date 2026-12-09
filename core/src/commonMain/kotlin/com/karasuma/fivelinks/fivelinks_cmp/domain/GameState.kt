package com.karasuma.fivelinks.fivelinks_cmp.domain

import kotlinx.serialization.Serializable

@Serializable
data class GameState(
    val schemaVersion: Int = SCHEMA_VERSION,
    val config: GameConfig,
    val players: List<Player>,
    val board: Board,
    val chips: ChipMap,
    val hands: Map<PlayerId, Hand>,
    val deck: Deck,
    val discard: List<Card>,
    val currentPlayerIndex: Int,
    val completedSequence: List<ChipSequence> = emptyList(),
    val winner: Team? = null,
    val turnNumber: Int = 0,
    val lastMove: Move? = null,
    /** Nobody can move any more (see [GameEngine.skipStuckTurns]): the game ends without a winner. */
    val isDraw: Boolean = false,
    /** Positions protected by Tráng Men Khóa (immune to Rạn Men & Hỏa Biến). */
    val glazedPositions: Set<BoardPosition> = emptySet(),
    /** Hỏa Lực Lò Nung per team (0..[MAX_KILN_FIRE]). */
    val kilnFire: Map<Team, Int> = emptyMap(),
) {
    val currentPlayer: Player get() = players[currentPlayerIndex]

    val isGameOver: Boolean get() = winner != null || isDraw

    fun handOf(player: Player): Hand = hands[player.id]!!

    fun sequencesOf(team: Team): Int = completedSequence.filter { it.team == team }.size

    fun kilnFireOf(team: Team): Int = kilnFire[team] ?: 0

    fun isProtected(position: BoardPosition): Boolean =
        position in glazedPositions || completedSequence.any { position in it.positions }

    companion object {
        const val SCHEMA_VERSION = 2
        const val MAX_KILN_FIRE = 3
    }
}
