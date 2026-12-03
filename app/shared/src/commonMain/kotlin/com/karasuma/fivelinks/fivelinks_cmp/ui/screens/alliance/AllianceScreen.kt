package com.karasuma.fivelinks.fivelinks_cmp.ui.screens.alliance

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.karasuma.fivelinks.fivelinks_cmp.PlatformBackHandler
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEndReason
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEngine
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEvent
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceMatch
import com.karasuma.fivelinks.fivelinks_cmp.domain.AlliancePrimary
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceScenarios
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTransition
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceTurn
import com.karasuma.fivelinks.fivelinks_cmp.domain.BoardPosition
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.Deck
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.Move
import com.karasuma.fivelinks.fivelinks_cmp.domain.Player
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.domain.TeamReserve
import com.karasuma.fivelinks.fivelinks_cmp.online.ConnectionState
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineSession
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineState
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ALLIANCE_ROOM_SIZE
import com.karasuma.fivelinks.fivelinks_cmp.protocol.toGameState
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.BoardGrid
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.BoOCartoucheButton
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.ChipView
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.ChuDauScreenFrame
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.HandCardView
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.MessageBox
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainPlaqueStyle
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainRelaySaucer
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainScoreRail
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainSurfacePanel
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.displayName
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.porcelainName
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.tuQuyName
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMist
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.VanhNauSoCoLa
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.primaryColor
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.chudau_hero_plate
import kotlin.random.Random
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

private val seats = listOf(
    Player("a1", "Son 1", Team.RED), Player("b1", "Lam 1", Team.BLUE),
    Player("a2", "Son 2", Team.RED), Player("b2", "Lam 2", Team.BLUE),
)

@Composable
fun AllianceScreen(active: Boolean, onExit: () -> Unit) {
    var match by remember { mutableStateOf<AllianceMatch?>(null) }
    var firstSeat by remember { mutableStateOf(0) }
    var demo by remember { mutableStateOf(false) }
    var revealedVersion by remember { mutableStateOf<Long?>(null) }
    var confirmExit by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateAsState()
    val foreground = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) revealedVersion = null
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    fun start(isDemo: Boolean) {
        demo = isDemo
        revealedVersion = null
        match = if (isDemo) AllianceScenarios.doubleSequence(seats)
        else AllianceEngine.start(seats, Random.nextLong(), firstSeat).match
    }

    val current = match
    val inProgress = current != null && !current.game.isGameOver
    val requestExit = { if (inProgress) confirmExit = true else onExit() }
    PlatformBackHandler(enabled = active, onBack = requestExit)

    ChuDauScreenFrame {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AllianceTopHeading(
                    title = "Liên Minh 2v2",
                    subtitle = if (current == null) "ĐỒNG MÔN 2V2 · ĐĨA TRÀ TIẾP SỨC" else "VÁN CỤC BỘ · 4 NGHỆ NHÂN",
                    onBack = requestExit
                )

                if (current == null) {
                    Spacer(Modifier.height(4.dp))
                    Image(
                        painter = painterResource(Res.drawable.chudau_hero_plate),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(172.dp)
                    )
                    PorcelainSurfacePanel {
                        Text(
                            text = "Quy Tắc Đồng Môn",
                            fontFamily = ChuDauCalligraphyFont,
                            fontSize = 21.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "• 4 người chuyền máy: Son 1 → Lam 1 → Son 2 → Lam 2 (2 mạch thắng).",
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "• Góp 1 thẻ lên Đĩa Trà để đồng đội phối Phóng Bút hoặc Rạn Men.",
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    BoOCartoucheButton(
                        title = "Bắt Đầu Ván 4 Người",
                        subtitle = "Chuyền máy · 2 mạch thắng",
                        style = PorcelainPlaqueStyle.COBALT_PRIMARY,
                        onClick = { start(isDemo = false) }
                    )
                    BoOCartoucheButton(
                        title = "Tập Ghép Tiếp Sức",
                        subtitle = "Thế cờ mẫu · Kết 2 mạch",
                        style = PorcelainPlaqueStyle.IVORY_SECONDARY,
                        onClick = { start(isDemo = true) }
                    )
                } else {
                    val game = current.game
                    val actor = game.currentPlayer
                    if (demo) {
                        ChuDauNoticeStrip(
                            text = "Gợi ý: Chọn 9 Hoa Mai + Tiếp Sức 9 Tán Tùng → đặt hàng 5 cột 5."
                        )
                    }

                    PorcelainScoreRail(
                        blueScore = game.sequencesOf(Team.BLUE),
                        redScore = game.sequencesOf(Team.RED),
                        targetSequences = 2,
                        clockLabel = "${game.deck.size} thẻ"
                    )

                    AllianceRelaySaucerStrip(
                        players = game.players,
                        reserves = current.reserves,
                        handCountOf = { member -> game.handOf(member).size }
                    )

                    val revealed = active && foreground && !confirmExit && revealedVersion == current.stateVersion
                    when {
                        game.isGameOver -> {
                            AllianceBoard(game)
                            PorcelainSurfacePanel {
                                Text(
                                    text = game.winner?.let { "Xưởng ${it.displayName()} toàn thắng!" } ?: "Hòa trận",
                                    fontFamily = ChuDauCalligraphyFont,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = game.winner?.primaryColor() ?: MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = endLabel(current.endReason),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(12.dp))
                                BoOCartoucheButton(
                                    title = if (demo) "LÀM LẠI BÀI TẬP" else "TÁI ĐẤU",
                                    style = PorcelainPlaqueStyle.COBALT_PRIMARY,
                                    onClick = {
                                        if (!demo) firstSeat = (firstSeat + 1) % seats.size
                                        start(isDemo = demo)
                                    }
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                        !revealed -> {
                            PorcelainSurfacePanel {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ChipView(team = actor.team, animateIn = false, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Chuyền máy cho ${actor.name}",
                                        fontFamily = ChuDauCalligraphyFont,
                                        fontSize = 22.sp,
                                        lineHeight = 28.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Thẻ trên tay đang úp kín.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(12.dp))
                                BoOCartoucheButton(
                                    title = "Mở Thẻ Của ${actor.name}",
                                    style = PorcelainPlaqueStyle.COBALT_PRIMARY,
                                    enabled = active && foreground && !confirmExit,
                                    onClick = { revealedVersion = current.stateVersion }
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            AllianceBoard(game)
                        }
                        else -> {
                            TurnBadgeHeader(turn = game.turnNumber + 1, actor = actor)
                            AllianceTurnPanel(
                                game, current.stateVersion,
                                mayContribute = AllianceEngine.canContribute(current, actor.id),
                                canSupportPass = { AllianceEngine.canSupportPass(current, actor.id) },
                                legalPrimaries = { AllianceEngine.legalPrimaries(current, actor.id, it) },
                            ) {
                                val accepted = if (match === current && revealedVersion == current.stateVersion) {
                                    AllianceEngine.submit(current, actor.id, it) as? AllianceTransition
                                } else null
                                if (accepted != null) {
                                    revealedVersion = null
                                    match = accepted.match
                                }
                                accepted != null
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
    if (confirmExit) {
        MessageBox(
            title = "Rời ván Liên Minh?",
            message = "Ván cục bộ này sẽ kết thúc.",
            confirmText = "Rời ván",
            dismissText = "Chơi tiếp",
            onConfirm = { revealedVersion = null; onExit() },
            onDismiss = { confirmExit = false },
        )
    }
}

@Composable
internal fun OnlineAllianceScreen(state: OnlineState, session: OnlineSession, onExit: () -> Unit, onReplay: (String) -> Unit) {
    val alliance = state.alliance ?: return
    val snapshot = alliance.snapshot
    val view = snapshot.view
    val player = view.player
    val game = remember(view) { player.toGameState(view.board) }
    val room = state.room
    val deadline = alliance.turnEndsAt
    var secondsLeft by remember(deadline) { mutableStateOf(snapshot.turnTimeLeftMs / 1000) }
    var confirmExit by remember { mutableStateOf(false) }
    val requestExit = { if (game.isGameOver) onExit() else confirmExit = true }
    PlatformBackHandler(onBack = requestExit)

    LaunchedEffect(deadline) {
        if (deadline == null) return@LaunchedEffect
        while (true) {
            secondsLeft = ((-deadline.elapsedNow()).inWholeMilliseconds + 999).coerceAtLeast(0) / 1000
            if (secondsLeft == 0L) break
            delay(250)
        }
    }
    val connected = state.connection is ConnectionState.Connected && !state.allianceResyncing

    ChuDauScreenFrame {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AllianceTopHeading(
                    title = "Liên Minh · ${snapshot.roomCode}",
                    subtitle = "PHÒNG TRỰC TUYẾN 2v2",
                    onBack = requestExit
                )

                val series = room?.series
                if (series != null) AllianceSeriesScore(series)

                PorcelainScoreRail(
                    blueScore = game.sequencesOf(Team.BLUE),
                    redScore = game.sequencesOf(Team.RED),
                    targetSequences = 2,
                    clockLabel = "${secondsLeft}s · ${player.deckSize} thẻ"
                )

                AllianceRelaySaucerStrip(
                    players = game.players,
                    reserves = view.reserves,
                    handCountOf = { member -> player.handSizes.getValue(member.id) },
                    isConnected = { member -> room?.players?.any { it.playerId == member.id && it.connected } == true }
                )

                if (!connected) ChuDauNoticeStrip("Đang kết nối lại với xưởng chủ…")
                state.error?.let {
                    Text(it, color = TamThaiSon, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                if (state.pendingAlliance != null) ChuDauNoticeStrip("Đang xác nhận nước đi với máy chủ…")

                when {
                    game.isGameOver -> {
                        AllianceBoard(game)
                        PorcelainSurfacePanel {
                            Text(
                                text = game.winner?.let { "Xưởng ${it.displayName()} chiến thắng!" }
                                    ?: if (view.endReason == AllianceEndReason.ABANDONED) "Ván đấu đã hủy" else "Hòa trận",
                                fontFamily = ChuDauCalligraphyFont,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = game.winner?.primaryColor() ?: MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = endLabel(view.endReason),
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                            val players = room?.players.orEmpty()
                            val waiting = players.any { it.playerId == player.viewerId && it.wantsRematch }
                            if (series?.ended != true) {
                                BoOCartoucheButton(
                                    title = if (waiting) "CHỜ ĐỒNG MÔN (${players.count { it.wantsRematch }}/4)" else if (series != null) "VÁN TIẾP THEO" else "TÁI ĐẤU",
                                    style = PorcelainPlaqueStyle.COBALT_PRIMARY,
                                    enabled = connected && !waiting && players.size == ALLIANCE_ROOM_SIZE,
                                    onClick = session::requestRematch,
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                            BoOCartoucheButton(
                                title = "XEM LẠI TRẬN (REPLAY)",
                                style = PorcelainPlaqueStyle.IVORY_SECONDARY,
                                onClick = { onReplay(snapshot.matchId) }
                            )
                            series?.matchIds?.dropLast(1)?.takeLast(6)?.forEachIndexed { index, id ->
                                TextButton(
                                    onClick = { onReplay(id) },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text("Replay ván ${series.matchIds.size - minOf(series.matchIds.size, 7) + index + 1}")
                                }
                            }
                        }
                    }
                    else -> {
                        TurnBadgeHeader(turn = game.turnNumber + 1, actor = game.currentPlayer, secondsLeft = secondsLeft)
                        if (game.currentPlayer.id == player.viewerId && connected && !confirmExit) {
                            key(snapshot.matchId, view.stateVersion) {
                                AllianceTurnPanel(
                                    game, view.stateVersion, view.canContribute(), view::canSupportPass, view::legalPrimaries,
                                    enabled = state.pendingAlliance == null && secondsLeft > 0,
                                    submit = session::submitAlliance,
                                )
                            }
                        } else {
                            AllianceBoard(game)
                            Row(
                                Modifier.fillMaxWidth().widthIn(max = 500.dp).horizontalScroll(rememberScrollState()).padding(top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            ) {
                                player.hand.cards.forEach { card ->
                                    HandCardView(card, isSelected = false, width = 50.dp, enabled = false)
                                }
                            }
                        }
                    }
                }
                AllianceTimeline(game.players, snapshot.events.filter {
                    it is AllianceEvent.ContributionPlaced || it is AllianceEvent.SupportConsumed ||
                        it is AllianceEvent.SupportReturned || it is AllianceEvent.SequenceCompleted
                })
                Spacer(Modifier.height(8.dp))
            }
        }
    }
    if (confirmExit) {
        MessageBox(
            title = "Rời ván Liên Minh?",
            message = "Xưởng của bạn sẽ bị xử thua nếu rời ván đang chơi.",
            confirmText = "Rời ván",
            dismissText = "Chơi tiếp",
            onConfirm = onExit,
            onDismiss = { confirmExit = false },
        )
    }
}

@Composable
private fun AllianceTopHeading(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    val isNight = FiveLinksTheme.colors.isNight
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = ChuDauCalligraphyFont,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Normal,
                color = if (isNight) MenTroTrauLight else CobaltInkDeep
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onBack) {
            Text(
                text = "Quay lại",
                fontFamily = ChuDauCalligraphyFont,
                fontSize = 19.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Normal,
                color = if (isNight) CobaltMist else CobaltInkDeep
            )
        }
    }
}

@Composable
private fun TurnBadgeHeader(
    turn: Int,
    actor: Player,
    secondsLeft: Long? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, actor.team.primaryColor().copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        ChipView(team = actor.team, animateIn = false, modifier = Modifier.size(18.dp))
        Text(
            text = buildString {
                append("Lượt $turn: ${actor.name}")
                if (secondsLeft != null) append(" (${secondsLeft}s)")
            },
            fontFamily = ChuDauCalligraphyFont,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ChuDauNoticeStrip(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, VanhNauSoCoLa.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    )
}

/**
 * Displays both teams' **Đĩa Trà Tiếp Sức** (`PorcelainRelaySaucer`) side-by-side
 * with member hand counts and contributor attribution.
 */
@Composable
private fun AllianceRelaySaucerStrip(
    players: List<Player>,
    reserves: Map<Team, TeamReserve>,
    handCountOf: (Player) -> Int,
    isConnected: ((Player) -> Boolean)? = null,
) {
    val grouped = players.groupBy { it.team }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        grouped.forEach { (team, members) ->
            val reserve = reserves[team]
            val giverName = reserve?.let { r -> members.firstOrNull { it.id == r.contributorId }?.name }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, team.primaryColor().copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChipView(team = team, animateIn = false, modifier = Modifier.size(15.dp))
                    Text(
                        text = "Xưởng ${team.displayName()}",
                        fontFamily = ChuDauCalligraphyFont,
                        fontSize = 18.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Normal,
                        color = team.primaryColor()
                    )
                }

                PorcelainRelaySaucer(
                    card = reserve?.card,
                    diameter = 104.dp,
                    label = if (giverName != null) "$giverName góp" else "TIẾP SỨC"
                )

                val roster = members.joinToString(" · ") { m ->
                    val offline = if (isConnected != null && !isConnected(m)) " (mất mạng)" else ""
                    "${m.name}$offline: ${handCountOf(m)}"
                }
                Text(
                    text = roster,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
internal fun AllianceTurnPanel(
    game: GameState,
    stateVersion: Long,
    mayContribute: Boolean,
    canSupportPass: () -> Boolean,
    legalPrimaries: (Card?) -> List<AlliancePrimary>,
    enabled: Boolean = true,
    submit: (AllianceTurn) -> Boolean,
) {
    val actor = game.currentPlayer
    val hand = game.handOf(actor).cards
    var contributedIndex by remember { mutableStateOf<Int?>(null) }
    var selected by remember { mutableStateOf(emptySet<Int>()) }
    var kind by remember { mutableStateOf<PrimaryKind?>(null) }
    var position by remember { mutableStateOf<BoardPosition?>(null) }
    var rejected by remember { mutableStateOf(false) }
    var confirmWipe by remember { mutableStateOf(false) }
    val contribution = contributedIndex?.let(hand::get)
    val primaryOptions = remember(game, contribution) { legalPrimaries(contribution) }
    val selectedCards = selected.map(hand::get).groupingBy { it }.eachCount()
    val choices = primaryOptions.filter { it.ownCards().groupingBy { card -> card }.eachCount() == selectedCards }
    val kinds = choices.map { it.kind() }.distinct()
    val currentKind = kind?.takeIf { it in kinds } ?: kinds.singleOrNull()
    val targets = choices.filter { it.kind() == currentKind }
    val primary = targets.firstOrNull { it.position() == position }
    val supportPass = contribution != null && remember(game) { canSupportPass() }
    fun commitDraft() {
        rejected = !submit(AllianceTurn(stateVersion, game.turnNumber, contribution, primary))
    }

    AllianceBoard(
        game,
        placements = targets.filter { it.kind().placesChip }.mapNotNull { it.position() }.toSet(),
        removals = targets.filter { it.kind().removesChip }.mapNotNull { it.position() }.toSet(),
        chosen = position,
        onTarget = { target -> if (enabled && targets.any { it.position() == target }) position = target },
    )
    Row(
        Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .horizontalScroll(rememberScrollState())
            .padding(top = 18.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        hand.forEachIndexed { index, card ->
            HandCardView(
                card = card,
                isSelected = index in selected,
                width = 52.dp,
                enabled = enabled && index != contributedIndex
            ) {
                selected = if (index in selected) selected - index else selected + index
                kind = null
                position = null
                rejected = false
            }
        }
    }
    if (contribution != null) {
        TextButton(enabled = enabled, onClick = {
            contributedIndex = null
            kind = null
            position = null
        }) {
            Text(
                "Bỏ thẻ góp Đĩa Tiếp Sức (${contribution.rank.porcelainName()} ${contribution.suit.tuQuyName()})",
                color = TamThaiSon,
                fontWeight = FontWeight.SemiBold
            )
        }
    } else if (mayContribute) {
        TextButton(
            enabled = enabled && selected.size == 1,
            onClick = {
                contributedIndex = selected.single()
                selected = emptySet()
                kind = null
                position = null
            },
        ) {
            Text(
                "Đặt thẻ đang chọn lên Đĩa Tiếp Sức",
                color = if (enabled && selected.size == 1) CobaltMid else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
        }
    }
    if (kinds.isNotEmpty()) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            kinds.forEach { option ->
                FilterChip(
                    selected = currentKind == option,
                    enabled = enabled,
                    onClick = { kind = option; position = null },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CobaltMid,
                        selectedLabelColor = MenTroTrauLight
                    ),
                    label = { Text(option.label, fontSize = 12.sp) },
                )
            }
        }
    }
    if (rejected) Text("Nước đi không hợp lệ. Hãy chọn lại.", color = TamThaiSon, fontSize = 12.sp)
    val needsTarget = currentKind?.let { it.placesChip || it.removesChip } == true
    val confirm = when {
        supportPass -> "GÓP THẺ & NHƯỜNG LƯỢT"
        position != null && primary != null -> {
            val target = requireNotNull(position)
            "CHỐT NƯỚC · HÀNG ${target.row + 1}, CỘT ${target.column + 1}"
        }
        needsTarget -> "CHỌN Ô TRÊN ĐĨA SỨ"
        else -> "CHỐT LƯỢT"
    }
    BoOCartoucheButton(
        title = confirm,
        style = if (currentKind == PrimaryKind.WIPE) PorcelainPlaqueStyle.CINNABAR_ACCENT else PorcelainPlaqueStyle.COBALT_PRIMARY,
        enabled = enabled && (primary != null || supportPass),
        onClick = {
            if (currentKind == PrimaryKind.WIPE) confirmWipe = true else commitDraft()
        },
    )
    if (confirmWipe) {
        MessageBox(
            title = "Kích hoạt Hỏa Biến?",
            message = "Bạn sẽ dùng 5 thẻ liền mạch đã chọn để quét sạch toàn bộ quân và mạch của xưởng đối thủ.",
            confirmText = "Kích hoạt Hỏa Biến",
            dismissText = "Chọn lại",
            onConfirm = { confirmWipe = false; commitDraft() },
            onDismiss = { confirmWipe = false },
        )
    }
}

@Composable
internal fun AllianceBoard(
    game: GameState,
    placements: Set<BoardPosition> = emptySet(),
    removals: Set<BoardPosition> = emptySet(),
    chosen: BoardPosition? = null,
    onTarget: ((BoardPosition) -> Unit)? = null,
    playMoveEffects: Boolean = true,
) {
    val board = remember(game) {
        game.copy(hands = emptyMap(), deck = Deck(emptyList()), config = game.config.copy(seed = 0))
    }
    BoardGrid(
        board, placements, removals, onTarget ?: {}, Modifier.widthIn(max = 520.dp).fillMaxWidth(),
        guidedPosition = chosen, interactive = onTarget != null, playMoveEffects = playMoveEffects,
    )
}

private enum class PrimaryKind(val label: String, val placesChip: Boolean = false, val removesChip: Boolean = false) {
    PLACE("Điểm men", placesChip = true),
    REMOVE("Rạn men gỡ quân", removesChip = true),
    SWAP("Đổi thẻ hết ô"),
    CRAFT_PLACE("Phối Men hợp đôi", placesChip = true),
    CRAFT_REMOVE("Phối Men liền mạch", removesChip = true),
    WIPE("Hỏa Biến"),
    SUPPORT_PLACE("Tiếp Sức điểm men", placesChip = true),
    SUPPORT_REMOVE("Tiếp Sức gỡ quân", removesChip = true),
}

private fun AlliancePrimary.kind(): PrimaryKind = when (this) {
    is AlliancePrimary.TeamCraftPlace -> PrimaryKind.SUPPORT_PLACE
    is AlliancePrimary.TeamCraftRemove -> PrimaryKind.SUPPORT_REMOVE
    is AlliancePrimary.Personal -> when (move) {
        is Move.Place -> PrimaryKind.PLACE
        is Move.Remove -> PrimaryKind.REMOVE
        is Move.SwapDeadCard -> PrimaryKind.SWAP
        is Move.CraftPlace -> PrimaryKind.CRAFT_PLACE
        is Move.CraftRemove -> PrimaryKind.CRAFT_REMOVE
        is Move.DivineWipe -> PrimaryKind.WIPE
    }
}

internal fun AlliancePrimary.describe(): String = buildString {
    append(kind().label)
    append(" · ")
    append(ownCards().joinToString())
    position()?.let { append(" · Hàng ${it.row + 1}, cột ${it.column + 1}") }
}

private fun AlliancePrimary.position(): BoardPosition? = when (this) {
    is AlliancePrimary.TeamCraftPlace -> position
    is AlliancePrimary.TeamCraftRemove -> position
    is AlliancePrimary.Personal -> when (val action = move) {
        is Move.Place -> action.position
        is Move.Remove -> action.position
        is Move.CraftPlace -> action.position
        is Move.CraftRemove -> action.position
        is Move.DivineWipe, is Move.SwapDeadCard -> null
    }
}

private fun AlliancePrimary.ownCards(): List<Card> = when (this) {
    is AlliancePrimary.TeamCraftPlace -> listOf(ownCard)
    is AlliancePrimary.TeamCraftRemove -> listOf(ownCard)
    is AlliancePrimary.Personal -> when (val action = move) {
        is Move.CraftPlace -> listOf(action.card1, action.card2)
        is Move.CraftRemove -> listOf(action.card1, action.card2)
        is Move.DivineWipe -> action.cards
        is Move.Place, is Move.Remove, is Move.SwapDeadCard -> listOf(action.card)
    }
}

private fun endLabel(reason: AllianceEndReason?): String = when (reason) {
    AllianceEndReason.SEQUENCES -> "Đã kết đủ hai mạch Ngũ Liên."
    AllianceEndReason.DRAW_NO_LEGAL_TURNS -> "Cả bốn ghế đều hết nước hợp lệ."
    AllianceEndReason.DRAW_REPETITION -> "Thế đĩa đã lặp ba lần."
    AllianceEndReason.FORFEIT_AFK -> "Một nghệ nhân đã hết giờ ba lần."
    AllianceEndReason.FORFEIT_LEFT -> "Một nghệ nhân đã rời trận."
    AllianceEndReason.FORFEIT_DISCONNECTED -> "Một nghệ nhân không kết nối lại kịp."
    AllianceEndReason.ABANDONED -> "Tất cả người chơi đã mất kết nối."
    null -> ""
}
