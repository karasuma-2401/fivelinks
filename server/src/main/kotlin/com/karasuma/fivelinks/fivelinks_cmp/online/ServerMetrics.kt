package com.karasuma.fivelinks.fivelinks_cmp.online

import kotlinx.serialization.Serializable
import java.util.concurrent.atomic.AtomicLong

@Serializable
data class ServerStatusPayload(
    val status: String,
    val uptimeSeconds: Long,
    val activeRooms: Int,
    val activeSessions: Int,
    val maxRooms: Int,
    val maxSessions: Int,
    val isShuttingDown: Boolean,
)

@Serializable
data class ServerMetricsPayload(
    val status: String,
    val uptimeSeconds: Long,
    val activeRooms: Int,
    val activeSessions: Int,
    val maxRooms: Int,
    val maxSessions: Int,
    val totalRoomsCreated: Long,
    val totalGamesFinished: Long,
    val totalMovesSubmitted: Long,
    val totalRateLimitHits: Long,
    val isShuttingDown: Boolean,
    val jvmFreeMemoryMb: Long,
    val jvmTotalMemoryMb: Long,
    val jvmMaxMemoryMb: Long,
    val availableProcessors: Int,
    val allianceSpectatorJoins: Long = 0,
    val allianceResumes: Long = 0,
    val allianceJournalCommits: Long = 0,
    val allianceJournalCommitMillis: Long = 0,
    val allianceJournalRetries: Long = 0,
    val allianceReplayReads: Long = 0,
    val allianceChallengePublishes: Long = 0,
    val allianceChallengeReveals: Long = 0,
)

class ServerMetrics {
    val startTimeMillis: Long = System.currentTimeMillis()
    val totalRoomsCreated = AtomicLong(0)
    val totalGamesFinished = AtomicLong(0)
    val totalMovesSubmitted = AtomicLong(0)
    val totalRateLimitHits = AtomicLong(0)
    val allianceSpectatorJoins = AtomicLong(0)
    val allianceResumes = AtomicLong(0)
    val allianceJournalCommits = AtomicLong(0)
    val allianceJournalCommitMillis = AtomicLong(0)
    val allianceJournalRetries = AtomicLong(0)
    val allianceReplayReads = AtomicLong(0)
    val allianceChallengePublishes = AtomicLong(0)
    val allianceChallengeReveals = AtomicLong(0)

    val uptimeSeconds: Long
        get() = (System.currentTimeMillis() - startTimeMillis) / 1000L

    fun toStatus(activeRooms: Int, activeSessions: Int, maxRooms: Int, maxSessions: Int, isShuttingDown: Boolean): ServerStatusPayload {
        return ServerStatusPayload(
            status = if (isShuttingDown) "SHUTTING_DOWN" else "UP",
            uptimeSeconds = uptimeSeconds,
            activeRooms = activeRooms,
            activeSessions = activeSessions,
            maxRooms = maxRooms,
            maxSessions = maxSessions,
            isShuttingDown = isShuttingDown,
        )
    }

    fun toMetrics(activeRooms: Int, activeSessions: Int, maxRooms: Int, maxSessions: Int, isShuttingDown: Boolean): ServerMetricsPayload {
        val runtime = Runtime.getRuntime()
        val mb = 1024 * 1024
        return ServerMetricsPayload(
            status = if (isShuttingDown) "SHUTTING_DOWN" else "UP",
            uptimeSeconds = uptimeSeconds,
            activeRooms = activeRooms,
            activeSessions = activeSessions,
            maxRooms = maxRooms,
            maxSessions = maxSessions,
            totalRoomsCreated = totalRoomsCreated.get(),
            totalGamesFinished = totalGamesFinished.get(),
            totalMovesSubmitted = totalMovesSubmitted.get(),
            totalRateLimitHits = totalRateLimitHits.get(),
            isShuttingDown = isShuttingDown,
            jvmFreeMemoryMb = runtime.freeMemory() / mb,
            jvmTotalMemoryMb = runtime.totalMemory() / mb,
            jvmMaxMemoryMb = runtime.maxMemory() / mb,
            availableProcessors = runtime.availableProcessors(),
            allianceSpectatorJoins = allianceSpectatorJoins.get(),
            allianceResumes = allianceResumes.get(),
            allianceJournalCommits = allianceJournalCommits.get(),
            allianceJournalCommitMillis = allianceJournalCommitMillis.get(),
            allianceJournalRetries = allianceJournalRetries.get(),
            allianceReplayReads = allianceReplayReads.get(),
            allianceChallengePublishes = allianceChallengePublishes.get(),
            allianceChallengeReveals = allianceChallengeReveals.get(),
        )
    }
}

