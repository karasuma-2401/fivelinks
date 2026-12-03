package com.karasuma.fivelinks.fivelinks_cmp.ui.screens.alliance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasuma.fivelinks.fivelinks_cmp.PlatformBackHandler
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEvent
import com.karasuma.fivelinks.fivelinks_cmp.domain.Deck
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameConfig
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.Player
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.online.ConnectionState
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineAllianceSpectator
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AlliancePublicView
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceSeries
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.ChuDauScreenFrame
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainRelaySaucer
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainScoreRail
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainSurfacePanel
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.displayName
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import kotlinx.coroutines.delay

@Composable
internal fun AllianceSpectatorScreen(
    spectator: OnlineAllianceSpectator,
    connection: ConnectionState,
    onLeave: () -> Unit,
) {
    PlatformBackHandler(onBack = onLeave)
    val snapshot = spectator.snapshot
    val endsAt = spectator.turnEndsAt
    var seconds by remember(endsAt) { mutableStateOf(0L) }
    LaunchedEffect(endsAt) {
        while (endsAt != null) {
            seconds = ((-endsAt.elapsedNow().inWholeMilliseconds + 999) / 1000).coerceAtLeast(0)
            if (seconds == 0L) break
            delay(200)
        }
    }
    ChuDauScreenFrame {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Khán đài phòng ${snapshot.roomCode}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ChuDauCalligraphyFont,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                TextButton(onClick = onLeave) { Text("Rời khán đài") }
            }
            if (connection !is ConnectionState.Connected) {
                Text(
                    text = "Đang kết nối lại…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            snapshot.series?.let { AllianceSeriesScore(it) }
            PorcelainSurfacePanel(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    snapshot.players.forEach { player ->
                        Text(
                            text = "${player.name} · ${player.team.displayName()}" +
                                if (player.connected) "" else " · Mất kết nối",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            val view = snapshot.view
            if (view == null) {
                Text(
                    text = "Đang chờ chủ phòng khai cuộc.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (endsAt != null) {
                    Text(
                        text = "Còn $seconds giây",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                AlliancePublicBoard(view)
                AllianceTimeline(view.players, spectator.timeline.takeLast(12).asReversed())
            }
        }
    }
}

@Composable
internal fun AllianceSeriesScore(series: AllianceSeries) {
    PorcelainSurfacePanel(
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Tỷ số loạt · Đỏ ${series.redWins} – ${series.blueWins} Xanh",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (series.ended) {
                Text(
                    text = when {
                        series.redWins >= 2 -> "Đội Đỏ thắng loạt đấu"
                        series.blueWins >= 2 -> "Đội Xanh thắng loạt đấu"
                        else -> "Loạt đấu dừng giữa chừng"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
internal fun AlliancePublicBoard(view: AlliancePublicView) {
    val game = remember(view) {
        GameState(
            config = GameConfig(view.players.size, view.players.map { it.team }, seed = 0),
            players = view.players, board = view.board, chips = view.chips, hands = emptyMap(),
            deck = Deck(emptyList()), discard = view.discard,
            currentPlayerIndex = view.players.indexOfFirst { it.id == view.activePlayerId },
            completedSequence = view.sequences, winner = view.winner, turnNumber = view.turnNumber,
            isDraw = view.endReason != null && view.winner == null,
        )
    }
    val active = view.players.firstOrNull { it.id == view.activePlayerId }
    Text(
        text = when {
            view.winner != null -> "${view.winner?.displayName()} kết mạch chiến thắng"
            view.endReason != null -> "Ván đấu kết thúc"
            else -> "Lượt ${view.turnNumber + 1} - ${active?.name.orEmpty()}"
        },
        style = MaterialTheme.typography.titleLarge.copy(
            fontFamily = ChuDauCalligraphyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 23.sp,
            lineHeight = 29.sp,
        ),
        color = MaterialTheme.colorScheme.onBackground,
    )
    PorcelainScoreRail(
        blueScore = game.sequencesOf(Team.BLUE),
        redScore = game.sequencesOf(Team.RED),
        targetSequences = game.config.sequenceToWin,
        modifier = Modifier.widthIn(max = 520.dp),
    )
    AllianceBoard(game, playMoveEffects = false)
    Text(
        text = "Chồng thẻ ${view.deckSize} · Đã đánh ${view.discard.size}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = view.players.joinToString(" · ") { "${it.name}: ${view.handSizes[it.id] ?: 0} thẻ" },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        val redReserve = view.reserves[Team.RED]
        val redContributor = redReserve?.contributorId?.let { id ->
            view.players.firstOrNull { it.id == id }?.name
        }
        val blueReserve = view.reserves[Team.BLUE]
        val blueContributor = blueReserve?.contributorId?.let { id ->
            view.players.firstOrNull { it.id == id }?.name
        }
        PorcelainRelaySaucer(
            card = redReserve?.card,
            diameter = 104.dp,
            label = if (redContributor != null) "Đỏ · $redContributor" else "TIẾP SỨC ĐỎ",
        )
        PorcelainRelaySaucer(
            card = blueReserve?.card,
            diameter = 104.dp,
            label = if (blueContributor != null) "Xanh · $blueContributor" else "TIẾP SỨC XANH",
        )
    }
}

@Composable
internal fun AllianceTimeline(players: List<Player>, events: List<AllianceEvent>) {
    fun name(id: String) = players.firstOrNull { it.id == id }?.name ?: id
    if (events.isEmpty()) return
    PorcelainSurfacePanel(
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "NHẬT KÝ VÁN ĐẤU",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            for (event in events) {
                val description = when (event) {
                    is AllianceEvent.ContributionPlaced -> "${name(event.reserve.contributorId)} đặt ${event.reserve.card} lên Đĩa Trà Tiếp Sức"
                    is AllianceEvent.SupportReturned -> "${name(event.reserve.contributorId)} thu lại thẻ Tiếp sức"
                    is AllianceEvent.SupportConsumed -> "Đội ${event.team.displayName()} dùng ${event.reserve.card} Tiếp sức"
                    is AllianceEvent.CardsPlayed -> "${name(event.actorId)} hạ ${event.cards.joinToString()}"
                    is AllianceEvent.ChipPlaced -> "Đội ${event.team.displayName()} họa quân gốm"
                    is AllianceEvent.ChipsRemoved -> "Rạn men gỡ ${event.positions.size} quân"
                    is AllianceEvent.SequenceCompleted -> "Đội ${event.sequence.team.displayName()} kết 1 Mạch Ngũ Liên"
                    is AllianceEvent.CardsDrawn -> "${name(event.playerId)} rút ${event.count} thẻ"
                    is AllianceEvent.TurnPassed -> "${name(event.playerId)} qua lượt"
                    is AllianceEvent.PlayerTimedOut -> "${name(event.playerId)} hết giờ"
                    is AllianceEvent.TurnAdvanced -> "Lượt ${event.turnNumber + 1} · ${name(event.playerId)}"
                    is AllianceEvent.MatchFinished -> event.winner?.let { "${it.displayName()} chiến thắng" } ?: "Ván đấu kết thúc"
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
