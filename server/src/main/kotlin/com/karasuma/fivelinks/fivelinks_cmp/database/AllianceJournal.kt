package com.karasuma.fivelinks.fivelinks_cmp.database

import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEndReason
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEvent
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceMatch
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTurn
import com.karasuma.fivelinks.fivelinks_cmp.domain.PlayerId
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceCommandError
import kotlinx.serialization.Serializable
import java.io.Closeable
import java.util.UUID

/** Server-private records. Neither this interface nor its payloads are exposed by a route. */
interface AllianceJournal : Closeable {
    suspend fun write(entry: AllianceJournalWrite)
    override fun close() = Unit
}

data class AllianceGuest(val id: PlayerId, val name: String)

interface AllianceGuestDirectory {
    suspend fun registerGuest(guest: AllianceGuest, token: String)
    suspend fun findGuest(token: String): AllianceGuest?
}

enum class AllianceWriteCause { START, SUBMIT, TIMEOUT, SURRENDER, DISCONNECT, ALL_AWAY }

@Serializable
data class JournalCommand(
    val actorId: PlayerId,
    val commandId: String,
    val turn: AllianceTurn,
    val resultVersion: Long,
    val error: AllianceCommandError? = null,
)

data class AllianceJournalWrite(
    val matchId: UUID,
    val roomCode: String,
    val cause: AllianceWriteCause,
    val expectedVersion: Long?,
    val state: AllianceMatch?,
    val events: List<AllianceEvent> = emptyList(),
    val actorId: PlayerId? = null,
    val command: JournalCommand? = null,
    val writeId: UUID = UUID.randomUUID(),
    val seriesId: UUID? = null,
) {
    init {
        require(seriesId == null || cause == AllianceWriteCause.START)
        if (cause == AllianceWriteCause.START) {
            require(expectedVersion == null && state?.stateVersion == 0L && actorId == null && command == null)
        } else {
            val version = requireNotNull(expectedVersion)
            require(if (state != null) state.stateVersion == version + 1 else command?.error != null && events.isEmpty())
        }
        if (cause == AllianceWriteCause.SUBMIT) {
            require(command != null && actorId == command.actorId)
            require(command.resultVersion == (state?.stateVersion ?: expectedVersion))
        } else require(command == null)
    }
}

internal fun AllianceEndReason.isNoContest() = this == AllianceEndReason.ABANDONED

/** A conflicting writer or state must never be retried as a new transition. */
class AllianceJournalConflict(message: String) : IllegalStateException(message)
