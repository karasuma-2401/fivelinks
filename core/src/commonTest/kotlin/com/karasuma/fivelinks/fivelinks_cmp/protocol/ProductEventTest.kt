package com.karasuma.fivelinks.fivelinks_cmp.protocol

import kotlinx.serialization.encodeToString

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProductEventTest {
    private val attempt = ProductEvent("a".repeat(32), ProductEventName.ONBOARDING_STEP_COMPLETED,
        ProductContext.TUTORIAL, "qa-test", step = 1, rulesetId = "tutorial_v1")

    @Test
    fun clientCannotReportAuthoritativeMatchEventsOrArbitraryText() {
        assertTrue(attempt.isValidClientEvent())
        assertFalse(attempt.copy(name = ProductEventName.MATCH_FINISHED, context = ProductContext.LIVE).isValidClientEvent())
        assertFalse(attempt.copy(contentId = "credential-canary").isValidClientEvent())
        assertFalse(attempt.copy(buildId = "payload with spaces").isValidClientEvent())
        assertFalse(attempt.copy(rulesetVersion = 999).isValidClientEvent())
        assertFalse(attempt.copy(step = 5).isValidClientEvent())
    }

    @Test
    fun tutorialEventsRequireTheCorrectRulesetAndStep() {
        val tutorial = attempt.copy(step = 4)
        assertTrue(tutorial.isValidClientEvent())
        assertFalse(tutorial.copy(step = 5).isValidClientEvent())
        assertFalse(tutorial.copy(context = ProductContext.LIVE).isValidClientEvent())
        assertFalse(tutorial.copy(rulesetId = "alliance_v0").isValidClientEvent())
    }

    @Test
    fun unknownPrivateFieldsAreNeverReencodedIntoTelemetry() {
        val raw = ProtocolJson.encodeToString(attempt).dropLast(1) + ",\"sessionToken\":\"secret-canary\",\"hands\":[\"hidden-card\"]}"
        val decoded = ProtocolJson.decodeFromString<ProductEvent>(raw)
        val encoded = ProtocolJson.encodeToString(decoded)
        assertTrue(decoded.isValidClientEvent())
        assertFalse("secret-canary" in encoded)
        assertFalse("hidden-card" in encoded)
    }
}
