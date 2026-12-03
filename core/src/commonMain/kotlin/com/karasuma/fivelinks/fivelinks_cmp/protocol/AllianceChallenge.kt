package com.karasuma.fivelinks.fivelinks_cmp.protocol

import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEngine
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceMatch
import com.karasuma.fivelinks.fivelinks_cmp.domain.AlliancePrimary
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.Deck
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameConfig
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.Hand
import com.karasuma.fivelinks.fivelinks_cmp.domain.Move
import kotlinx.serialization.Serializable

@Serializable
enum class AllianceChallengeGoal { CREATE_SEQUENCE, CREATE_DOUBLE_SEQUENCE, WIN_THIS_PRIMARY }

@Serializable
data class AllianceChallenge(
    val id: String,
    val goal: AllianceChallengeGoal,
    val position: AlliancePublicView,
    val actorHand: List<Card>,
    val formatVersion: Int = 1,
) {
    fun game(): GameState {
        require(formatVersion == 1 && position.rulesetId == AllianceMatch.RULESET_ID &&
            position.rulesetVersion == AllianceMatch.RULESET_VERSION)
        val (players, actor) = position.players to position.activePlayerId
        return GameState(
            config = GameConfig(4, players.map { it.team }, handSize = 6, sequenceToWin = 2, enableTacticalCrafting = true),
            players = players, board = position.board, chips = position.chips,
            hands = mapOf(actor to Hand(actorHand)), deck = Deck(emptyList()), discard = position.discard,
            currentPlayerIndex = players.indexOfFirst { it.id == actor }, completedSequence = position.sequences,
            turnNumber = position.turnNumber,
        )
    }

    fun legalPrimaries(): List<AlliancePrimary> =
        AllianceEngine.legalPrimaries(visibleMatch(), position.activePlayerId).filterNot {
            it is AlliancePrimary.Personal && it.move is Move.SwapDeadCard
        }

    /** Null means an illegal action. A legal action can fail the goal. */
    fun evaluate(primary: AlliancePrimary): AllianceChallengeAttempt? {
        val before = visibleMatch()
        val result = AllianceEngine.primaryBoardEffect(before, primary) ?: return null
        val team = before.game.currentPlayer.team
        val newSequences = result.completedSequence.count { it.team == team && it !in before.game.completedSequence }
        val solved = when (goal) {
            AllianceChallengeGoal.CREATE_SEQUENCE -> newSequences >= 1
            AllianceChallengeGoal.CREATE_DOUBLE_SEQUENCE -> newSequences >= 2
            AllianceChallengeGoal.WIN_THIS_PRIMARY -> result.winner == team
        }
        return AllianceChallengeAttempt(solved, newSequences)
    }

    private fun visibleMatch() = AllianceMatch(game(), position.stateVersion, position.reserves)
}

@Serializable
data class CreateAllianceChallenge(val sourceVersion: Long, val goal: AllianceChallengeGoal, val shareOwnHand: Boolean)

@Serializable
data class AllianceChallengeAttempt(val solved: Boolean, val newSequences: Int)

fun AllianceMatch.challengePosition(id: String, goal: AllianceChallengeGoal, contribution: Card?): AllianceChallenge? {
    if (game.isGameOver) return null
    val prepared = if (contribution == null) this else AllianceEngine.prepareContribution(this, contribution) ?: return null
    return AllianceChallenge(id, goal, prepared.publicView(), prepared.game.handOf(prepared.game.currentPlayer).cards)
}
