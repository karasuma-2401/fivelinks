package com.karasuma.fivelinks.fivelinks_cmp.protocol

import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEndReason
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEngine
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceMatch
import com.karasuma.fivelinks.fivelinks_cmp.domain.AlliancePrimary
import com.karasuma.fivelinks.fivelinks_cmp.domain.Board
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.PlayerId
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.domain.TeamReserve
import kotlinx.serialization.Serializable

@Serializable
data class AlliancePlayerView(
    val board: Board,
    val player: PlayerView,
    val stateVersion: Long,
    val reserves: Map<Team, TeamReserve>,
    val timeouts: Map<PlayerId, Int>,
    val endReason: AllianceEndReason?,
    val rulesetId: String,
    val rulesetVersion: Int,
) {
    // The reducer needs the real deck and all hands. Only expose draft legality here.
    private fun draftState(): AllianceMatch? {
        if (rulesetId != AllianceMatch.RULESET_ID || rulesetVersion != AllianceMatch.RULESET_VERSION) return null
        return AllianceMatch(player.toGameState(board), stateVersion, reserves, timeouts, endReason = endReason)
    }

    fun canContribute(): Boolean = draftState()?.let { AllianceEngine.canContribute(it, player.viewerId) } ?: false
    fun canSupportPass(): Boolean = draftState()?.let { AllianceEngine.canSupportPass(it, player.viewerId) } ?: false
    fun legalPrimaries(contribution: Card?): List<AlliancePrimary> =
        draftState()?.let { AllianceEngine.legalPrimaries(it, player.viewerId, contribution) }.orEmpty()
}

fun AllianceMatch.allianceViewFor(playerId: PlayerId): AlliancePlayerView = AlliancePlayerView(
    game.board, game.viewFor(playerId), stateVersion, reserves, timeouts, endReason, rulesetId, rulesetVersion,
)

@Serializable
enum class AllianceCommandError {
    MATCH_MISMATCH, COMMAND_ID_REUSED, COMMAND_LIMIT, INVALID_COMMAND_ID,
    RATE_LIMITED, INTERNAL_ERROR, STORAGE_BUSY,
    MATCH_FINISHED, STALE_TURN, NOT_YOUR_TURN, RESERVE_OCCUPIED, CONTRIBUTION_NOT_IN_HAND,
    PRIMARY_REQUIRED, INVALID_PRIMARY, NOT_A_PARTICIPANT,
}
