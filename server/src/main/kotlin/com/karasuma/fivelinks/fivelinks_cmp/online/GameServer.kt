package com.karasuma.fivelinks.fivelinks_cmp.online

import com.karasuma.fivelinks.fivelinks_cmp.database.AllianceJournal
import com.karasuma.fivelinks.fivelinks_cmp.database.AllianceGuest
import com.karasuma.fivelinks.fivelinks_cmp.database.AllianceGuestDirectory
import com.karasuma.fivelinks.fivelinks_cmp.database.AllianceJournalConflict
import com.karasuma.fivelinks.fivelinks_cmp.database.AllianceJournalWrite
import com.karasuma.fivelinks.fivelinks_cmp.database.AllianceWriteCause
import com.karasuma.fivelinks.fivelinks_cmp.database.JournalCommand
import com.karasuma.fivelinks.fivelinks_cmp.database.LeaderboardDatabase
import com.karasuma.fivelinks.fivelinks_cmp.database.PostgresAllianceJournal
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEngine
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEndReason
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEvent
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTransition
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTurnResult
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceCommandError
import com.karasuma.fivelinks.fivelinks_cmp.protocol.allianceViewFor
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameConfig
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameEngine
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.Player
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ClientMessage
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ErrorCodes
import com.karasuma.fivelinks.fivelinks_cmp.protocol.FirstPlayer
import com.karasuma.fivelinks.fivelinks_cmp.protocol.GameEndReason
import com.karasuma.fivelinks.fivelinks_cmp.protocol.GameEvent
import com.karasuma.fivelinks.fivelinks_cmp.protocol.GameResult
import com.karasuma.fivelinks.fivelinks_cmp.protocol.PassReason
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolVersion
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomCloseReason
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomPlayer
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomSettings
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomStatus
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ServerMessage
import com.karasuma.fivelinks.fivelinks_cmp.protocol.viewFor
import com.karasuma.fivelinks.fivelinks_cmp.protocol.publicView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductEvent
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductEventName
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductContext
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.slf4j.LoggerFactory
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random
import kotlin.random.asKotlinRandom
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Runs every online room. The server keeps the full [GameState]; a player only ever
 * receives their own [com.karasuma.fivelinks.fivelinks_cmp.protocol.PlayerView].
 *
 * Every change happens under one lock, so a move, a timer and a disconnect arriving
 * together are applied one after another. Sending never waits on the network: messages
 * are queued on each [ClientConnection].
 */
class GameServer(
    scope: CoroutineScope,
    val config: OnlineConfig = OnlineConfig(),
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    private val random: Random = SecureRandom().asKotlinRandom(),
    private val allianceJournal: AllianceJournal? = null,
    private val leaderboard: LeaderboardDatabase? = null,
) {
    internal val allianceHistory: PostgresAllianceJournal? get() = allianceJournal as? PostgresAllianceJournal
    private val log = LoggerFactory.getLogger(GameServer::class.java)
    val metrics = ServerMetrics()
    val generalRateLimiter = RateLimiter(config.rateLimitPerMinute, windowMillis = 60_000L)
    var isShuttingDown: Boolean = false
        private set

    private val timers = CoroutineScope(
        scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]) +
            CoroutineExceptionHandler { _, error -> log.error("Online timer failed", error) }
    )
    private val mutex = Mutex()
    private val messageIds = AtomicLong()
    private val sessions = mutableMapOf<String, PlayerSession>()
    private val rooms = mutableMapOf<String, GameRoom>()
    private val productEvents = Channel<ProductEvent>(128)

    init {
        timers.launch {
            while (isActive) {
                delay(SWEEP_PERIOD)
                mutex.withLock { sweep() }
            }
        }
        allianceHistory?.let { journal ->
            timers.launch {
                for (event in productEvents) {
                    try {
                        journal.recordProductEvent(event, "server")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        log.warn("Alliance telemetry unavailable ({})", e.javaClass.simpleName)
                    }
                }
            }
            timers.launch {
                while (isActive) {
                    var more = false
                    try {
                        val removed = journal.expireReplays(config.allianceReplayRetentionDays)
                        metrics.allianceReplaysExpired.addAndGet(removed.replaysExpired.toLong())
                        more = removed.replaysExpired == 100 || removed.eventsDeleted == 1000
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        log.warn("Alliance retention failed ({})", e.javaClass.simpleName)
                    }
                    delay(if (more) 1.seconds else 1.hours)
                }
            }
        }
    }

    fun activeRoomCount(): Int = rooms.size
    fun activeSessionCount(): Int = sessions.size

    fun status(): ServerStatusPayload = metrics.toStatus(
        activeRooms = rooms.size,
        activeSessions = sessions.size,
        maxRooms = config.maxRooms,
        maxSessions = config.maxSessions,
        isShuttingDown = isShuttingDown,
    ).copy(allianceHistoryEnabled = allianceHistory != null)

    fun metrics(): ServerMetricsPayload = metrics.toMetrics(
        activeRooms = rooms.size,
        activeSessions = sessions.size,
        maxRooms = config.maxRooms,
        maxSessions = config.maxSessions,
        isShuttingDown = isShuttingDown,
    )

    /** Handles one message from [connection]. */
    suspend fun handle(connection: ClientConnection, message: ClientMessage) {
        if (config.rateLimitEnabled) {
            val key = connection.session?.playerId ?: connection.hashCode().toString()
            if (!generalRateLimiter.tryAcquire(key)) {
                metrics.totalRateLimitHits.incrementAndGet()
                log.warn("Rate limit exceeded for key {} on message {}", key, message::class.simpleName)
                if (message is ClientMessage.SubmitAllianceTurn) {
                    connection.send(message.receipt(AllianceCommandError.RATE_LIMITED))
                } else {
                    connection.send(rejected(ErrorCodes.RATE_LIMITED, "Rate limit exceeded. Please slow down.", message.messageId))
                }
                return
            }
        }

        try {
            val guest = if (message is ClientMessage.Hello) prepareGuest(connection, message) else null
            mutex.withLock {
                dispatch(connection, message, guest)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: java.sql.SQLException) {
            connection.send(rejected(ErrorCodes.SERVER_BUSY, "Guest directory unavailable", message.messageId))
        } catch (e: Exception) {
            log.error("Failed to handle {}", message::class.simpleName, e)
            if (message is ClientMessage.SubmitAllianceTurn) {
                connection.send(message.receipt(AllianceCommandError.INTERNAL_ERROR))
            } else {
                connection.send(rejected(ErrorCodes.INTERNAL_ERROR, "Internal error", message.messageId))
            }
        }
    }

    /** JDBC lookups run outside the registry lock. The final attach checks capacity and the token again. */
    private suspend fun prepareGuest(connection: ClientConnection, hello: ClientMessage.Hello): PlayerSession? {
        val allianceDirectory = allianceJournal as? AllianceGuestDirectory
        val profileDirectory = leaderboard?.takeIf { it.isPersistent }
        if (allianceDirectory == null && profileDirectory == null) return null
        val token = hello.sessionToken
        val shouldLookup = mutex.withLock {
            ProtocolVersion.majorCompatible(hello.protocolVersion) && !isShuttingDown && connection.session == null &&
                sessions.size < config.maxSessions && (token == null || validSessionToken(token) && token !in sessions)
        }
        if (!shouldLookup) return null
        if (token != null) {
            val stored = allianceDirectory?.findGuest(token) ?: profileDirectory?.findGuest(token) ?: return null
            return PlayerSession(stored.id, token, stored.name, timeSource.markNow())
        }
        val session = makeSession(cleanName(hello.playerName))
        val guest = AllianceGuest(session.playerId, session.name)
        allianceDirectory?.registerGuest(guest, session.token)
        profileDirectory?.registerGuest(guest, session.token)
        return session
    }

    /** A frame that is not a [ClientMessage]. */
    fun unreadable(connection: ClientConnection) {
        connection.send(rejected(ErrorCodes.INVALID_REQUEST, "Unreadable message", inReplyTo = null))
    }

    /** The socket behind [connection] has closed. */
    suspend fun disconnected(connection: ClientConnection) {
        mutex.withLock {
            val session = connection.session ?: return
            connection.session = null
            // Already replaced by a newer socket for the same session.
            if (session.connection !== connection) return
            session.connection = null
            session.lastSeen = timeSource.markNow()
            val room = session.room ?: return
            val seat = room.seatOf(session)
            when (room.status) {
                RoomStatus.PLAYING -> startForfeitClock(room, seat)
                RoomStatus.FINISHED -> notifyConnection(room, seat)
                // The host may come back before anyone joins; the room expires otherwise.
                RoomStatus.WAITING -> if (room.settings.alliance) {
                    seat.ready = false
                    room.promoteConnectedHost()
                    room.revision++
                    broadcastRoomState(room)
                } else Unit
            }
        }
    }

    /** Gracefully closes all rooms and notifies clients when the server stops. */
    suspend fun shutdown() {
        mutex.withLock {
            if (isShuttingDown) return
            isShuttingDown = true
            log.info("Server shutting down, closing {} active rooms and {} sessions", rooms.size, sessions.size)
            for (room in rooms.values.toList()) {
                closeRoom(room, RoomCloseReason.SERVER_SHUTDOWN)
            }
            for (session in sessions.values.toList()) {
                session.connection?.close()
            }
            rooms.clear()
            sessions.clear()
        }
        timers.coroutineContext[Job]?.cancel()
        productEvents.close()
        allianceJournal?.close()
    }

    private fun dispatch(connection: ClientConnection, message: ClientMessage, guest: PlayerSession?) {
        when (message) {
            is ClientMessage.Ping -> connection.send(ServerMessage.Pong(nextId(), System.currentTimeMillis()))
            is ClientMessage.Hello -> hello(connection, message, guest)
            else -> {
                val session = connection.session
                if (session == null) {
                    connection.send(rejected(ErrorCodes.INVALID_REQUEST, "Say hello first", message.messageId))
                    return
                }
                val request = Request(connection, session, message.messageId)
                when (message) {
                    is ClientMessage.CreateRoom -> createRoom(request, message.settings)
                    is ClientMessage.JoinRoom -> joinRoom(request, message.roomCode)
                    is ClientMessage.SubmitMove -> submitMove(request, message)
                    is ClientMessage.LeaveRoom -> leaveRoom(request)
                    is ClientMessage.RequestRematch -> requestRematch(request)
                    is ClientMessage.AllianceReady -> setAllianceReady(request, message)
                    is ClientMessage.AllianceSeat -> changeAllianceSeat(request, message)
                    is ClientMessage.AllianceStart -> startAllianceFromLobby(request, message.revision)
                    is ClientMessage.WatchAlliance -> watchAlliance(request, message.roomCode)
                    is ClientMessage.SubmitAllianceTurn -> submitAllianceTurn(request, message)
                    is ClientMessage.Hello, is ClientMessage.Ping -> Unit
                }
            }
        }
    }

    private fun hello(connection: ClientConnection, hello: ClientMessage.Hello, guest: PlayerSession?) {
        if (!ProtocolVersion.majorCompatible(hello.protocolVersion)) {
            val text = "Server speaks ${ProtocolVersion.STRING}, client ${hello.protocolVersion}"
            connection.send(rejected(ErrorCodes.PROTOCOL_VERSION_MISMATCH, text, hello.messageId))
            connection.close()
            return
        }
        if (isShuttingDown) {
            connection.send(rejected(ErrorCodes.SERVER_BUSY, "Server is shutting down for maintenance", hello.messageId))
            connection.close()
            return
        }
        if (connection.session != null) {
            connection.send(rejected(ErrorCodes.INVALID_REQUEST, "Already said hello", hello.messageId))
            return
        }
        val token = hello.sessionToken
        if ((token == null || token !in sessions) && sessions.size >= config.maxSessions) {
            metrics.totalRateLimitHits.incrementAndGet()
            log.warn("Session capacity reached: {}/{}", sessions.size, config.maxSessions)
            connection.send(rejected(ErrorCodes.SERVER_BUSY, "Server session capacity reached", hello.messageId))
            connection.close()
            return
        }

        val session = if (token == null) {
            guest ?: if (allianceJournal is AllianceGuestDirectory) {
                connection.send(rejected(ErrorCodes.SERVER_BUSY, "Guest directory unavailable", hello.messageId))
                return
            } else makeSession(cleanName(hello.playerName))
        } else {
            sessions[token] ?: guest ?: run {
                val text = "Unknown session, say hello without a token"
                connection.send(rejected(ErrorCodes.SESSION_EXPIRED, text, hello.messageId))
                return
            }
        }
        sessions[session.token] = session
        val supportsAlliance = ProtocolVersion.supportsAlliance(hello.protocolVersion)
        val supportsSpectators = ProtocolVersion.supportsSpectators(hello.protocolVersion)
        if (!supportsAlliance && session.room?.settings?.alliance == true) {
            connection.send(rejected(ErrorCodes.PROTOCOL_VERSION_MISMATCH, "Alliance requires protocol 1.2", hello.messageId))
            connection.close()
            return
        }
        // The newest socket wins; an older one for the same session is closed.
        session.connection?.takeIf { it !== connection }?.let { old ->
            old.session = null
            old.close()
        }
        session.connection = connection
        session.supportsAlliance = supportsAlliance
        session.supportsSpectators = supportsSpectators
        if (!supportsSpectators) stopWatching(session)
        if (session.room?.settings?.alliance == true || session.watching != null) {
            metrics.allianceResumes.incrementAndGet()
        }
        connection.session = session
        connection.send(
            ServerMessage.Welcome(nextId(), ProtocolVersion.STRING, session.name, session.playerId, session.token,
                resumedRoom = session.room != null || session.watching != null)
        )
        session.room?.let { room ->
            recordRoomEvent(room, ProductEventName.RECONNECT_COMPLETED)
            val seat = room.seatOf(session)
            seat.forfeitJob?.cancel()
            seat.forfeitJob = null
            seat.forfeitAt = null
            if (room.settings.alliance && room.status == RoomStatus.WAITING) {
                room.promoteConnectedHost()
                room.revision++
                broadcastRoomState(room)
            } else {
                sync(room, seat)
                notifyConnection(room, seat)
                maybeAllianceRematch(room)
            }
        }
        session.watching?.let { connection.send(spectatorSnapshot(it, includeTimeline = true)) }
    }

    private fun createRoom(request: Request, settings: RoomSettings) {
        if (settings.allowSpectators && (!settings.alliance || !request.session.supportsSpectators)) {
            return request.reject(ErrorCodes.INVALID_REQUEST, "Spectators require Alliance and protocol 1.3")
        }
        if (settings.bestOfThree) {
            return request.reject(ErrorCodes.INVALID_REQUEST, "Best-of-three is no longer supported")
        }
        if (settings.alliance && !request.session.supportsAlliance) {
            return request.reject(ErrorCodes.PROTOCOL_VERSION_MISMATCH, "Alliance requires protocol 1.2")
        }
        if (settings.alliance && (settings.sequenceToWin != 2 || !settings.tacticalCrafting)) {
            return request.reject(ErrorCodes.INVALID_REQUEST, "Invalid Alliance rules")
        }
        if (isShuttingDown) {
            return request.reject(ErrorCodes.SERVER_BUSY, "Server is shutting down for maintenance")
        }
        if (rooms.size >= config.maxRooms) {
            metrics.totalRateLimitHits.incrementAndGet()
            log.warn("Room capacity reached: {}/{}", rooms.size, config.maxRooms)
            return request.reject(ErrorCodes.SERVER_BUSY, "Server room capacity reached")
        }
        if (settings.sequenceToWin !in 1..2) {
            return request.reject(ErrorCodes.INVALID_REQUEST, "sequenceToWin must be 1 or 2")
        }
        val session = request.session
        if (!leaveFinishedRoom(session)) {
            return request.reject(ErrorCodes.INVALID_REQUEST, "Leave your current room first")
        }
        var code = RoomCodes.generate(random)
        while (code in rooms) code = RoomCodes.generate(random)
        val room = GameRoom(code, settings)
        stopWatching(session)
        room.seats += Seat(session, Team.BLUE, allianceIndex = if (settings.alliance) 0 else null)
        if (settings.alliance) room.revision++
        session.room = room
        rooms[code] = room
        recordRoomEvent(room, ProductEventName.LOBBY_JOINED)
        metrics.totalRoomsCreated.incrementAndGet()
        room.expiryJob = timers.launch {
            delay(config.waitingRoomTtl)
            mutex.withLock {
                if (rooms[code] === room && room.status == RoomStatus.WAITING && room.journalWrite == null) {
                    closeRoom(room, RoomCloseReason.EXPIRED)
                }
            }
        }
        log.info("Room {} opened by {}", code, session.playerId)
        broadcastRoomState(room)
    }

    private fun joinRoom(request: Request, roomCode: String) {
        val session = request.session
        val code = RoomCodes.normalize(roomCode)
        val current = session.room
        if (current?.code == code) {
            // Already inside (a repeated tap): resend where things stand.
            return sync(current, current.seatOf(session))
        }
        if (!leaveFinishedRoom(session)) {
            return request.reject(ErrorCodes.INVALID_REQUEST, "Leave your current room first")
        }
        val room = rooms[code] ?: return request.reject(ErrorCodes.ROOM_NOT_FOUND, "No room with code $code")
        if (room.settings.alliance && !session.supportsAlliance) {
            return request.reject(ErrorCodes.PROTOCOL_VERSION_MISMATCH, "Alliance requires protocol 1.2")
        }
        if (room.status != RoomStatus.WAITING || room.seats.size >= room.capacity || room.journalWrite != null) {
            return request.reject(ErrorCodes.ROOM_FULL, "Room $code is full")
        }
        stopWatching(session)
        if (room.settings.alliance) {
            val index = (0 until room.capacity).first { candidate -> room.seats.none { it.allianceIndex == candidate } }
            room.seats += Seat(session, Team.RED, allianceIndex = index)
            session.room = room
            recordRoomEvent(room, ProductEventName.LOBBY_JOINED)
            return allianceRosterChanged(room)
        }
        room.expiryJob?.cancel()
        room.expiryJob = null
        room.seats += Seat(session, Team.RED)
        session.room = room
        log.info("{} joined room {}", session.playerId, code)

        val (host, guest) = room.seats
        val first = when (room.settings.firstPlayer) {
            FirstPlayer.HOST -> host
            FirstPlayer.GUEST -> guest
            FirstPlayer.RANDOM -> if (random.nextBoolean()) host else guest
        }
        startGame(room, first)
    }

    private fun submitMove(request: Request, message: ClientMessage.SubmitMove) {
        val room = request.session.room ?: return request.reject(ErrorCodes.NOT_IN_ROOM, "Not in a room")
        val state = room.game
        if (room.status != RoomStatus.PLAYING || state == null) {
            return request.reject(ErrorCodes.INVALID_REQUEST, "No game in progress")
        }
        val playerId = request.session.playerId
        if (message.turnNumber != state.turnNumber) {
            return request.reject(ErrorCodes.STALE_TURN, "Turn ${message.turnNumber} is over")
        }
        if (state.currentPlayer.id != playerId) {
            return request.reject(ErrorCodes.NOT_YOUR_TURN, "It's not your turn")
        }
        if (message.move.playerId != playerId) {
            return request.reject(ErrorCodes.ILLEGAL_MOVE, "That move belongs to another player")
        }
        val next = GameEngine.applyMove(state, message.move).getOrElse {
            return request.reject(ErrorCodes.ILLEGAL_MOVE, it.message ?: "Illegal move")
        }
        val moverTeam = state.currentPlayer.team
        val opponentChipsBefore = state.chips.chips.values.count { it != moverTeam }
        val opponentChipsAfter = next.chips.chips.values.count { it != moverTeam }
        val removedOpponentChips = (opponentChipsBefore - opponentChipsAfter).coerceAtLeast(0)
        if (removedOpponentChips > 0) {
            room.snipesByPlayer[playerId] = (room.snipesByPlayer[playerId] ?: 0) + removedOpponentChips
        }
        metrics.totalMovesSubmitted.incrementAndGet()
        advance(room, next, listOf(GameEvent.MovePlayed(playerId, message.move)))
    }

    private fun waitingAllianceRoom(request: Request, revision: Long): GameRoom? {
        val room = request.session.room
        if (room == null || !room.settings.alliance || room.status != RoomStatus.WAITING) {
            request.reject(ErrorCodes.INVALID_REQUEST, "No Alliance lobby")
            return null
        }
        if (room.journalWrite != null) {
            request.reject(ErrorCodes.SERVER_BUSY, "Alliance match is being saved")
            return null
        }
        if (revision != room.revision) {
            request.reject(ErrorCodes.STALE_TURN, "Alliance lobby has changed")
            request.connection.send(roomState(room))
            return null
        }
        return room
    }

    private fun setAllianceReady(request: Request, message: ClientMessage.AllianceReady) {
        val room = waitingAllianceRoom(request, message.revision) ?: return
        val seat = room.seatOf(request.session)
        if (seat.ready != message.ready) {
            seat.ready = message.ready
            room.revision++
            broadcastRoomState(room)
        } else request.connection.send(roomState(room))
    }

    private fun changeAllianceSeat(request: Request, message: ClientMessage.AllianceSeat) {
        val room = waitingAllianceRoom(request, message.revision) ?: return
        val seat = room.seatOf(request.session)
        if (message.seatIndex == seat.allianceIndex) {
            request.connection.send(roomState(room))
            return
        }
        if (message.seatIndex !in 0 until room.capacity || room.seats.any { it.allianceIndex == message.seatIndex }) {
            return request.reject(ErrorCodes.INVALID_REQUEST, "Alliance seat is unavailable")
        }
        seat.allianceIndex = message.seatIndex
        allianceRosterChanged(room)
    }

    private fun allianceRosterChanged(room: GameRoom) {
        if (room.status == RoomStatus.WAITING) room.promoteConnectedHost()
        room.revision++
        room.seats.forEach { it.ready = false }
        broadcastRoomState(room)
    }

    private fun startAllianceFromLobby(request: Request, revision: Long) {
        val room = waitingAllianceRoom(request, revision) ?: return
        if (room.host?.session !== request.session || room.seats.size != room.capacity ||
            room.seats.any { !it.ready || !it.connected }
        ) return request.reject(ErrorCodes.INVALID_REQUEST, "Alliance needs a host and four connected, ready players")
        val first = when (room.settings.firstPlayer) {
            FirstPlayer.HOST -> checkNotNull(room.host?.allianceIndex)
            FirstPlayer.GUEST -> room.seats.first { it !== room.host }.allianceIndex!!
            FirstPlayer.RANDOM -> random.nextInt(room.capacity)
        }
        startAlliance(room, first)
    }

    private fun startAlliance(room: GameRoom, firstIndex: Int) {
        val seats = room.seats.sortedBy { it.allianceIndex }
        val players = seats.map { Player(it.session.playerId, it.session.name, it.team) }
        val transition = AllianceEngine.start(players, random.nextLong(), firstSeat = firstIndex)
        val matchId = UUID.randomUUID()
        persistAlliance(room, AllianceJournalWrite(
            matchId, room.code, AllianceWriteCause.START, expectedVersion = null,
            state = transition.match, events = transition.events,
        )) {
            publishAllianceStart(room, firstIndex, matchId, transition)
        }
    }

    private fun publishAllianceStart(
        room: GameRoom, firstIndex: Int, matchId: UUID, transition: AllianceTransition,
    ) {
        room.expiryJob?.cancel()
        room.expiryJob = null
        room.commands.keys.removeAll { it.matchId != room.matchId }
        room.matchId = matchId.toString()
        room.alliance = transition.match
        room.publicTimeline = emptyList()
        room.gameNumber++
        room.firstPlayerId = transition.match.game.players[firstIndex].id
        room.status = RoomStatus.PLAYING
        room.revision++
        room.seats.forEach { it.wantsRematch = false }
        startAllianceClock(room)
        broadcastRoomState(room)
        publishAlliance(room, transition.events)
        room.seats.filterNot { it.connected }.forEach { startForfeitClock(room, it) }
    }

    private fun submitAllianceTurn(request: Request, message: ClientMessage.SubmitAllianceTurn) {
        fun sendError(reason: AllianceCommandError, version: Long? = null) = request.connection.send(
            message.receipt(reason, version),
        )
        if (message.commandId.length !in 1..64 || !message.commandId.all { it.isLetterOrDigit() || it in "-_" }) {
            return sendError(AllianceCommandError.INVALID_COMMAND_ID)
        }
        val room = request.session.room?.takeIf { it.settings.alliance }
            ?: return sendError(AllianceCommandError.NOT_A_PARTICIPANT)
        val key = AllianceCommandKey(request.session.playerId, message.matchId, message.commandId)
        room.commands[key]?.let { lookup ->
            if (lookup.turn != message.turn) return sendError(AllianceCommandError.COMMAND_ID_REUSED)
            request.connection.send(lookup.receipt.copy(messageId = request.messageId))
            return
        }
        if (room.matchId != message.matchId) return sendError(AllianceCommandError.MATCH_MISMATCH)
        val current = checkNotNull(room.alliance)
        room.journalWrite?.let { write ->
            val command = write.command
            if (command?.actorId == key.playerId && command.commandId == key.commandId) {
                if (command.turn != message.turn) sendError(AllianceCommandError.COMMAND_ID_REUSED)
                // The pending receipt will be sent to this player's live socket after commit.
                return
            }
            return sendError(AllianceCommandError.STORAGE_BUSY, current.stateVersion)
        }
        if (room.commands.keys.count { it.playerId == key.playerId && it.matchId == key.matchId } >= MAX_ALLIANCE_COMMANDS) {
            return sendError(AllianceCommandError.COMMAND_LIMIT, current.stateVersion)
        }
        if (room.turnEndsAt?.let { it <= timeSource.markNow() } == true) {
            timeoutAlliance(room, current.stateVersion)
            if (room.journalWrite != null) return sendError(AllianceCommandError.STORAGE_BUSY, current.stateVersion)
        }
        val authoritative = checkNotNull(room.alliance)
        val result = AllianceEngine.submit(authoritative, key.playerId, message.turn)
        val receipt = when (result) {
            is AllianceTurnResult.Rejected -> ServerMessage.AllianceReceipt(
                request.messageId, key.matchId, key.commandId, authoritative.stateVersion, AllianceCommandError.valueOf(result.reason.name),
            )
            is AllianceTransition -> ServerMessage.AllianceReceipt(
                request.messageId, key.matchId, key.commandId, result.match.stateVersion,
            )
        }
        val accepted = result as? AllianceTransition
        persistAlliance(room, AllianceJournalWrite(
            UUID.fromString(key.matchId), room.code, AllianceWriteCause.SUBMIT, authoritative.stateVersion,
            state = accepted?.match, events = accepted?.events.orEmpty(), actorId = key.playerId,
            command = JournalCommand(key.playerId, key.commandId, message.turn, checkNotNull(receipt.stateVersion), receipt.error),
        )) {
            room.commands[key] = RecordedAllianceCommand(message.turn, receipt)
            if (accepted != null) {
                metrics.totalMovesSubmitted.incrementAndGet()
                commitAlliance(room, accepted)
            }
            request.session.connection?.send(receipt)
        }
    }

    private fun ClientMessage.SubmitAllianceTurn.receipt(error: AllianceCommandError, version: Long? = null) =
        ServerMessage.AllianceReceipt(messageId, matchId, commandId, version, error)

    private fun startAllianceClock(room: GameRoom) {
        room.turnJob?.cancel()
        val matchId = checkNotNull(room.matchId)
        val version = checkNotNull(room.alliance).stateVersion
        room.turnEndsAt = timeSource.markNow() + config.turnTime
        room.turnJob = timers.launch {
            delay(config.turnTime)
            mutex.withLock {
                if (room.matchId == matchId && room.status == RoomStatus.PLAYING) timeoutAlliance(room, version)
            }
        }
    }

    private fun timeoutAlliance(room: GameRoom, version: Long) {
        if (room.journalWrite != null) return
        val match = checkNotNull(room.alliance)
        val timeout = AllianceEngine.timeout(match, version) as? AllianceTransition ?: return
        val transition = if (timeout.match.game.winner != null && room.seats.none { it.connected }) {
            AllianceEngine.abandon(match) as AllianceTransition
        } else timeout
        persistAllianceTransition(
            room, transition, if (transition === timeout) AllianceWriteCause.TIMEOUT else AllianceWriteCause.ALL_AWAY,
            match.game.currentPlayer.id,
        )
    }

    private fun persistAllianceTransition(
        room: GameRoom, transition: AllianceTransition, cause: AllianceWriteCause,
        actorId: String?, afterCommit: () -> Unit = {},
    ) {
        persistAlliance(room, AllianceJournalWrite(
            UUID.fromString(checkNotNull(room.matchId)), room.code, cause,
            checkNotNull(room.alliance).stateVersion, transition.match, transition.events, actorId,
        )) {
            commitAlliance(room, transition)
            afterCommit()
        }
    }

    /** One outstanding write per room. JDBC work never holds the registry mutex. */
    private fun persistAlliance(room: GameRoom, entry: AllianceJournalWrite, afterCommit: () -> Unit) {
        val journal = allianceJournal
        if (journal == null) {
            afterCommit()
            return
        }
        check(room.journalWrite == null)
        room.journalWrite = entry
        timers.launch {
            val started = timeSource.markNow()
            var retrySeconds = 1
            while (isActive) {
                try {
                    journal.write(entry)
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: AllianceJournalConflict) {
                    mutex.withLock {
                        if (rooms[room.code] === room && room.journalWrite === entry) {
                            log.error("Alliance journal conflict for match {}", entry.matchId)
                            closeRoom(room, RoomCloseReason.SERVER_SHUTDOWN)
                        }
                    }
                    return@launch
                } catch (e: Exception) {
                    metrics.allianceJournalRetries.incrementAndGet()
                    log.warn("Alliance journal write for match {} failed ({}), retrying", entry.matchId, e.javaClass.simpleName)
                    delay(retrySeconds.seconds)
                    retrySeconds = (retrySeconds * 2).coerceAtMost(15)
                }
            }
            if (!isActive) return@launch
            metrics.allianceJournalCommits.incrementAndGet()
            metrics.allianceJournalCommitMillis.addAndGet(started.elapsedNow().inWholeMilliseconds)
            mutex.withLock {
                if (rooms[room.code] !== room || room.journalWrite !== entry || isShuttingDown) return@withLock
                room.journalWrite = null
                afterCommit()
                processDeferredAllianceActions(room)
            }
        }
    }

    private fun processDeferredAllianceActions(room: GameRoom) {
        while (room.journalWrite == null && room.deferredAllianceLeaves.isNotEmpty()) {
            val session = room.deferredAllianceLeaves.first()
            room.deferredAllianceLeaves.remove(session)
            if (session.room === room) leaveSeat(room, room.seatOf(session))
        }
        if (room.status != RoomStatus.PLAYING || room.journalWrite != null) return
        val now = timeSource.markNow()
        val expired = room.seats.firstOrNull { !it.connected && it.forfeitAt?.let { at -> at <= now } == true }
        if (expired != null) forfeit(room, expired, GameEndReason.FORFEIT_DISCONNECTED)
        else if (room.turnEndsAt?.let { it <= now } == true) timeoutAlliance(room, checkNotNull(room.alliance).stateVersion)
    }

    private fun commitAlliance(room: GameRoom, transition: AllianceTransition) {
        room.alliance = transition.match
        if (transition.match.game.isGameOver) {
            room.turnJob?.cancel()
            room.turnJob = null
            room.turnEndsAt = null
            room.status = RoomStatus.FINISHED
            room.revision++
            room.seats.forEach { seat ->
                seat.forfeitJob?.cancel()
                seat.forfeitJob = null
                seat.forfeitAt = null
            }
            metrics.totalGamesFinished.incrementAndGet()
            broadcastRoomState(room)
        } else startAllianceClock(room)
        publishAlliance(room, transition.events)
    }

    private fun publishAlliance(room: GameRoom, events: List<AllianceEvent>) {
        room.publicTimeline = (room.publicTimeline + events).takeLast(24)
        for (seat in room.seats) seat.session.connection?.send(allianceSnapshot(room, seat, events))
        publishSpectators(room, events)
    }

    private fun recordRoomEvent(room: GameRoom, name: ProductEventName) {
        if (allianceHistory == null || !room.settings.alliance) return
        val event = ProductEvent(UUID.randomUUID().toString(), name, ProductContext.LIVE,
            PostgresAllianceJournal.serverBuildId, room.matchId ?: room.code)
        if (!productEvents.trySend(event).isSuccess) log.warn("Alliance telemetry queue is full")
    }

    private fun watchAlliance(request: Request, roomCode: String) {
        val session = request.session
        if (!session.supportsSpectators) {
            return request.reject(ErrorCodes.PROTOCOL_VERSION_MISMATCH, "Spectators require protocol 1.3")
        }
        if (session.room != null) return request.reject(ErrorCodes.INVALID_REQUEST, "Leave your current room first")
        val room = rooms[RoomCodes.normalize(roomCode)]?.takeIf { it.settings.allowSpectators }
            ?: return request.reject(ErrorCodes.ROOM_NOT_FOUND, "Room does not allow spectators")
        if (session.watching !== room && room.spectators.size >= config.maxAllianceSpectators) {
            return request.reject(ErrorCodes.ROOM_FULL, "Spectator seats are full")
        }
        stopWatching(session)
        session.watching = room
        room.spectators += session
        metrics.allianceSpectatorJoins.incrementAndGet()
        request.connection.send(spectatorSnapshot(room, includeTimeline = true))
    }

    private fun stopWatching(session: PlayerSession) {
        session.watching?.spectators?.remove(session)
        session.watching = null
    }

    private fun publishSpectators(room: GameRoom, events: List<AllianceEvent> = emptyList()) {
        if (room.spectators.isEmpty()) return
        val message = spectatorSnapshot(room, events)
        for (spectator in room.spectators) spectator.connection?.send(message)
    }

    private fun spectatorSnapshot(
        room: GameRoom, events: List<AllianceEvent> = emptyList(), includeTimeline: Boolean = false,
    ) =
        ServerMessage.AllianceSpectator(
            nextId(), room.code, room.status, publicRoster(room), room.matchId, room.alliance?.publicView(),
            turnTimeLeftMs(room), events, room.publicTimeline.takeIf { includeTimeline },
        )

    private fun allianceSnapshot(room: GameRoom, seat: Seat, events: List<AllianceEvent> = emptyList()) =
        ServerMessage.AllianceSnapshot(
            nextId(), room.code, checkNotNull(room.matchId),
            checkNotNull(room.alliance).allianceViewFor(seat.session.playerId), turnTimeLeftMs(room), events,
        )

    private fun leaveRoom(request: Request) {
        if (request.session.watching != null) return stopWatching(request.session)
        val room = request.session.room ?: return request.reject(ErrorCodes.NOT_IN_ROOM, "Not in a room")
        if (room.journalWrite != null) {
            room.deferredAllianceLeaves += request.session
            return
        }
        leaveSeat(room, room.seatOf(request.session))
    }

    private fun leaveSeat(room: GameRoom, seat: Seat) {
        if (room.status == RoomStatus.PLAYING) {
            forfeit(room, seat, GameEndReason.FORFEIT_LEFT) { removeSeat(room, seat) }
        } else removeSeat(room, seat)
    }

    private fun requestRematch(request: Request) {
        val room = request.session.room ?: return request.reject(ErrorCodes.NOT_IN_ROOM, "Not in a room")
        if (room.status != RoomStatus.FINISHED) {
            return request.reject(ErrorCodes.INVALID_REQUEST, "The game is not over")
        }
        if (room.seats.size < room.capacity) {
            return request.reject(ErrorCodes.INVALID_REQUEST, "Your opponent has left")
        }
        val rematchSeat = room.seatOf(request.session)
        if (!rematchSeat.wantsRematch) recordRoomEvent(room, ProductEventName.REMATCH_REQUESTED)
        rematchSeat.wantsRematch = true
        if (room.settings.alliance) {
            room.revision++
            if (!maybeAllianceRematch(room)) broadcastRoomState(room)
            return
        }
        if (room.seats.all { it.wantsRematch }) {
            // Whoever moved second last time starts the rematch.
            startGame(room, room.seats.first { it.session.playerId != room.firstPlayerId })
        } else {
            broadcastRoomState(room)
        }
    }

    private fun maybeAllianceRematch(room: GameRoom): Boolean {
        if (!room.settings.alliance || room.journalWrite != null ||
            room.status != RoomStatus.FINISHED || room.seats.size != room.capacity ||
            room.seats.any { !it.wantsRematch || !it.connected }
        ) return false
        val first = room.seats.first { it.session.playerId == room.firstPlayerId }
        startAlliance(room, (checkNotNull(first.allianceIndex) + 1) % room.capacity)
        return true
    }

    private fun startGame(room: GameRoom, first: Seat) {
        val players = (listOf(first) + room.seats.filter { it !== first }).map {
            Player(id = it.session.playerId, name = it.session.name, team = it.team)
        }
        val gameConfig = GameConfig(
            playerCount = players.size,
            teamsByPlayerIndex = players.map { it.team },
            sequenceToWin = room.settings.sequenceToWin,
            seed = random.nextLong(),
            enableTacticalCrafting = room.settings.tacticalCrafting,
        )
        room.game = GameEngine.initialize(gameConfig, players)
        room.gameNumber++
        room.firstPlayerId = first.session.playerId
        room.status = RoomStatus.PLAYING
        room.result = null
        room.snipesByPlayer.clear()
        room.seats.forEach { it.wantsRematch = false }
        startTurnClock(room)
        broadcastRoomState(room)
        for (seat in room.seats) seat.session.connection?.send(snapshot(room, seat))
        // Someone who dropped while the room was waiting starts the game away.
        room.seats.filterNot { it.connected }.forEach { startForfeitClock(room, it) }
        log.info("Room {} game {} started, {} moves first", room.code, room.gameNumber, first.session.playerId)
    }

    /** Applies the turn rules after a move or a pass, then tells both players. */
    private fun advance(room: GameRoom, next: GameState, events: List<GameEvent>) {
        val skipped = GameEngine.skipStuckTurns(next)
        val state = skipped.state
        room.game = state
        val allEvents = events + skipped.passed.map { GameEvent.TurnPassed(it, PassReason.NO_LEGAL_MOVES) }
        if (!state.isGameOver) startTurnClock(room)
        for (seat in room.seats) {
            val view = state.viewFor(seat.session.playerId)
            val timeLeft = if (state.isGameOver) 0 else turnTimeLeftMs(room)
            seat.session.connection?.send(ServerMessage.StateUpdate(nextId(), view, allEvents, timeLeft))
        }
        if (state.isGameOver) {
            val reason = if (state.winner != null) GameEndReason.COMPLETED_SEQUENCES else GameEndReason.DRAW_NO_MOVES
            finishGame(room, GameResult(state.winner, reason))
        }
    }

    private fun startTurnClock(room: GameRoom) {
        room.turnJob?.cancel()
        val gameNumber = room.gameNumber
        val turn = room.game?.turnNumber ?: return
        room.turnEndsAt = timeSource.markNow() + config.turnTime
        room.turnJob = timers.launch {
            delay(config.turnTime)
            mutex.withLock {
                val state = room.game
                if (state != null && room.status == RoomStatus.PLAYING && room.gameNumber == gameNumber &&
                    state.turnNumber == turn
                ) {
                    val passed = GameEvent.TurnPassed(state.currentPlayer.id, PassReason.TIMEOUT)
                    advance(room, GameEngine.advanceTurn(state), listOf(passed))
                }
            }
        }
    }

    private fun startForfeitClock(room: GameRoom, seat: Seat) {
        seat.forfeitJob?.cancel()
        val gameNumber = room.gameNumber
        seat.forfeitAt = timeSource.markNow() + config.reconnectGrace
        seat.forfeitJob = timers.launch {
            delay(config.reconnectGrace)
            mutex.withLock {
                if (room.status == RoomStatus.PLAYING && room.gameNumber == gameNumber &&
                    !seat.connected && seat in room.seats
                ) {
                    forfeit(room, seat, GameEndReason.FORFEIT_DISCONNECTED)
                }
            }
        }
        notifyConnection(room, seat)
    }

    private fun forfeit(room: GameRoom, loser: Seat, reason: GameEndReason, afterCommit: () -> Unit = {}) {
        val alliance = room.alliance
        if (alliance != null) {
            if (room.journalWrite != null) return
            val disconnected = reason == GameEndReason.FORFEIT_DISCONNECTED
            val allAway = disconnected && room.seats.none { it.connected }
            val result = if (allAway) AllianceEngine.abandon(alliance)
            else AllianceEngine.forfeit(alliance, loser.session.playerId, disconnected)
            val cause = when {
                allAway -> AllianceWriteCause.ALL_AWAY
                disconnected -> AllianceWriteCause.DISCONNECT
                else -> AllianceWriteCause.SURRENDER
            }
            if (result is AllianceTransition) persistAllianceTransition(room, result, cause, loser.session.playerId, afterCommit)
            return
        }
        val winner = opposingTeam(room.seats.map { it.team }, loser.team)
        // Record the result on the game too, so every view of it reads as over.
        room.game = room.game?.copy(winner = winner)
        finishGame(room, GameResult(winner, reason))
        afterCommit()
    }

    private fun finishGame(room: GameRoom, result: GameResult) {
        metrics.totalGamesFinished.incrementAndGet()
        room.turnJob?.cancel()
        room.turnJob = null
        room.turnEndsAt = null
        for (seat in room.seats) {
            seat.forfeitJob?.cancel()
            seat.forfeitJob = null
            seat.forfeitAt = null
        }
        room.status = RoomStatus.FINISHED
        room.result = result
        for (seat in room.seats) seat.session.connection?.send(ServerMessage.GameOver(nextId(), result))
        broadcastRoomState(room)
        recordVerified1v1Result(room, result)

        log.info("Room {} game {} over: {} ({})", room.code, room.gameNumber, result.winner ?: "draw", result.reason)
    }

    private fun recordVerified1v1Result(room: GameRoom, result: GameResult) {
        val db = leaderboard ?: return
        if (room.settings.alliance || room.seats.size != 2) return
        val game = room.game
        val outcomes = room.seats.map { seat ->
            val isDraw = result.winner == null
            val isWin = result.winner == seat.team
            val ratingDelta = when {
                isDraw -> VERIFIED_DRAW_DELTA
                isWin -> VERIFIED_WIN_DELTA
                else -> VERIFIED_LOSS_DELTA
            }
            val sequencesDelta = game?.sequencesOf(seat.team) ?: 0
            val snipesDelta = room.snipesByPlayer[seat.session.playerId] ?: 0
            VerifiedSeatOutcome(
                playerId = seat.session.playerId,
                playerName = seat.session.name,
                ratingDelta = ratingDelta,
                isWin = isWin,
                sequencesDelta = sequencesDelta,
                snipesDelta = snipesDelta,
            )
        }
        timers.launch(Dispatchers.IO) {
            for (outcome in outcomes) {
                try {
                    db.recordMatchOutcome(
                        playerId = outcome.playerId,
                        playerName = outcome.playerName,
                        ratingDelta = outcome.ratingDelta,
                        isWin = outcome.isWin,
                        sequencesDelta = outcome.sequencesDelta,
                        snipesDelta = outcome.snipesDelta,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    log.warn("Failed to record verified 1v1 leaderboard outcome ({})", e.javaClass.simpleName)
                }
            }
        }
    }

    /** Frees [session] for another room: leaving a finished room is implied, an active one is not. */
    private fun leaveFinishedRoom(session: PlayerSession): Boolean {
        val room = session.room ?: return true
        if (room.status != RoomStatus.FINISHED || room.journalWrite != null) return false
        removeSeat(room, room.seatOf(session))
        return true
    }

    private fun removeSeat(room: GameRoom, seat: Seat) {
        seat.forfeitJob?.cancel()
        room.seats.remove(seat)
        seat.session.room = null
        if (room.seats.isEmpty()) removeRoom(room)
        else if (room.settings.alliance) allianceRosterChanged(room)
        else broadcastRoomState(room)
    }

    private fun closeRoom(room: GameRoom, reason: RoomCloseReason) {
        for (seat in room.seats) {
            seat.session.connection?.send(ServerMessage.RoomClosed(nextId(), room.code, reason))
        }
        log.info("Room {} closed: {}", room.code, reason)
        removeRoom(room, reason)
    }

    private fun removeRoom(room: GameRoom, reason: RoomCloseReason = RoomCloseReason.MATCH_CLOSED) {
        room.turnJob?.cancel()
        room.expiryJob?.cancel()
        for (seat in room.seats) {
            seat.forfeitJob?.cancel()
            seat.session.room = null
        }
        room.seats.clear()
        for (spectator in room.spectators.toList()) {
            spectator.connection?.send(ServerMessage.RoomClosed(nextId(), room.code, reason))
            stopWatching(spectator)
        }
        rooms.remove(room.code)
    }

    /** Forgets finished rooms everyone walked away from, and sessions nobody uses any more. */
    private fun sweep() {
        val now = timeSource.markNow()
        rooms.values
            .filter { room ->
                room.status == RoomStatus.FINISHED && room.journalWrite == null && room.seats.none { it.connected } &&
                    room.seats.all { it.session.lastSeen + config.reconnectGrace <= now }
            }
            .forEach { removeRoom(it) }
        sessions.values.filter { it.watching != null && it.connection == null && it.lastSeen + config.reconnectGrace <= now }
            .forEach(::stopWatching)
        sessions.values.removeAll {
            it.connection == null && it.room == null && it.lastSeen + config.idleSessionTtl <= now
        }
        if (config.rateLimitEnabled) {
            generalRateLimiter.cleanup()
        }
    }

    /** Sends [seat]'s player everything they need to show the room as it is now. */
    private fun sync(room: GameRoom, seat: Seat) {
        val connection = seat.session.connection ?: return
        connection.send(roomState(room))
        if (room.status == RoomStatus.WAITING) return
        if (room.settings.alliance) connection.send(allianceSnapshot(room, seat))
        else connection.send(snapshot(room, seat))
        room.result?.let { connection.send(ServerMessage.GameOver(nextId(), it)) }
        for (other in room.seats) {
            if (other !== seat && !other.connected) connection.send(connectionNotice(other))
        }
    }

    /** Tells the others in [room] that [seat]'s player dropped or came back. */
    private fun notifyConnection(room: GameRoom, seat: Seat) {
        if (room.settings.alliance) {
            room.revision++
            broadcastRoomState(room)
        }
        for (other in room.seats) {
            if (other !== seat) other.session.connection?.send(connectionNotice(seat))
        }
    }

    private fun connectionNotice(seat: Seat) = ServerMessage.PlayerConnection(
        nextId(),
        seat.session.playerId,
        seat.connected,
        forfeitInMs = if (seat.connected) null else seat.forfeitAt?.let(::millisUntil),
    )

    private fun broadcastRoomState(room: GameRoom) {
        for (seat in room.seats) seat.session.connection?.send(roomState(room))
        publishSpectators(room)
    }

    private fun publicRoster(room: GameRoom) = room.seats.sortedBy { it.allianceIndex }.map {
        RoomPlayer(it.session.playerId, it.session.name, it.team, it.connected, it.wantsRematch, it.allianceIndex, it.ready)
    }

    private fun roomState(room: GameRoom) = ServerMessage.RoomState(
        nextId(),
        room.code,
        room.settings,
        room.status,
        publicRoster(room),
        hostPlayerId = if (room.settings.alliance) room.host?.session?.playerId else null,
        revision = room.revision,
    )

    private fun snapshot(room: GameRoom, seat: Seat): ServerMessage.GameSnapshot {
        val state = checkNotNull(room.game)
        val view = state.viewFor(seat.session.playerId)
        return ServerMessage.GameSnapshot(nextId(), room.code, state.board, view, turnTimeLeftMs(room))
    }

    private fun turnTimeLeftMs(room: GameRoom): Long = room.turnEndsAt?.let(::millisUntil) ?: 0

    private fun millisUntil(mark: ComparableTimeMark): Long =
        (mark - timeSource.markNow()).inWholeMilliseconds.coerceAtLeast(0)

    private fun makeSession(name: String): PlayerSession {
        val persistent = allianceJournal is AllianceGuestDirectory || leaderboard?.isPersistent == true
        return PlayerSession(
            playerId = if (persistent) "p_${UUID.randomUUID()}" else "p_" + randomString(8),
            token = if (persistent) UUID.randomUUID().toString().replace("-", "") else randomString(32),
            name = name,
            lastSeen = timeSource.markNow(),
        )
    }

    private fun validSessionToken(token: String) = token.length == 32 && token.all { it in ID_ALPHABET }

    private fun randomString(length: Int): String = buildString(length) {
        repeat(length) { append(ID_ALPHABET[random.nextInt(ID_ALPHABET.length)]) }
    }

    private fun cleanName(raw: String): String = raw
        .filterNot { it.isISOControl() }
        .trim()
        .replace(WHITESPACE, " ")
        .take(MAX_NAME_LENGTH)
        .trim()
        .ifEmpty { DEFAULT_NAME }

    private fun rejected(reason: ErrorCodes, text: String, inReplyTo: String?) =
        ServerMessage.Rejected(nextId(), reason, text, inReplyTo)

    private fun nextId(): String = "s${messageIds.incrementAndGet()}"

    private inner class Request(
        val connection: ClientConnection,
        val session: PlayerSession,
        val messageId: String,
    ) {
        fun reject(reason: ErrorCodes, text: String) = connection.send(rejected(reason, text, messageId))
    }

    private data class VerifiedSeatOutcome(
        val playerId: String,
        val playerName: String,
        val ratingDelta: Int,
        val isWin: Boolean,
        val sequencesDelta: Int,
        val snipesDelta: Int,
    )

    private companion object {
        const val VERIFIED_WIN_DELTA = 25
        const val VERIFIED_LOSS_DELTA = -15
        const val VERIFIED_DRAW_DELTA = 5
        const val MAX_ALLIANCE_COMMANDS = 512
        const val MAX_NAME_LENGTH = 20
        const val DEFAULT_NAME = "Người chơi"
        const val ID_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"
        val SWEEP_PERIOD = 30.seconds
        val WHITESPACE = Regex("\\s+")
    }
}
