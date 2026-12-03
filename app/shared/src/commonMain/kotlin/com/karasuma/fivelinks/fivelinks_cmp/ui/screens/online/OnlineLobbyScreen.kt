package com.karasuma.fivelinks.fivelinks_cmp.ui.screens.online

import com.karasuma.fivelinks.fivelinks_cmp.domain.PlayerId
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ALLIANCE_ROOM_SIZE
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomCloseReason
import com.karasuma.fivelinks.fivelinks_cmp.protocol.allianceTeamAt
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.displayName
import com.karasuma.fivelinks.fivelinks_cmp.ui.screens.alliance.OnlineAllianceScreen
import com.karasuma.fivelinks.fivelinks_cmp.ui.screens.alliance.AllianceSpectatorScreen
import com.karasuma.fivelinks.fivelinks_cmp.ui.screens.alliance.CopyAllianceLink
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasuma.fivelinks.fivelinks_cmp.PlatformBackHandler
import com.karasuma.fivelinks.fivelinks_cmp.online.ConnectionState
import com.karasuma.fivelinks.fivelinks_cmp.online.AllianceLink
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineRoom
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineSession
import com.karasuma.fivelinks.fivelinks_cmp.protocol.FirstPlayer
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomSettings
import com.karasuma.fivelinks.fivelinks_cmp.protocol.RoomStatus
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.BoOCartoucheButton
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.ChipView
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.ChuDauScreenFrame
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.LineIcon
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.LineIconView
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainPlaqueStyle
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainSurfacePanel
import com.karasuma.fivelinks.fivelinks_cmp.ui.screens.menu.components.SegmentedSelector
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.BrandRed
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauSerifFamily
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.PureWhite
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.VanhNauSoCoLa

/**
 * The client-side half of online 1v1. It intentionally only renders [OnlineSession]'s state:
 * rooms and games remain entirely authoritative on the server.
 */
@Composable
fun OnlineLobbyScreen(
    session: OnlineSession?,
    initialPlayerName: String,
    serverConfigurationError: String?,
    onConnect: (String) -> Unit,
    onEnterGame: () -> Unit,
    onExit: () -> Unit,
    invite: AllianceLink? = null,
    onInviteConsumed: () -> Unit = {},
    shareBase: String? = null,
    openNative: ((AllianceLink) -> Unit)? = null,
    showInviteQr: ((String) -> Unit)? = null,
    onHistory: (String?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var playerName by rememberSaveable { mutableStateOf(initialPlayerName) }

    ChuDauScreenFrame(modifier = modifier) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (session == null) {
                PlatformBackHandler(onBack = onExit)
                ConnectPanel(
                    playerName = playerName,
                    onNameChange = { playerName = it },
                    onConnect = { onConnect(playerName.trim()) },
                    serverConfigurationError = serverConfigurationError,
                    onExit = onExit,
                    invite = invite,
                    openNative = openNative,
                    onHistory = { onHistory(null) },
                )
            } else {
                val state by session.state.collectAsState()
                LaunchedEffect(state.connection, state.supportsSpectators, state.playerId, invite) {
                    if (state.connection is ConnectionState.Connected && state.playerId != null && invite != null) {
                        if (invite.kind == AllianceLink.Kind.WATCH && state.supportsSpectators) session.watchRoom(invite.id)
                        if (invite.kind == AllianceLink.Kind.PLAY) session.joinRoom(invite.id)
                        onInviteConsumed()
                    }
                }
                LaunchedEffect(state.game) {
                    if (state.game != null) onEnterGame()
                }
                if (state.alliance != null) {
                    OnlineAllianceScreen(state, session, onExit, onReplay = onHistory)
                } else if (state.spectator != null) {
                    AllianceSpectatorScreen(checkNotNull(state.spectator), state.connection, session::leaveRoom)
                } else {
                    PlatformBackHandler(onBack = onExit)
                    ConnectedLobby(
                        session = session,
                        connection = state.connection,
                        room = state.room,
                        busy = state.busy,
                        error = state.error ?: when (state.roomClosed) {
                            RoomCloseReason.EXPIRED -> "Phòng chờ đã hết hạn."
                            RoomCloseReason.SERVER_SHUTDOWN -> "Máy chủ đã đóng phòng để bảo trì."
                            RoomCloseReason.MATCH_CLOSED -> "Phòng đã đóng."
                            null -> null
                        },
                        supportsAlliance = state.supportsAlliance,
                        supportsSpectators = state.supportsSpectators,
                        shareBase = shareBase,
                        showInviteQr = showInviteQr,
                        onHistory = { onHistory(null) },
                        onExit = onExit,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectPanel(
    playerName: String,
    onNameChange: (String) -> Unit,
    onConnect: () -> Unit,
    serverConfigurationError: String?,
    onExit: () -> Unit,
    invite: AllianceLink?,
    openNative: ((AllianceLink) -> Unit)?,
    onHistory: () -> Unit,
) {
    LobbyPage {
        LobbyTitle("Sảnh Trực Tuyến", "TẠO PHÒNG · NHẬP MÃ · ĐẤU TRÍ")
        Spacer(Modifier.height(28.dp))
        LobbyCard {
            SectionLabel("TÊN HIỂN THỊ")
            invite?.let { Text(if (it.kind == AllianceLink.Kind.WATCH) "Lời mời xem phòng ${it.id}" else "Lời mời vào phòng ${it.id}") }
            if (invite != null && openNative != null) {
                TextButton(onClick = { openNative(invite) }) { Text("Mở trong ứng dụng") }
            }
            OutlinedTextField(
                value = playerName,
                onValueChange = { onNameChange(it.take(20)) },
                singleLine = true,
                label = { Text("Tên của bạn") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            serverConfigurationError?.let {
                Spacer(Modifier.height(10.dp))
                ErrorBanner(it)
            }
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                text = "Kết Nối",
                enabled = playerName.trim().isNotEmpty() && serverConfigurationError == null,
                onClick = onConnect,
            )
        }
        Spacer(Modifier.height(12.dp))
        BoOCartoucheButton(
            title = "Replay và Thử Thách",
            subtitle = "Luyện thế cờ · Xem lại ván",
            style = PorcelainPlaqueStyle.IVORY_SECONDARY,
            onClick = onHistory,
        )
        MenuExit(onExit)
    }
}

@Composable
private fun ConnectedLobby(
    session: OnlineSession,
    connection: ConnectionState,
    room: OnlineRoom?,
    busy: Boolean,
    error: String?,
    supportsAlliance: Boolean,
    supportsSpectators: Boolean,
    shareBase: String?,
    showInviteQr: ((String) -> Unit)?,
    onHistory: () -> Unit,
    onExit: () -> Unit,
) {
    LobbyPage {
        LobbyTitle("PHÒNG ONLINE", "FIVE LINKS")
        Spacer(Modifier.height(16.dp))
        ConnectionBanner(connection)
        error?.let {
            Spacer(Modifier.height(12.dp))
            ErrorBanner(it)
        }
        Spacer(Modifier.height(16.dp))

        when {
            room?.settings?.alliance == true && room.status == RoomStatus.WAITING -> AllianceRoomPanel(
                room, (connection as? ConnectionState.Connected)?.playerId, session, shareBase, showInviteQr,
            )
            room != null -> RoomPanel(room, busy, onCancelRoom = { session.leaveRoom() })
            connection is ConnectionState.Connected -> RoomPicker(session, busy, supportsAlliance, supportsSpectators)
            else -> ReconnectingPanel(connection)
        }

        TextButton(onClick = onHistory) { Text("Replay và thử thách") }
        MenuExit(onExit)
    }
}

@Composable
private fun RoomPicker(session: OnlineSession, busy: Boolean, supportsAlliance: Boolean, supportsSpectators: Boolean) {
    var sequenceToWin by rememberSaveable { mutableStateOf(2) }
    var tactical by rememberSaveable { mutableStateOf(true) }
    var firstPlayerIndex by rememberSaveable { mutableStateOf(0) }
    var roomCode by rememberSaveable { mutableStateOf("") }
    var allowSpectators by rememberSaveable { mutableStateOf(false) }
    var bestOfThree by rememberSaveable { mutableStateOf(false) }
    val firstPlayerChoices = listOf(FirstPlayer.RANDOM, FirstPlayer.HOST, FirstPlayer.GUEST)

    val settings = RoomSettings(
        sequenceToWin = sequenceToWin,
        tacticalCrafting = tactical,
        firstPlayer = firstPlayerChoices[firstPlayerIndex],
    )

    LobbyCard {
        SectionLabel("TẠO PHÒNG")
        Text(
            "Chọn luật cho trận đấu. Mã phòng sẽ hiện ngay sau khi tạo.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        SectionLabel("MỤC TIÊU CHIẾN THẮNG")
        SegmentedSelector(
            options = listOf("1 hàng · Nhanh", "2 hàng · Chuẩn"),
            selectedIndex = sequenceToWin - 1,
            onSelect = { sequenceToWin = it + 1 },
        )
        Spacer(Modifier.height(14.dp))
        SectionLabel("NGƯỜI ĐI ĐẦU")
        SegmentedSelector(
            options = listOf("Ngẫu nhiên", "Chủ phòng", "Khách"),
            selectedIndex = firstPlayerIndex,
            onSelect = { firstPlayerIndex = it },
        )
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Switch) { tactical = !tactical }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Chế độ chiến thuật", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Ghép bài và Thiên Phạt Hoàng Kim",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = tactical,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = BrandRed, checkedThumbColor = PureWhite),
            )
        }
        PrimaryButton(
            text = "TẠO PHÒNG 1V1",
            enabled = !busy,
            onClick = { session.createRoom(settings) },
        )
        if (supportsAlliance) {
            if (supportsSpectators) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Cho phép người có mã phòng xem", Modifier.weight(1f))
                    Switch(checked = allowSpectators, onCheckedChange = { allowSpectators = it }, enabled = !busy)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Đấu loạt hai ván thắng", Modifier.weight(1f))
                    Switch(checked = bestOfThree, onCheckedChange = { bestOfThree = it }, enabled = !busy)
                }
            }
            TextButton(
                onClick = { session.createRoom(RoomSettings(
                    alliance = true, allowSpectators = supportsSpectators && allowSpectators,
                    bestOfThree = supportsSpectators && bestOfThree,
                )) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("TẠO PHÒNG LIÊN MINH 2V2") }
        }
    }

    Spacer(Modifier.height(14.dp))

    LobbyCard {
        SectionLabel("VÀO PHÒNG BẰNG MÃ")
        OutlinedTextField(
            value = roomCode,
            onValueChange = { value ->
                val link = AllianceLink.fromQuery(value.substringAfter('?', ""))
                roomCode = if (link?.kind in listOf(AllianceLink.Kind.PLAY, AllianceLink.Kind.WATCH)) {
                    checkNotNull(link).id
                } else value.uppercase().take(12)
            },
            singleLine = true,
            label = { Text("Ví dụ: K7QP2M") },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = "VÀO PHÒNG",
            enabled = roomCode.isNotBlank() && !busy,
            onClick = { session.joinRoom(roomCode) },
        )
        if (supportsSpectators) {
            TextButton(
                onClick = { session.watchRoom(roomCode) },
                enabled = roomCode.isNotBlank() && !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("XEM TRẬN 2V2") }
        }
    }
}

@Composable
private fun AllianceRoomPanel(
    room: OnlineRoom, playerId: PlayerId?, session: OnlineSession, shareBase: String?,
    showInviteQr: ((String) -> Unit)?,
) {
    LobbyCard {
        SectionLabel("LIÊN MINH 2V2")
        Text(room.code, style = MaterialTheme.typography.headlineLarge)
        Text("Gửi mã phòng cho ba người chơi khác.")
        if (room.settings.bestOfThree) {
            Text("Đội đạt hai ván thắng trước sẽ thắng loạt. Ván hòa đấu lại. Loạt kết thúc nếu người chơi rời.")
        }
        AllianceLink.of(AllianceLink.Kind.PLAY, room.code)?.let { link ->
            Row {
                CopyAllianceLink(link, shareBase, "Sao chép link mời chơi")
                if (showInviteQr != null && shareBase != null) {
                    TextButton(onClick = { showInviteQr(link.url(shareBase)) }) { Text("QR mời chơi") }
                }
            }
        }
        if (room.settings.allowSpectators && shareBase != null) {
            AllianceLink.of(AllianceLink.Kind.WATCH, room.code)?.let { link ->
                Row {
                    CopyAllianceLink(link, shareBase, "Sao chép link mời xem")
                    if (showInviteQr != null) {
                        TextButton(onClick = { showInviteQr(link.url(shareBase)) }) { Text("QR mời xem") }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        repeat(ALLIANCE_ROOM_SIZE) { index ->
            val team = allianceTeamAt(index)
            val seat = room.players.firstOrNull { it.seatIndex == index }
            val label = "Xưởng ${team.displayName()} ${index / 2 + 1}"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChipView(team = team, animateIn = false, modifier = Modifier.height(18.dp).width(18.dp))
                    Spacer(Modifier.width(8.dp))
                    if (seat == null) {
                        Text("$label · Ghế trống", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val host = if (seat.playerId == room.hostPlayerId) " · Chủ phòng" else ""
                        Text("$label · ${seat.name}$host", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (seat == null) {
                    TextButton(onClick = { session.moveAllianceSeat(index) }, enabled = playerId != null) {
                        Text("Ngồi ghế", fontWeight = FontWeight.Bold)
                    }
                } else {
                    val status = when {
                        !seat.connected -> "Mất mạng"
                        seat.ready -> "Sẵn sàng"
                        else -> "Đang chờ"
                    }
                    Text(
                        text = status,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!seat.connected) BrandRed else CobaltMid
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        val me = room.players.firstOrNull { it.playerId == playerId }
        if (me != null) {
            PrimaryButton(if (me.ready) "HỦY SẴN SÀNG" else "SẴN SÀNG") {
                session.setAllianceReady(!me.ready)
            }
            if (me.playerId == room.hostPlayerId) {
                Spacer(Modifier.height(8.dp))
                PrimaryButton(
                    text = "BẮT ĐẦU VÁN",
                    enabled = room.players.size == ALLIANCE_ROOM_SIZE && room.players.all { it.ready && it.connected },
                    onClick = session::startAlliance,
                )
            }
        }
        TextButton(onClick = session::leaveRoom, enabled = playerId != null) { Text("RỜI PHÒNG") }
    }
}

@Composable
private fun RoomPanel(room: OnlineRoom, busy: Boolean, onCancelRoom: () -> Unit) {
    LobbyCard {
        when (room.status) {
            RoomStatus.WAITING -> {
                SectionLabel("MÃ PHÒNG SỨ · ĐANG CHỜ ĐỐI THỦ")
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    room.code.forEach { ch ->
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MenTroTrauLight)
                                .border(1.4.dp, VanhNauSoCoLa.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                .padding(2.dp)
                                .border(0.8.dp, CobaltMid.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch.toString(),
                                fontFamily = ChuDauSerifFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = CobaltInkDeep
                            )
                        }
                    }
                }
                Text(
                    "Gửi mã này cho bạn bè để vào chung bàn gốm.",
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            RoomStatus.PLAYING -> {
                SectionLabel("ĐANG VÀO TRẬN")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.height(20.dp).width(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Đang đồng bộ bàn cờ…", fontWeight = FontWeight.Bold)
                }
            }
            RoomStatus.FINISHED -> {
                SectionLabel("TRẬN ĐẤU ĐÃ KẾT THÚC")
                Text(
                    "Đang mở kết quả trận đấu…",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))
        SectionLabel("NGƯỜI CHƠI")
        room.players.forEach { player ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(player.name, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        player.wantsRematch -> "SẴN SÀNG"
                        player.connected -> "ĐÃ KẾT NỐI"
                        else -> "MẤT KẾT NỐI"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (player.connected) MaterialTheme.colorScheme.primary else BrandRed,
                )
            }
        }

        if (room.status == RoomStatus.WAITING) {
            Spacer(Modifier.height(12.dp))
            TextButton(
                onClick = onCancelRoom,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("HỦY PHÒNG", fontWeight = FontWeight.Bold, color = BrandRed)
            }
        }
    }
}

@Composable
private fun ReconnectingPanel(connection: ConnectionState) {
    LobbyCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.height(24.dp).width(24.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text("ĐANG KẾT NỐI", fontWeight = FontWeight.Black)
                Text(
                    connectionDetail(connection),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ConnectionBanner(connection: ConnectionState) {
    val (label, detail, color) = when (connection) {
        ConnectionState.Offline -> Triple("CHƯA KẾT NỐI", "Đang chuẩn bị kết nối…", MaterialTheme.colorScheme.onSurfaceVariant)
        ConnectionState.Connecting -> Triple("ĐANG KẾT NỐI", "Đang liên hệ máy chủ…", MaterialTheme.colorScheme.primary)
        is ConnectionState.Connected -> Triple("ĐÃ KẾT NỐI", "Máy chủ đã sẵn sàng", MaterialTheme.colorScheme.primary)
        is ConnectionState.Reconnecting -> Triple("ĐANG KẾT NỐI LẠI", connectionDetail(connection), BrandRed)
        ConnectionState.UpdateRequired -> Triple("CẦN CẬP NHẬT", "Phiên bản game không tương thích với máy chủ.", BrandRed)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LineIconView(LineIcon.Chip, color, Modifier.height(20.dp).width(20.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, color = color)
            Text(detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Text(
        text = message,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BrandRed.copy(alpha = 0.10f))
            .padding(12.dp),
        color = BrandRed,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    )
}

@Composable
private fun LobbyPage(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
    }
}

@Composable
private fun LobbyTitle(title: String, subtitle: String) {
    val isNight = FiveLinksTheme.colors.isNight
    Text(
        title,
        fontFamily = ChuDauCalligraphyFont,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        color = if (isNight) MenTroTrauLight else CobaltInkDeep,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        subtitle,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun LobbyCard(content: @Composable () -> Unit) {
    PorcelainSurfacePanel(cornerRadius = 20.dp) {
        content()
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    BoOCartoucheButton(
        title = text,
        style = PorcelainPlaqueStyle.COBALT_PRIMARY,
        enabled = enabled,
        onClick = onClick
    )
}

@Composable
private fun MenuExit(onExit: () -> Unit) {
    Spacer(Modifier.height(10.dp))
    TextButton(
        onClick = onExit,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Về menu chính" },
    ) {
        Text(
            "Về Đĩa Chính",
            fontFamily = ChuDauCalligraphyFont,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Normal,
        )
    }
}

private fun connectionDetail(connection: ConnectionState): String = when (connection) {
    is ConnectionState.Reconnecting -> "Thử lại sau ${connection.retryInMs / 1_000} giây…"
    ConnectionState.UpdateRequired -> "Hãy cập nhật FiveLink rồi thử lại."
    ConnectionState.Offline -> "Đang chuẩn bị kết nối…"
    ConnectionState.Connecting -> "Đang liên hệ máy chủ…"
    is ConnectionState.Connected -> "Đã kết nối"
}
