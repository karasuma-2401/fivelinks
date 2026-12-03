package com.karasuma.fivelinks.fivelinks_cmp.ui.screens.alliance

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasuma.fivelinks.fivelinks_cmp.PlatformBackHandler
import com.karasuma.fivelinks.fivelinks_cmp.domain.AllianceEvent
import com.karasuma.fivelinks.fivelinks_cmp.domain.AlliancePrimary
import com.karasuma.fivelinks.fivelinks_cmp.online.AllianceContentClient
import com.karasuma.fivelinks.fivelinks_cmp.online.AllianceLink
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineProfile
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceChallenge
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceChallengeGoal
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceMatchSummary
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceReplay
import com.karasuma.fivelinks.fivelinks_cmp.protocol.AllianceStats
import com.karasuma.fivelinks.fivelinks_cmp.protocol.CreateAllianceChallenge
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.BoOCartoucheButton
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.ChuDauScreenFrame
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.MessageBox
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainPlaqueStyle
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainRelaySaucer
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainSurfacePanel
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.displayName
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauSerifFamily
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun AllianceContentScreen(
    initialLink: AllianceLink?,
    client: AllianceContentClient,
    profile: OnlineProfile,
    shareBase: String?,
    openNative: ((AllianceLink) -> Unit)?,
    onExit: () -> Unit,
    onPlay: () -> Unit,
    curated: List<AllianceChallenge>,
    completed: Set<String>,
    onSolved: (String) -> Unit,
) {
    var link by remember(initialLink) { mutableStateOf(initialLink) }
    var practice by remember { mutableStateOf<AllianceChallenge?>(null) }
    val back = {
        if (practice != null) practice = null else if (link != null) link = null else onExit()
    }
    PlatformBackHandler(onBack = back)
    val isNight = FiveLinksTheme.colors.isNight
    ChuDauScreenFrame {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.fillMaxSize().widthIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Replay và Thử Thách",
                        fontFamily = ChuDauCalligraphyFont,
                        fontSize = 27.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Normal,
                        color = if (isNight) MenTroTrauLight else CobaltInkDeep
                    )
                    TextButton(onClick = back) {
                        Text(
                            "Quay lại",
                            fontFamily = ChuDauCalligraphyFont,
                            fontSize = 19.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
                val selected = link
                val lesson = practice
                if (initialLink != null && selected == initialLink && openNative != null) {
                    TextButton(onClick = { openNative(initialLink) }) { Text("Mở trong ứng dụng") }
                }
                when {
                    lesson != null -> key(lesson.id) {
                        ChallengePanel(lesson, onSolved, onPlay) {
                            lesson.legalPrimaries().first { lesson.evaluate(it)?.solved == true }
                        }
                    }
                    selected?.kind == AllianceLink.Kind.REPLAY -> key(selected) {
                        ReplayPanel(selected, client, profile, shareBase) { link = it }
                    }
                    selected?.kind == AllianceLink.Kind.CHALLENGE -> key(selected) {
                        var challenge by remember { mutableStateOf<AllianceChallenge?>(null) }
                        RemoteContent { challenge = client.challenge(selected.id).also { it.game() } }
                        challenge?.let { loaded ->
                            ChallengePanel(loaded, onSolved, onPlay) { client.reveal(selected.id) }
                            CopyAllianceLink(selected, shareBase, "Sao chép link thử thách")
                        }
                    }
                    else -> HistoryPicker(client, profile, completed, curated, onPractice = { practice = it }) { link = it }
                }
            }
        }
    }
}

@Composable
private fun HistoryPicker(
    client: AllianceContentClient,
    profile: OnlineProfile,
    completed: Set<String>,
    curated: List<AllianceChallenge>,
    onPractice: (AllianceChallenge) -> Unit,
    open: (AllianceLink) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(AllianceLink.Kind.REPLAY) }
    var recent by remember { mutableStateOf(emptyList<AllianceMatchSummary>()) }
    var stats by remember { mutableStateOf<AllianceStats?>(null) }

    PorcelainSurfacePanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Luyện Tập Thế Gốm",
                fontFamily = ChuDauCalligraphyFont,
                fontSize = 21.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "${curated.count { it.id in completed }}/${curated.size}",
                fontFamily = ChuDauSerifFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = CobaltMid
            )
        }
        Spacer(Modifier.height(8.dp))
        curated.forEach { lesson ->
            BoOCartoucheButton(
                title = lesson.goal.title(),
                subtitle = if (lesson.id in completed) "Đã xong" else "Luyện ghép mạch",
                style = if (lesson.id in completed) PorcelainPlaqueStyle.IVORY_SECONDARY else PorcelainPlaqueStyle.COBALT_PRIMARY,
                onClick = { onPractice(lesson) }
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    PorcelainSurfacePanel {
        Text(
            "Mở Replay hoặc Thử Thách",
            fontFamily = ChuDauCalligraphyFont,
            fontSize = 21.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = kind == AllianceLink.Kind.REPLAY,
                onClick = { kind = AllianceLink.Kind.REPLAY },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CobaltMid, selectedLabelColor = MenTroTrauLight),
                label = { Text("Replay") }
            )
            FilterChip(
                selected = kind == AllianceLink.Kind.CHALLENGE,
                onClick = { kind = AllianceLink.Kind.CHALLENGE },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CobaltMid, selectedLabelColor = MenTroTrauLight),
                label = { Text("Thử thách") }
            )
        }
        Spacer(Modifier.height(8.dp))
        val target = AllianceLink.fromQuery(input.substringAfter('?', input))?.takeIf {
            it.kind == AllianceLink.Kind.REPLAY || it.kind == AllianceLink.Kind.CHALLENGE
        } ?: AllianceLink.of(kind, input)
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.take(512) },
            label = { Text("Link hoặc mã trận") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        BoOCartoucheButton(
            title = "Mở Nội Dung",
            style = PorcelainPlaqueStyle.COBALT_PRIMARY,
            enabled = target != null,
            onClick = { target?.let(open) }
        )
        Spacer(Modifier.height(6.dp))
    }

    val token = profile.sessionToken
    val player = profile.publicPlayerId
    if (token != null && player != null) {
        PorcelainSurfacePanel {
            Text(
                "Lịch Sử Xưởng Của Bạn",
                fontFamily = ChuDauCalligraphyFont,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            RemoteContent {
                stats = client.stats(player)
                recent = client.recent(token)
            }
            stats?.let {
                Text(
                    "${it.wins} thắng · ${it.losses} thua · ${it.draws} hòa",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            recent.forEach { match ->
                val result = when {
                    match.reason in setOf("ABORTED_SERVER", "ABANDONED") -> "Ván hủy"
                    match.winner == null -> "Hòa"
                    match.winner == match.team -> "Thắng"
                    else -> "Thua"
                }
                TextButton(onClick = { AllianceLink.of(AllianceLink.Kind.REPLAY, match.matchId)?.let(open) }) {
                    Text("$result · ${match.matchId.take(8).uppercase()}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ReplayPanel(
    link: AllianceLink,
    client: AllianceContentClient,
    profile: OnlineProfile,
    shareBase: String?,
    open: (AllianceLink) -> Unit,
) {
    var personal by remember { mutableStateOf(profile.sessionToken != null) }
    var replay by remember(personal) { mutableStateOf<AllianceReplay?>(null) }
    var frameIndex by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var fast by remember { mutableStateOf(false) }
    var shared by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    var confirmShare by remember { mutableStateOf(false) }
    var goal by remember { mutableStateOf<AllianceChallengeGoal?>(null) }
    val scope = rememberCoroutineScope()
    val token = profile.sessionToken
    if (token != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(personal, { personal = true; playing = false }, label = { Text("Cá nhân") })
            FilterChip(!personal, { personal = false; playing = false }, label = { Text("Công khai") })
        }
    }
    key(personal) { RemoteContent { replay = client.replay(link.id, token.takeIf { personal }) } }
    val data = replay ?: return
    val index = frameIndex.coerceIn(data.frames.indices)
    val frame = data.frames[index]
    LaunchedEffect(playing, fast, data) {
        if (playing) {
            while (frameIndex < data.frames.lastIndex) {
                delay(if (fast) 600 else 1400)
                frameIndex++
            }
            playing = false
        }
    }
    Text("Mốc ${index + 1}/${data.frames.size} · Luật ${frame.state.rulesetId} v${frame.state.rulesetVersion}")
    if (data.resultReason == "ABORTED_SERVER") Text("Máy chủ đã hủy ván. Các lượt đã lưu vẫn xem được.")
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        TextButton(enabled = index > 0, onClick = { playing = false; frameIndex = index - 1 }) { Text("Trước") }
        TextButton(onClick = {
            if (!playing && index == data.frames.lastIndex) frameIndex = 0
            playing = !playing
        }) { Text(if (playing) "Tạm dừng" else "Phát") }
        TextButton(enabled = index < data.frames.lastIndex, onClick = { playing = false; frameIndex = index + 1 }) { Text("Sau") }
        TextButton(onClick = { fast = !fast }) { Text(if (fast) "2×" else "1×") }
        val highlights = data.frames.indices.filter { i ->
            data.frames[i].events.any { it is AllianceEvent.SequenceCompleted || it is AllianceEvent.SupportConsumed }
        }
        if (highlights.isNotEmpty()) TextButton(onClick = {
            playing = false
            frameIndex = highlights.firstOrNull { it > index } ?: highlights.first()
        }) { Text("Pha nổi bật") }
    }
    AlliancePublicBoard(frame.state)
    frame.ownHand?.let { Text("Bài của bạn · ${it.joinToString()}") }
    AllianceTimeline(frame.state.players, frame.events)
    if (frame.ownHand != null && token != null) {
        TextButton(enabled = !busy, onClick = { confirmShare = true }) { Text("Công khai replay") }
        val ownSequence = frame.events.any { it is AllianceEvent.CardsPlayed && it.actorId == profile.publicPlayerId } &&
            frame.events.any { it is AllianceEvent.SequenceCompleted }
        if (ownSequence) {
            Text("Tạo thử thách từ lượt này")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AllianceChallengeGoal.entries.forEach { candidate ->
                    FilterChip(false, { playing = false; goal = candidate }, enabled = !busy, label = { Text(candidate.title()) })
                }
            }
        }
    }
    if (!personal || shared) CopyAllianceLink(link, shareBase, "Sao chép link replay công khai")
    failure?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    if (busy) CircularProgressIndicator()
    if (confirmShare && token != null) MessageBox(
        title = "Công khai replay?",
        message = "Ai có link sẽ xem được bàn đấu và diễn biến công khai của trận.",
        confirmText = "Công khai", dismissText = "Hủy",
        onConfirm = {
            confirmShare = false
            scope.launch {
                busy = true
                failure = captureFailure { client.shareReplay(link.id, token); shared = true }
                busy = false
            }
        }, onDismiss = { confirmShare = false },
    )
    val chosenGoal = goal
    if (chosenGoal != null && token != null) MessageBox(
        title = "Đăng thử thách ${chosenGoal.title()}?",
        message = "Người mở thử thách sẽ thấy các lá bài còn trên tay bạn ngay trước nước đi này.",
        confirmText = "Đăng thử thách", dismissText = "Hủy",
        onConfirm = {
            goal = null
            scope.launch {
                busy = true
                failure = captureFailure {
                    val challenge = client.createChallenge(link.id, token, CreateAllianceChallenge(frame.state.stateVersion, chosenGoal, true))
                    AllianceLink.of(AllianceLink.Kind.CHALLENGE, challenge.id)?.let(open)
                }
                busy = false
            }
        }, onDismiss = { goal = null },
    )
}

@Composable
private fun ChallengePanel(
    challenge: AllianceChallenge,
    onSolved: (String) -> Unit,
    onPlay: () -> Unit,
    reveal: (suspend () -> AlliancePrimary)? = null,
) {
    val game = remember(challenge) { challenge.game() }
    val options = remember(challenge) { challenge.legalPrimaries() }
    var attempt by remember(challenge.id) { mutableStateOf(0) }
    var feedback by remember(challenge.id) { mutableStateOf<String?>(null) }
    var solved by remember(challenge.id) { mutableStateOf(false) }
    var revealing by remember(challenge.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Text(
        challenge.goal.title(),
        fontFamily = ChuDauCalligraphyFont,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
    Text(
        "Chọn một nước đi với thẻ mẫu trên tay và Đĩa Trà Tiếp Sức đang mở.",
        fontSize = 12.5.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (challenge.position.reserves.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
            challenge.position.reserves.forEach { (team, reserve) ->
                PorcelainRelaySaucer(
                    card = reserve.card,
                    diameter = 96.dp,
                    label = team.displayName().uppercase()
                )
            }
        }
    }
    key(challenge.id, attempt) {
        AllianceTurnPanel(game, challenge.position.stateVersion, false, { false }, { options }, enabled = !solved) { turn ->
            val result = turn.primary?.let(challenge::evaluate)
            if (result == null) false else {
                solved = result.solved
                feedback = if (solved) "Hoàn thành · Kết thành ${result.newSequences} mạch mới!" else
                    "Nước này tạo ${result.newSequences} mạch mới. Bạn có thể thử nước khác."
                if (solved) onSolved(challenge.id)
                true
            }
        }
    }
    feedback?.let { Text(it, fontWeight = FontWeight.SemiBold) }
    if (solved) {
        BoOCartoucheButton(
            title = "CHƠI LIÊN MINH ONLINE",
            style = PorcelainPlaqueStyle.COBALT_PRIMARY,
            onClick = onPlay
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = { attempt++; solved = false; feedback = null }) { Text("Thử lại") }
        if (reveal != null) TextButton(enabled = !revealing, onClick = {
            scope.launch {
                revealing = true
                captureFailure { feedback = "Một lời giải · ${reveal().describe()}" }?.let { feedback = it }
                revealing = false
            }
        }) { Text("Xem lời giải") }
    }
}

@Composable
internal fun CopyAllianceLink(link: AllianceLink, base: String?, label: String) {
    val clipboard = LocalClipboardManager.current
    val value = base?.let(link::url) ?: link.id
    var copied by remember(value) { mutableStateOf(false) }
    TextButton(onClick = {
        clipboard.setText(AnnotatedString(value))
        copied = true
    }) { Text(if (copied) "Đã sao chép" else if (base != null) label else "Sao chép mã ${link.id.take(8)}") }
}

@Composable
private fun RemoteContent(load: suspend () -> Unit) {
    var attempt by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var failure by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(attempt) {
        loading = true
        failure = captureFailure { load() }
        loading = false
    }
    if (loading) CircularProgressIndicator()
    failure?.let {
        Text(it, color = MaterialTheme.colorScheme.error)
        TextButton(onClick = { attempt++ }) { Text("Thử tải lại") }
    }
}

private suspend fun captureFailure(block: suspend () -> Unit): String? = try {
    block()
    null
} catch (e: CancellationException) {
    throw e
} catch (e: IllegalStateException) {
    e.message ?: "Không tải được dữ liệu."
} catch (_: Exception) {
    "Không tải được dữ liệu. Hãy kiểm tra kết nối."
}

private fun AllianceChallengeGoal.title(): String = when (this) {
    AllianceChallengeGoal.CREATE_SEQUENCE -> "Tạo một chuỗi"
    AllianceChallengeGoal.CREATE_DOUBLE_SEQUENCE -> "Tạo hai chuỗi"
    AllianceChallengeGoal.WIN_THIS_PRIMARY -> "Thắng ngay"
}
