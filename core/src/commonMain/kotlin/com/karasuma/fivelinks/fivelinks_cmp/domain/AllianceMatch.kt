package com.karasuma.fivelinks.fivelinks_cmp.domain

import kotlinx.serialization.Serializable

/** Full match state. Hands, deck and repetition history stay on the authority. */
@Serializable
@ConsistentCopyVisibility
data class AllianceMatch internal constructor(
    val game: GameState,
    val stateVersion: Long = 0,
    val reserves: Map<Team, TeamReserve> = emptyMap(),
    val timeouts: Map<PlayerId, Int> = emptyMap(),
    internal val repetitions: Map<String, Int> = emptyMap(),
    val endReason: AllianceEndReason? = null,
    val rulesetId: String = RULESET_ID,
    val rulesetVersion: Int = RULESET_VERSION,
) {
    init {
        require(rulesetId == RULESET_ID && rulesetVersion == RULESET_VERSION) {
            "Unsupported Alliance ruleset: $rulesetId/$rulesetVersion"
        }
    }

    companion object {
        const val RULESET_ID = "alliance_v0"
        const val RULESET_VERSION = 1
    }
}

@Serializable
data class TeamReserve(val card: Card, val contributorId: PlayerId, val contributedOnTurn: Int)

@Serializable
sealed interface AlliancePrimary {
    @Serializable
    data class Personal(val move: Move) : AlliancePrimary

    @Serializable
    data class TeamCraftPlace(val ownCard: Card, val position: BoardPosition) : AlliancePrimary

    @Serializable
    data class TeamCraftRemove(val ownCard: Card, val position: BoardPosition) : AlliancePrimary
}

@Serializable
data class AllianceTurn(
    val expectedStateVersion: Long,
    val expectedTurnNumber: Int,
    val contribution: Card? = null,
    val primary: AlliancePrimary? = null,
)

sealed interface AllianceTurnResult {
    data class Rejected(val reason: AllianceTurnError) : AllianceTurnResult
}

enum class AllianceTurnError {
    MATCH_FINISHED, STALE_TURN, NOT_YOUR_TURN, RESERVE_OCCUPIED, CONTRIBUTION_NOT_IN_HAND,
    PRIMARY_REQUIRED, INVALID_PRIMARY, NOT_A_PARTICIPANT,
}

data class AllianceTransition(val match: AllianceMatch, val events: List<AllianceEvent>) : AllianceTurnResult

@Serializable
enum class AllianceEndReason {
    SEQUENCES, DRAW_NO_LEGAL_TURNS, DRAW_REPETITION, FORFEIT_AFK, FORFEIT_LEFT, FORFEIT_DISCONNECTED, ABANDONED,
}

@Serializable
sealed interface AllianceEvent {
    @Serializable
    data class ContributionPlaced(val team: Team, val reserve: TeamReserve) : AllianceEvent

    @Serializable
    data class SupportReturned(val team: Team, val reserve: TeamReserve) : AllianceEvent

    @Serializable
    data class SupportConsumed(val team: Team, val reserve: TeamReserve) : AllianceEvent

    @Serializable
    data class CardsPlayed(val actorId: PlayerId, val primary: AlliancePrimary, val cards: List<Card>) : AllianceEvent

    @Serializable
    data class ChipPlaced(val position: BoardPosition, val team: Team) : AllianceEvent

    @Serializable
    data class ChipsRemoved(val positions: List<BoardPosition>) : AllianceEvent

    @Serializable
    data class SequenceCompleted(val sequence: ChipSequence) : AllianceEvent

    /** Drawn card values are private and are available from each recipient's own hand. */
    @Serializable
    data class CardsDrawn(val playerId: PlayerId, val count: Int) : AllianceEvent

    @Serializable
    enum class PassReason { SUPPORT, NO_LEGAL_TURN, TIMEOUT }

    @Serializable
    data class TurnPassed(val playerId: PlayerId, val reason: PassReason) : AllianceEvent

    @Serializable
    data class PlayerTimedOut(val playerId: PlayerId, val count: Int) : AllianceEvent

    @Serializable
    data class TurnAdvanced(val playerId: PlayerId, val turnNumber: Int) : AllianceEvent

    @Serializable
    data class MatchFinished(val winner: Team?, val reason: AllianceEndReason) : AllianceEvent
}
