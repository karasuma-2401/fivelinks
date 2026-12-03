package com.karasuma.fivelinks.fivelinks_cmp.online

import com.karasuma.fivelinks.fivelinks_cmp.database.AllianceJournalWrite
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceMatch
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEvent
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTurn
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ALLIANCE_ROOM_SIZE
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceSeries
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ServerMessage
import com.karasuma.fivelinks.fivelinks_cmp.protocol.allianceTeamAt
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.PlayerId
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.protocol.GameResult
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomSettings
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomStatus
import kotlinx.coroutines.Job
import kotlin.time.ComparableTimeMark

internal fun opposingTeam(teams: Iterable<Team>, losingTeam: Team): Team? =
    teams.firstOrNull { it != losingTeam }

/** A player known to the server, connected or not; [token] lets them resume after a drop. */
internal class PlayerSession(
    val playerId: PlayerId,
    val token: String,
    val name: String,
    /** When the session was opened or last lost its socket. */
    var lastSeen: ComparableTimeMark,
) {
    var connection: ClientConnection? = null
    var room: GameRoom? = null
    var watching: GameRoom? = null
    var supportsAlliance = false
    var supportsSpectators = false
}

/** A player's place in a room. */
internal class Seat(val session: PlayerSession, private val legacyTeam: Team, var allianceIndex: Int? = null) {
    val team: Team get() = allianceIndex?.let(::allianceTeamAt) ?: legacyTeam
    var ready = false
    var wantsRematch = false
    /** While the player is away mid-game: when they forfeit. */
    var forfeitAt: ComparableTimeMark? = null
    var forfeitJob: Job? = null

    val connected: Boolean get() = session.connection != null
}

internal class GameRoom(val code: String, val settings: RoomSettings) {
    /** The current host first. Alliance seat order is tracked separately. */
    val seats = mutableListOf<Seat>()
    val spectators = linkedSetOf<PlayerSession>()
    var publicTimeline = emptyList<AllianceEvent>()
    var series: AllianceSeries? = null
    var status = RoomStatus.WAITING
    var game: GameState? = null
    var alliance: AllianceMatch? = null
    var matchId: String? = null
    val capacity: Int get() = if (settings.alliance) ALLIANCE_ROOM_SIZE else 2
    val host: Seat? get() = seats.firstOrNull()
    var revision = 0L
    val commands = linkedMapOf<AllianceCommandKey, RecordedAllianceCommand>()
    var journalWrite: AllianceJournalWrite? = null
    val deferredAllianceLeaves = linkedSetOf<PlayerSession>()
    /** Counts the games played here, so a timer left from one game never touches the next. */
    var gameNumber = 0
    /** Who moved first in the current game; a rematch hands the first move to the other player. */
    var firstPlayerId: PlayerId? = null
    var result: GameResult? = null
    var turnEndsAt: ComparableTimeMark? = null
    var turnJob: Job? = null
    var expiryJob: Job? = null

    fun seatOf(session: PlayerSession): Seat = seats.first { it.session === session }

    fun promoteConnectedHost() {
        if (host?.connected != false) return
        val next = seats.indexOfFirst { it.connected }
        if (next > 0) seats.add(0, seats.removeAt(next))
    }
}

internal data class AllianceCommandKey(val playerId: PlayerId, val matchId: String, val commandId: String)
internal data class RecordedAllianceCommand(val turn: AllianceTurn, val receipt: ServerMessage.AllianceReceipt)
