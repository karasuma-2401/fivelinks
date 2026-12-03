package com.karasuma.fivelinks.fivelinks_cmp.protocol

import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEndReason
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEvent
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceMatch
import com.karasuma.fivelinks.fivelinks_cmp.domain.Board
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.ChipMap
import com.karasuma.fivelinks.fivelinks_cmp.domain.ChipSequence
import com.karasuma.fivelinks.fivelinks_cmp.domain.Player
import com.karasuma.fivelinks.fivelinks_cmp.domain.PlayerId
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.domain.TeamReserve
import kotlinx.serialization.Serializable
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi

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
data class AllianceReplayFrame(
    val state: AlliancePublicView,
    val events: List<AllianceEvent>,
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val ownHand: List<Card>? = null,
)

@Serializable
data class AllianceReplay(
    val matchId: String,
    val resultReason: String,
    val frames: List<AllianceReplayFrame>,
    val formatVersion: Int = 1,
)

@Serializable
data class AllianceStats(
    val playerId: PlayerId,
    val wins: Long,
    val losses: Long,
    val draws: Long,
)

@Serializable
data class AllianceMatchSummary(
    val matchId: String,
    val reason: String,
    val winner: Team?,
    val team: Team,
    val shared: Boolean,
    val seriesId: String? = null,
)
