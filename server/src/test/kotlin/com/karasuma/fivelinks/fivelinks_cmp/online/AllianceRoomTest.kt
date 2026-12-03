package com.karasuma.fivelinks.fivelinks_cmp.online

import com.karasuma.fivelinks.fivelinks_cmp.database.AllianceJournal
import com.karasuma.fivelinks.fivelinks_cmp.database.AllianceJournalWrite
import com.karasuma.fivelinks.fivelinks_cmp.database.AllianceWriteCause
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEndReason
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTurn
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceCommandError
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ClientMessage
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ErrorCodes
import com.karasuma.fivelinks.fivelinks_cmp.protocol.FirstPlayer
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomSettings
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomStatus
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ServerMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import java.sql.SQLTransientConnectionException

@OptIn(ExperimentalCoroutinesApi::class)
class AllianceRoomTest {
    @Test
    fun lobbyRequiresFourReadyPlayersTransfersHostAndRejectsLegacyClient() = runTest {
        val server = server()
        val host = FakeClient(server).hello("Host")
        host.send(ClientMessage.CreateRoom(host.nextId(), RoomSettings(alliance = true)))
        val created = host.drain().only<ServerMessage.RoomState>()
        val legacy = FakeClient(server)
        legacy.send(ClientMessage.Hello("hello", protocolVersion = "1.1", playerName = "Legacy"))
        assertEquals(1, legacy.drain().filterIsInstance<ServerMessage.Welcome>().size)
        legacy.send(ClientMessage.JoinRoom("join", created.roomCode))
        assertEquals(ErrorCodes.PROTOCOL_VERSION_MISMATCH, legacy.drain().only<ServerMessage.Rejected>().reason)

        val guest = FakeClient(server).hello("Guest")
        guest.send(ClientMessage.JoinRoom(guest.nextId(), created.roomCode))
        val joined = guest.drain().only<ServerMessage.RoomState>()
        assertEquals(RoomStatus.WAITING, joined.status)
        guest.send(ClientMessage.AllianceReady(guest.nextId(), joined.revision, true))
        val ready = guest.drain().only<ServerMessage.RoomState>()
        guest.send(ClientMessage.AllianceSeat(guest.nextId(), ready.revision, 2))
        val moved = guest.drain().only<ServerMessage.RoomState>()
        assertEquals(2, moved.players.single { it.playerId == guest.playerId }.seatIndex)
        assertTrue(moved.players.none { it.ready })
        host.send(ClientMessage.AllianceStart(host.nextId(), moved.revision))
        assertEquals(ErrorCodes.INVALID_REQUEST, host.drain().only<ServerMessage.Rejected>().reason)
        host.send(ClientMessage.LeaveRoom(host.nextId()))
        assertEquals(guest.playerId, guest.drain().only<ServerMessage.RoomState>().hostPlayerId)
    }

    @Test
    fun retryReturnsOriginalReceiptAcrossReconnectAndRematch() = runTest {
        val players = readyMatch(server())
        val host = players.first()
        val starter = host.inbox.lastOf<ServerMessage.AllianceSnapshot>()
        val firstCommand = starter.command(host, "move-1")
        host.send(firstCommand)
        val accepted = host.drain().only<ServerMessage.AllianceReceipt>()
        assertEquals(1L, accepted.stateVersion)
        assertEquals(null, accepted.error)
        host.drop()
        advanceTimeBy(10_000)
        runCurrent()
        host.reconnect()
        val restored = host.drain().only<ServerMessage.AllianceSnapshot>()
        assertEquals(accepted.stateVersion, restored.view.stateVersion)
        assertEquals(50_000L, restored.turnTimeLeftMs)
        host.send(firstCommand.copy(messageId = host.nextId()))
        val retry = host.drain().only<ServerMessage.AllianceReceipt>()
        assertEquals(accepted.copy(messageId = retry.messageId), retry)
        host.send(firstCommand.copy(messageId = host.nextId(), turn = firstCommand.turn.copy(primary = null)))
        assertEquals(AllianceCommandError.COMMAND_ID_REUSED, host.drain().only<ServerMessage.AllianceReceipt>().error)

        advanceTimeBy(600_000)
        runCurrent()
        for (player in players) {
            val ended = player.drain().lastOf<ServerMessage.AllianceSnapshot>()
            assertEquals(AllianceEndReason.FORFEIT_AFK, ended.view.endReason)
            assertEquals(host.inbox.lastOf<ServerMessage.AllianceSnapshot>().view.player.winner, ended.view.player.winner)
        }
        for (player in players) player.send(ClientMessage.RequestRematch(player.nextId()))
        val restarted = host.drain().lastOf<ServerMessage.AllianceSnapshot>()
        assertNotEquals(starter.matchId, restarted.matchId)
        assertEquals(players[1].playerId, restarted.view.player.currentPlayer.id)
        assertEquals(0L, restarted.view.stateVersion)
        host.send(firstCommand.copy(messageId = host.nextId()))
        val afterRematch = host.drain().only<ServerMessage.AllianceReceipt>()
        assertEquals(accepted.copy(messageId = afterRematch.messageId), afterRematch)
        host.send(firstCommand.copy(messageId = host.nextId(), commandId = "new-id"))
        assertEquals(AllianceCommandError.MATCH_MISMATCH, host.drain().only<ServerMessage.AllianceReceipt>().error)
    }

    @Test
    fun fourClientsFinishADealUsingOnlyPrivateProjections() = runTest {
        val players = readyMatch(server())
        for (player in players) {
            val snapshot = player.inbox.lastOf<ServerMessage.AllianceSnapshot>()
            assertEquals(player.playerId, snapshot.view.player.viewerId)
            assertEquals(6, snapshot.view.player.hand.size)
            assertEquals(0L, snapshot.view.player.config.seed)
            val json = ProtocolJson.encodeToString(ServerMessage.serializer(), snapshot)
            for (privateField in listOf("hands", "deck", "repetitions", "sessionToken")) {
                assertFalse("\"$privateField\"" in json)
            }
        }
        var current = players.first().inbox.lastOf<ServerMessage.AllianceSnapshot>()
        val played = mutableSetOf<String>()
        var turns = 0
        while (!current.view.player.isGameOver && turns < 300) {
            val actor = players.first { it.playerId == current.view.player.currentPlayer.id }
            val view = actor.inbox.lastOf<ServerMessage.AllianceSnapshot>()
            actor.send(view.command(actor, "turn-${++turns}"))
            for (player in players) player.drain()
            val ack = actor.inbox.lastOf<ServerMessage.AllianceReceipt>()
            assertEquals(null, ack.error)
            played += actor.playerId
            current = players.first().inbox.lastOf<ServerMessage.AllianceSnapshot>()
        }
        assertEquals(players.map { it.playerId }.toSet(), played)
        assertTrue(current.view.player.isGameOver)
        for (player in players) {
            val final = player.inbox.lastOf<ServerMessage.AllianceSnapshot>()
            assertEquals(current.view.endReason, final.view.endReason)
            assertEquals(current.view.player.winner, final.view.player.winner)
            assertEquals(current.view.player.chips, final.view.player.chips)
        }
    }

    @Test
    fun bestOfThreeKeepsRosterAndStopsAfterTwoWins() = runTest {
        val players = readyMatch(server(), bestOfThree = true)
        val host = players.first()
        val first = host.inbox.lastOf<ServerMessage.AllianceSnapshot>()
        advanceTimeBy(600_000)
        runCurrent()
        val one = checkNotNull(host.drain().lastOf<ServerMessage.RoomState>().series)
        assertEquals(listOf(first.matchId), one.matchIds)
        assertEquals(1, one.redWins + one.blueWins)
        assertFalse(one.ended)
        for (player in players) player.send(ClientMessage.RequestRematch(player.nextId()))
        val rematch = host.drain().lastOf<ServerMessage.AllianceSnapshot>()
        assertEquals(players[1].playerId, rematch.view.player.currentPlayer.id)
        assertEquals(first.view.player.players, rematch.view.player.players)
        advanceTimeBy(600_000)
        runCurrent()
        val two = checkNotNull(host.drain().lastOf<ServerMessage.RoomState>().series)
        assertEquals(one.id, two.id)
        assertEquals(listOf(first.matchId, rematch.matchId), two.matchIds)
        assertEquals(1, two.redWins)
        assertEquals(1, two.blueWins)
        for (player in players) player.send(ClientMessage.RequestRematch(player.nextId()))
        val third = host.drain().lastOf<ServerMessage.AllianceSnapshot>()
        advanceTimeBy(600_000)
        runCurrent()
        val final = checkNotNull(host.drain().lastOf<ServerMessage.RoomState>().series)
        assertTrue(final.ended)
        assertEquals(listOf(first.matchId, rematch.matchId, third.matchId), final.matchIds)
        assertEquals(2, maxOf(final.redWins, final.blueWins))
        host.send(ClientMessage.RequestRematch(host.nextId()))
        assertEquals(ErrorCodes.INVALID_REQUEST, host.drain().only<ServerMessage.Rejected>().reason)
    }

    @Test
    fun turnAtDeadlineTimesOutBeforeTimerRunsAndNewStateIsPublishedOnce() = runTest {
        val players = readyMatch(server())
        val host = players.first()
        val opening = host.inbox.lastOf<ServerMessage.AllianceSnapshot>()
        advanceTimeBy(60_000)
        host.send(opening.command(host, "at-deadline"))
        runCurrent()
        val traffic = host.drain()
        val advanced = traffic.only<ServerMessage.AllianceSnapshot>()
        assertEquals(1L, advanced.view.stateVersion)
        assertEquals(1, advanced.view.timeouts[host.playerId])
        assertEquals(players[1].playerId, advanced.view.player.currentPlayer.id)
        assertEquals(opening.view.player.chips, advanced.view.player.chips)
        assertEquals(AllianceCommandError.STALE_TURN, traffic.only<ServerMessage.AllianceReceipt>().error)
    }

    @Test
    fun journalRetriesSameWriteBeforePublishingWhileAnotherRoomCanPlay() = runTest {
        val writes = mutableListOf<AllianceJournalWrite>()
        val finishWrite = CompletableDeferred<Unit>()
        var blockedMatch: String? = null
        val journal = object : AllianceJournal {
            override suspend fun write(entry: AllianceJournalWrite) {
                writes += entry
                if (entry.matchId.toString() == blockedMatch && entry.cause == AllianceWriteCause.SUBMIT) {
                    if (writes.count { it.writeId == entry.writeId } == 1) throw SQLTransientConnectionException()
                    finishWrite.await()
                }
            }
        }
        val gameServer = server(journal)
        val firstRoom = readyMatch(gameServer)
        val host = firstRoom.first()
        val initial = host.inbox.lastOf<ServerMessage.AllianceSnapshot>()
        blockedMatch = initial.matchId
        val command = initial.command(host, "pending")
        host.send(command)
        runCurrent()
        assertTrue(host.drain().isEmpty())
        host.drop()
        host.reconnect()
        assertEquals(0L, host.drain().only<ServerMessage.AllianceSnapshot>().view.stateVersion)
        host.send(command.copy(messageId = host.nextId()))
        runCurrent()
        assertTrue(host.drain().none { it is ServerMessage.AllianceReceipt })

        val otherRoom = readyMatch(gameServer)
        val otherHost = otherRoom.first()
        val other = otherHost.inbox.lastOf<ServerMessage.AllianceSnapshot>()
        otherHost.send(other.command(otherHost, "independent"))
        runCurrent()
        assertEquals(1L, otherHost.drain().only<ServerMessage.AllianceSnapshot>().view.stateVersion)

        advanceTimeBy(1_000)
        runCurrent()
        val retries = writes.filter { it.matchId.toString() == blockedMatch && it.cause == AllianceWriteCause.SUBMIT }
        assertEquals(2, retries.size)
        assertEquals(retries.first(), retries.last())
        assertTrue(host.drain().isEmpty())
        finishWrite.complete(Unit)
        runCurrent()
        val committed = host.drain()
        assertEquals(1L, committed.only<ServerMessage.AllianceSnapshot>().view.stateVersion)
        assertEquals(1L, committed.only<ServerMessage.AllianceReceipt>().stateVersion)
    }

    private fun TestScope.server(journal: AllianceJournal? = null) = GameServer(
        backgroundScope, OnlineConfig(rateLimitEnabled = false), testScheduler.timeSource, Random(22), journal,
    )

    private suspend fun TestScope.readyMatch(server: GameServer, bestOfThree: Boolean = false): List<FakeClient> {
        val players = List(4) { FakeClient(server).hello("Seat ${it + 1}") }
        val host = players.first()
        host.send(ClientMessage.CreateRoom(host.nextId(), RoomSettings(
            firstPlayer = FirstPlayer.HOST, alliance = true, bestOfThree = bestOfThree,
        )))
        val code = host.drain().only<ServerMessage.RoomState>().roomCode
        for (player in players.drop(1)) player.send(ClientMessage.JoinRoom(player.nextId(), code))
        for (player in players) {
            val room = player.drain().lastOf<ServerMessage.RoomState>()
            assertEquals(RoomStatus.WAITING, room.status)
            player.send(ClientMessage.AllianceReady(player.nextId(), room.revision, true))
        }
        val room = host.drain().lastOf<ServerMessage.RoomState>()
        host.send(ClientMessage.AllianceStart(host.nextId(), room.revision))
        runCurrent()
        for (player in players) player.drain().only<ServerMessage.AllianceSnapshot>()
        return players
    }

    private fun ServerMessage.AllianceSnapshot.command(actor: FakeClient, id: String): ClientMessage.SubmitAllianceTurn {
        val primary = view.legalPrimaries(contribution = null).firstOrNull()
        val contribution = if (primary == null) view.player.hand.cards.first() else null
        return ClientMessage.SubmitAllianceTurn(
            actor.nextId(), matchId, id, AllianceTurn(view.stateVersion, view.player.turnNumber, contribution, primary),
        )
    }
}
