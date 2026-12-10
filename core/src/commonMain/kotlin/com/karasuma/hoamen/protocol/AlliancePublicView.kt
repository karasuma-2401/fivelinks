package com.karasuma.hoamen.protocol

import com.karasuma.hoamen.domain.AllianceEndReason
import com.karasuma.hoamen.domain.AllianceMatch
import com.karasuma.hoamen.domain.Board
import com.karasuma.hoamen.domain.Card
import com.karasuma.hoamen.domain.ChipMap
import com.karasuma.hoamen.domain.ChipSequence
import com.karasuma.hoamen.domain.Player
import com.karasuma.hoamen.domain.PlayerId
import com.karasuma.hoamen.domain.Team
import com.karasuma.hoamen.domain.TeamReserve
import kotlinx.serialization.Serializable

@Serializable
data class AlliancePublicView(
    val board: Board,
    val players: List<Player>,
    val chips: ChipMap,
    val handSizes: Map<PlayerId, Int>,
    val deckSize: Int,
    val discard: List<Card>,
    val reserves: Map<Team, TeamReserve>,
    val sequences: List<ChipSequence>,
    val activePlayerId: PlayerId,
    val stateVersion: Long,
    val turnNumber: Int,
    val winner: Team?,
    val endReason: AllianceEndReason?,
    val rulesetId: String,
    val rulesetVersion: Int,
)

fun AllianceMatch.publicView(): AlliancePublicView = AlliancePublicView(
    game.board, game.players, game.chips, game.hands.mapValues { it.value.size }, game.deck.size, game.discard,
    reserves, game.completedSequence, game.currentPlayer.id, stateVersion, game.turnNumber, game.winner, endReason,
    rulesetId, rulesetVersion,
)

@Serializable
data class AllianceStats(
    val playerId: PlayerId,
    val wins: Long,
    val losses: Long,
    val draws: Long,
)
