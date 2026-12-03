package com.karasuma.fivelinks.fivelinks_cmp.online

import com.karasuma.fivelinks.fivelinks_cmp.database.LeaderboardDatabase
import com.karasuma.fivelinks.fivelinks_cmp.database.PostgresAllianceJournal
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import kotlinx.serialization.encodeToString
import com.karasuma.fivelinks.fivelinks_cmp.ai.AiFacadeService
import com.karasuma.fivelinks.fivelinks_cmp.domain.Board
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTurn
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameEngine
import com.karasuma.fivelinks.fivelinks_cmp.domain.PlayerId
import com.karasuma.fivelinks.fivelinks_cmp.module
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ClientMessage
import com.karasuma.fivelinks.fivelinks_cmp.protocol.FirstPlayer
import com.karasuma.fivelinks.fivelinks_cmp.protocol.GameResult
import com.karasuma.fivelinks.fivelinks_cmp.protocol.PlayerView
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomSettings
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ServerMessage
import com.karasuma.fivelinks.fivelinks_cmp.protocol.toGameState
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.server.testing.testApplication
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class OnlineWebSocketTest {

    @Test
    fun realNetworkRoundTripPersistsResultsAndRematchesAfterReconnect() = runBlocking {
        val configured = System.getenv("ALLIANCE_TEST_JDBC_URL")
        assumeTrue("An isolated loopback PostgreSQL test instance is required", configured != null)
        val url = checkNotNull(configured)
        require(Regex("jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/[a-zA-Z0-9_]+").matches(url))
        val journal = PostgresAllianceJournal.open(url, System.getenv("ALLIANCE_TEST_DATABASE_USER") ?: "alliance_test",
            System.getenv("ALLIANCE_TEST_DATABASE_PASSWORD"))
        val config = OnlineConfig(port = 0, host = "127.0.0.1", rateLimitEnabled = false)
        val server = embeddedServer(Netty, host = config.host, port = config.port) {
            module(AiFacadeService(neural = null), config, GameServer(this, config, random = Random(731), allianceJournal = journal),
                LeaderboardDatabase(inMemoryOnly = true))
        }.start(wait = false)
        val port = server.engine.resolvedConnectors().first().port
        val httpBase = "http://127.0.0.1:$port"
        val client = HttpClient(OkHttp) { install(WebSockets) }
        val sockets = mutableListOf<DefaultClientWebSocketSession>()
        val latencies = mutableListOf<Double>()
        try {
            withTimeout(180.seconds) {
                suspend fun connect(name: String, token: String? = null): Bot {
                    val socket = client.webSocketSession("ws://127.0.0.1:$port/ws")
                    sockets += socket
                    return Bot(name, 0).also { it.connect(socket, token) }
                }
                val players = (0..3).map { connect("Network$it") }.toMutableList()
                val host = players.first()
                host.send(ClientMessage.CreateRoom(host.nextId(), RoomSettings(
                    alliance = true, allowSpectators = true, firstPlayer = FirstPlayer.HOST,
                )))
                var lobby = host.receive<ServerMessage.RoomState>()
                for (player in players.drop(1)) {
                    player.send(ClientMessage.JoinRoom(player.nextId(), lobby.roomCode))
                    lobby = host.receive<ServerMessage.RoomState>()
                }
                for (player in players) {
                    player.send(ClientMessage.AllianceReady(player.nextId(), lobby.revision, true))
                    lobby = host.receive<ServerMessage.RoomState>()
                }
                host.send(ClientMessage.AllianceStart(host.nextId(), lobby.revision))
                var snapshots = players.map { it.receive<ServerMessage.AllianceSnapshot>() }
                val matchId = snapshots.first().matchId
                val spectator = connect("NetworkViewer")
                spectator.send(ClientMessage.WatchAlliance(spectator.nextId(), lobby.roomCode))
                assertEquals(0L, spectator.receive<ServerMessage.AllianceSpectator>().view?.stateVersion)
                val originalId = players[2].playerId
                val token = players[2].sessionToken
                sockets[2].close()
                players[2] = connect("Network2", token)
                assertEquals(originalId, players[2].playerId)
                assertEquals(0L, players[2].receive<ServerMessage.AllianceSnapshot>().view.stateVersion)

                var lastActor = host
                var turns = 0
                while (!snapshots.first().view.player.isGameOver && turns < 400) {
                    val actorIndex = players.indexOfFirst { it.playerId == snapshots.first().view.player.currentPlayer.id }
                    val actor = players[actorIndex]
                    val own = snapshots[actorIndex].view
                    val contribution = if (turns == 0 && own.canContribute()) own.player.hand.cards.first() else null
                    val primary = own.legalPrimaries(contribution).firstOrNull()
                    val support = contribution ?: if (primary == null) own.player.hand.cards.first() else null
                    val command = ClientMessage.SubmitAllianceTurn(actor.nextId(), matchId, "network-turn-$turns",
                        AllianceTurn(own.stateVersion, own.player.turnNumber, support, primary))
                    val started = System.nanoTime()
                    actor.send(command)
                    snapshots = players.map { player ->
                        var next = player.receive<ServerMessage.AllianceSnapshot>()
                        while (next.view.stateVersion <= own.stateVersion) next = player.receive()
                        next
                    }
                    assertEquals(null, actor.receive<ServerMessage.AllianceReceipt>().error)
                    var public = spectator.receive<ServerMessage.AllianceSpectator>()
                    while (checkNotNull(public.view).stateVersion <= own.stateVersion) public = spectator.receive()
                    assertEquals(snapshots.first().view.player.chips, public.view?.chips)
                    latencies += (System.nanoTime() - started) / 1_000_000.0
                    if (turns == 0) {
                        actor.send(command)
                        assertEquals(null, actor.receive<ServerMessage.AllianceReceipt>().error)
                    }
                    lastActor = actor
                    turns++
                }
                val final = snapshots.first().view
                assertTrue(final.player.isGameOver)
                assertNotNull(final.player.winner)
                val checkpoints = journal.readCheckpoints(java.util.UUID.fromString(matchId))
                assertEquals(final.stateVersion, checkpoints.last().state.stateVersion)
                assertEquals(final.player.chips, checkpoints.last().state.game.chips)
                assertEquals(1L, journal.stats(lastActor.playerId).wins)
                assertEquals(HttpStatusCode.OK, client.get("$httpBase/api/alliance/stats/${lastActor.playerId}").status)
                assertEquals(HttpStatusCode.NotFound, client.get("$httpBase/api/alliance/replays/$matchId").status)
                assertEquals(HttpStatusCode.NotFound, client.get("$httpBase/api/alliance/challenges/$matchId").status)
                for (player in players) player.send(ClientMessage.RequestRematch(player.nextId()))
                for (player in players) {
                    var rematch = player.receive<ServerMessage.AllianceSnapshot>()
                    while (rematch.matchId == matchId) rematch = player.receive()
                    assertEquals(0L, rematch.view.stateVersion)
                    assertEquals(players.map { it.playerId }.toSet(), rematch.view.player.players.map { it.id }.toSet())
                }
                val sorted = latencies.sorted()
                fun percentile(p: Double) = sorted[((sorted.size - 1) * p).toInt()]
                println("Loopback PostgreSQL + Netty, 4 players + spectator, $turns turns, RTT ms p50=${percentile(.5)}, p95=${percentile(.95)}, p99=${percentile(.99)}")
            }
        } finally {
            sockets.forEach { it.close() }
            client.close()
            server.stop(gracePeriodMillis = 0, timeoutMillis = 2000)
        }
    }

    @Test
    fun fourAllianceSocketsFinishADealAndShareOnlyPublicChanges() = testApplication {
        application { module(AiFacadeService(neural = null), database = LeaderboardDatabase(inMemoryOnly = true)) }
        val client = createClient { install(WebSockets) }
        withTimeout(60.seconds) {
            val sockets = mutableListOf<DefaultClientWebSocketSession>()
            try {
                val players = List(4) { index ->
                    val socket = client.webSocketSession("/ws")
                    sockets += socket
                    Bot("Seat$index", seed = index.toLong()).also { it.connect(socket) }
                }
                val host = players.first()
                host.send(ClientMessage.CreateRoom(host.nextId(), RoomSettings(
                    firstPlayer = FirstPlayer.HOST, alliance = true, allowSpectators = true,
                )))
                var lobby = host.receive<ServerMessage.RoomState>()
                for ((index, player) in players.drop(1).withIndex()) {
                    player.send(ClientMessage.JoinRoom(player.nextId(), lobby.roomCode))
                    lobby = host.receive<ServerMessage.RoomState>()
                    assertEquals(index + 2, lobby.players.size)
                }
                for ((index, player) in players.withIndex()) {
                    player.send(ClientMessage.AllianceReady(player.nextId(), lobby.revision, true))
                    lobby = host.receive<ServerMessage.RoomState>()
                    assertEquals(index + 1, lobby.players.count { it.ready })
                }
                host.send(ClientMessage.AllianceStart(host.nextId(), lobby.revision))
                val initial = players.map { it.receive<ServerMessage.AllianceSnapshot>() }
                val first = initial.first()
                val spectatorSocket = client.webSocketSession("/ws")
                sockets += spectatorSocket
                val spectator = Bot("Viewer", seed = 5).also { it.connect(spectatorSocket) }
                spectator.send(ClientMessage.JoinRoom(spectator.nextId(), lobby.roomCode))
                assertEquals(com.karasuma.fivelinks.fivelinks_cmp.protocol.ErrorCodes.ROOM_FULL,
                    spectator.receive<ServerMessage.Rejected>().reason)
                spectator.send(ClientMessage.WatchAlliance(spectator.nextId(), lobby.roomCode))
                val public = spectator.receive<ServerMessage.AllianceSpectator>()
                assertEquals(first.view.player.chips, assertNotNull(public.view).chips)
                assertEquals(4, public.players.size)
                val publicJson = ProtocolJson.encodeToString<ServerMessage>(public)
                for (field in listOf("hand", "hands", "deck", "seed", "sessionToken", "ownHand", "viewerId")) {
                    assertFalse("\"$field\"" in publicJson)
                }
                val contribution = first.view.player.hand.cards.first { card ->
                    first.view.legalPrimaries(card).isNotEmpty()
                }
                val primary = first.view.legalPrimaries(contribution).first()
                spectator.send(ClientMessage.SubmitAllianceTurn(
                    spectator.nextId(), first.matchId, "spectator-turn", AllianceTurn(0, 0, contribution, primary),
                ))
                assertNotNull(spectator.receive<ServerMessage.AllianceReceipt>().error)
                host.send(ClientMessage.SubmitAllianceTurn(
                    host.nextId(), first.matchId, "first-turn", AllianceTurn(0, 0, contribution, primary),
                ))
                val advanced = players.map { it.receive<ServerMessage.AllianceSnapshot>() }
                assertEquals(null, host.receive<ServerMessage.AllianceReceipt>().error)
                assertEquals(contribution, advanced.first().view.reserves.values.single().card)
                val publicAdvanced = spectator.receive<ServerMessage.AllianceSpectator>()
                assertEquals(1L, assertNotNull(publicAdvanced.view).stateVersion)
                assertEquals(advanced.first().view.reserves, publicAdvanced.view?.reserves)
                spectator.send(ClientMessage.LeaveRoom(spectator.nextId()))
                for ((index, update) in advanced.withIndex()) {
                    assertEquals(1L, update.view.stateVersion)
                    assertEquals(players[1].playerId, update.view.player.currentPlayer.id)
                    assertEquals(players[index].playerId, update.view.player.viewerId)
                    assertEquals(if (index == 0) 5 else 6, update.view.player.hand.size)
                    assertEquals(advanced.first().view.player.chips, update.view.player.chips)
                }
                var snapshots = advanced
                var turns = 1
                while (!snapshots.first().view.player.isGameOver && turns < 300) {
                    val actorIndex = players.indexOfFirst { it.playerId == snapshots.first().view.player.currentPlayer.id }
                    val actor = players[actorIndex]
                    val own = snapshots[actorIndex]
                    val action = own.view.legalPrimaries(null).firstOrNull()
                    val card = if (action == null) own.view.player.hand.cards.first() else null
                    actor.send(ClientMessage.SubmitAllianceTurn(
                        actor.nextId(), own.matchId, "turn-${++turns}",
                        AllianceTurn(own.view.stateVersion, own.view.player.turnNumber, card, action),
                    ))
                    snapshots = players.map { it.receive<ServerMessage.AllianceSnapshot>() }
                    assertEquals(null, actor.receive<ServerMessage.AllianceReceipt>().error)
                }
                val final = snapshots.first().view
                assertTrue(final.player.isGameOver)
                for (snapshot in snapshots) {
                    assertEquals(final.endReason, snapshot.view.endReason)
                    assertEquals(final.player.chips, snapshot.view.player.chips)
                    assertEquals(final.player.winner, snapshot.view.player.winner)
                }
            } finally {
                for (socket in sockets) socket.close()
            }
        }
    }

    @Test
    fun twoPlayers_finishAWholeGameOverWebSockets() = testApplication {
        application { module(AiFacadeService(neural = null), database = LeaderboardDatabase(inMemoryOnly = true)) }
        val client = createClient { install(WebSockets) }
        val host = Bot("Host", seed = 1)
        val guest = Bot("Guest", seed = 2)
        val roomCode = CompletableDeferred<String>()

        withTimeout(60.seconds) {
            coroutineScope {
                launch {
                    client.webSocket("/ws") {
                        host.connect(this)
                        host.send(ClientMessage.CreateRoom(host.nextId(), RoomSettings(firstPlayer = FirstPlayer.HOST)))
                        roomCode.complete(host.receive<ServerMessage.RoomState>().roomCode)
                        host.playToTheEnd()
                    }
                }
                launch {
                    client.webSocket("/ws") {
                        guest.connect(this)
                        guest.send(ClientMessage.JoinRoom(guest.nextId(), roomCode.await()))
                        guest.playToTheEnd()
                    }
                }
            }
        }

        val result = assertNotNull(host.result)
        assertEquals(result, guest.result)
        assertTrue(host.movesPlayed > 0 && guest.movesPlayed > 0)
        assertEquals(host.lastView?.chips, guest.lastView?.chips)
        assertTrue(host.lastView?.isGameOver == true)
        // Nobody was ever sent the deck or another player's hand.
        for (frame in host.frames + guest.frames) {
            assertFalse("\"deck\"" in frame, frame)
            assertFalse("\"hands\"" in frame, frame)
        }
    }

    /** Plays random legal moves, chosen only from what the server lets it see. */
    private class Bot(val name: String, seed: Long) {
        private val random = Random(seed)
        private lateinit var socket: DefaultClientWebSocketSession
        private var ids = 0
        private var board: Board? = null
        lateinit var playerId: PlayerId
        lateinit var sessionToken: String
        var lastView: PlayerView? = null
        var result: GameResult? = null
        var movesPlayed = 0
        val frames = mutableListOf<String>()

        fun nextId(): String = "$name-${++ids}"

        suspend fun connect(session: DefaultClientWebSocketSession, token: String? = null) {
            socket = session
            send(ClientMessage.Hello(nextId(), playerName = name, sessionToken = token))
            val welcome = receive<ServerMessage.Welcome>()
            playerId = welcome.playerId
            sessionToken = welcome.sessionToken
        }

        suspend fun send(message: ClientMessage) {
            socket.send(Frame.Text(ProtocolJson.encodeToString(ClientMessage.serializer(), message)))
        }

        suspend fun next(): ServerMessage {
            val text = (socket.incoming.receive() as Frame.Text).readText()
            frames += text
            return ProtocolJson.decodeFromString(ServerMessage.serializer(), text)
        }

        /** Skips ahead to the next message of type [T]. */
        suspend inline fun <reified T : ServerMessage> receive(): T {
            while (true) {
                val message = next()
                if (message is T) return message
            }
        }

        suspend fun playToTheEnd() {
            while (result == null) {
                when (val message = next()) {
                    is ServerMessage.GameSnapshot -> {
                        board = message.board
                        lastView = message.view
                    }
                    is ServerMessage.StateUpdate -> lastView = message.view
                    is ServerMessage.GameOver -> result = message.result
                    is ServerMessage.Rejected -> error("$name was refused: ${message.reason} ${message.message}")
                    else -> continue
                }
                val view = lastView ?: continue
                if (result == null && !view.isGameOver && view.currentPlayer.id == playerId) {
                    val moves = GameEngine.legalMoves(view.toGameState(checkNotNull(board)), playerId)
                    send(ClientMessage.SubmitMove(nextId(), moves.random(random), view.turnNumber))
                    movesPlayed++
                }
            }
        }
    }
}
