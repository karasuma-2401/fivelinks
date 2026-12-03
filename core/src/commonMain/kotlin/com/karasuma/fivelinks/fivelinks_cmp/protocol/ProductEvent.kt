package com.karasuma.fivelinks.fivelinks_cmp.protocol

import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceMatch
import kotlinx.serialization.Serializable

@Serializable
enum class ProductEventName {
    ONBOARDING_STEP_COMPLETED, LOBBY_JOINED, MATCH_STARTED, TURN_COMMITTED,
    SUPPORT_CONTRIBUTED, SUPPORT_CONSUMED, SUPPORT_RETURNED, TIMEOUT, RECONNECT_COMPLETED,
    MATCH_FINISHED, REMATCH_REQUESTED,
}

@Serializable
enum class ProductContext { LIVE, TUTORIAL }

/** An allowlisted event envelope. Card values and credentials have no fields in this format. */
@Serializable
data class ProductEvent(
    val eventId: String,
    val name: ProductEventName,
    val context: ProductContext,
    val buildId: String,
    val contentId: String? = null,
    val step: Int? = null,
    val rulesetId: String = AllianceMatch.RULESET_ID,
    val rulesetVersion: Int = AllianceMatch.RULESET_VERSION,
) {
    fun isValidClientEvent(): Boolean {
        if (!eventId.matches(Regex("[a-f0-9]{32}")) || !buildId.matches(Regex("[a-zA-Z0-9._-]{1,80}")) ||
            rulesetVersion != AllianceMatch.RULESET_VERSION
        ) return false
        return name == ProductEventName.ONBOARDING_STEP_COMPLETED && context == ProductContext.TUTORIAL &&
            rulesetId == "tutorial_v1" && contentId == null && step != null && step in 1..4
    }
}
