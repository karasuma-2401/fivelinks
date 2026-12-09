package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karasuma.fivelinks.fivelinks_cmp.model.LeaderboardResponse
import com.karasuma.fivelinks.fivelinks_cmp.model.PlayerLeaderboardEntry
import com.karasuma.fivelinks.fivelinks_cmp.model.RankTier
import com.karasuma.fivelinks.fivelinks_cmp.online.LeaderboardClient
import com.karasuma.fivelinks.fivelinks_cmp.online.OnlineProfile
import com.karasuma.fivelinks.fivelinks_cmp.online.ServerConfig
import com.karasuma.fivelinks.fivelinks_cmp.storage.LocalAiStats
import com.karasuma.fivelinks.fivelinks_cmp.ui.screens.menu.components.SegmentedSelector
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltWash
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GoldAccent
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.VanhNauSoCoLa
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.rank_bronze
import fivelinks_cmp.app.shared.generated.resources.rank_diamond
import fivelinks_cmp.app.shared.generated.resources.rank_gold
import fivelinks_cmp.app.shared.generated.resources.rank_grandmaster
import fivelinks_cmp.app.shared.generated.resources.rank_platinum
import fivelinks_cmp.app.shared.generated.resources.rank_silver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

val RankTier.badgeDrawable: DrawableResource
    get() = when (this) {
        RankTier.BRONZE -> Res.drawable.rank_bronze
        RankTier.SILVER -> Res.drawable.rank_silver
        RankTier.GOLD -> Res.drawable.rank_gold
        RankTier.PLATINUM -> Res.drawable.rank_platinum
        RankTier.DIAMOND -> Res.drawable.rank_diamond
        RankTier.GRANDMASTER -> Res.drawable.rank_grandmaster
    }

/** Lục Phẩm Lò Gốm Chu Đậu display titles mapped cleanly over the 6 server RankTiers. */
fun RankTier.ceramicDisplayName(): String = when (this) {
    RankTier.BRONZE -> "Phôi Đất"
    RankTier.SILVER -> "Men Tro"
    RankTier.GOLD -> "Men Rạn"
    RankTier.PLATINUM -> "Hoa Lam"
    RankTier.DIAMOND -> "Men Ngọc"
    RankTier.GRANDMASTER -> "Đỉnh Lò Tam Thái"
}

fun RankTier.ceramicAccentColor(): Color = when (this) {
    RankTier.BRONZE -> Color(0xFFA65B3A)      // Bát Tràng terracotta
    RankTier.SILVER -> Color(0xFF5D7694)      // Men Tro Trấu slate-cobalt
    RankTier.GOLD -> Color(0xFF8C5A34)        // Tea-rubbed Men Rạn & Vành Nâu
    RankTier.PLATINUM -> CobaltMid            // Chu Đậu Hoa Lam
    RankTier.DIAMOND -> Color(0xFF2B7A62)     // Lý–Trần Men Ngọc celadon
    RankTier.GRANDMASTER -> TamThaiSon        // Imperial Tam Thái cinnabar
}

@Composable
fun LeaderboardDialog(
    playerId: String?,
    onDismiss: () -> Unit,
    onlineProfile: OnlineProfile = OnlineProfile(publicPlayerId = playerId),
    onUpdateOnlineProfile: (OnlineProfile) -> Unit = {},
    localAiStats: LocalAiStats = LocalAiStats(),
    serverUrl: String = ServerConfig.DEV_URL,
    leaderboardClient: LeaderboardClient = remember(serverUrl) { LeaderboardClient(defaultHttpServerUrl = serverUrl) }
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var response by remember { mutableStateOf<LeaderboardResponse?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var showColdStartHint by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val activePlayerId = onlineProfile.publicPlayerId ?: playerId
    val scope = rememberCoroutineScope()

    LaunchedEffect(isLoading) {
        if (isLoading) {
            showColdStartHint = false
            delay(2500)
            if (isLoading) showColdStartHint = true
        } else {
            showColdStartHint = false
        }
    }

    fun loadData(targetId: String? = activePlayerId) {
        scope.launch {
            isLoading = true
            errorMessage = null
            leaderboardClient.getLeaderboard(playerId = targetId)
                .onSuccess {
                    response = it
                    isLoading = false
                }
                .onFailure {
                    errorMessage = "Không thể tải bảng xếp hạng trực tuyến."
                    isLoading = false
                }
        }
    }

    LaunchedEffect(activePlayerId) {
        loadData(activePlayerId)
    }

    ChuDauDialogFrame(
        onDismiss = onDismiss,
        eyebrow = "LỤC PHẨM LÒ GỐM · TOÀN CẦU",
        title = "Bảng Vinh Danh",
        maxWidth = 500.dp,
        maxHeight = 700.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 570.dp)
                .padding(top = 10.dp, bottom = 14.dp)
        ) {
            // 2 Tabs
            SegmentedSelector(
                options = listOf("Top 50 Toàn Cầu", "Hồ Sơ Nghệ Nhân"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            )

            // Lục Phẩm Lò Gốm — 6 Chu Đậu Ceramic Artisan Medallion Showcase Strip
            LucPhamLegendStrip(
                currentTier = response?.currentPlayer?.tier,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(150),
                modifier = Modifier.weight(1f)
            ) { tab ->
                when {
                    tab == 0 && isLoading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                color = CobaltMid,
                                modifier = Modifier.size(36.dp),
                                strokeWidth = 3.dp
                            )
                            if (showColdStartHint) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Đang kết nối tới sảnh xếp hạng...",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Lần kết nối đầu tiên có thể mất 20–40 giây",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    tab == 0 -> {
                        GlobalLeaderboardTab(
                            response = response,
                            currentPlayerId = activePlayerId,
                            errorMessage = errorMessage,
                        )
                    }
                    else -> {
                        PlayerProfileTab(
                            entry = response?.currentPlayer,
                            onlineProfile = onlineProfile,
                            localAiStats = localAiStats,
                            errorMessage = if (isLoading) "Đang tải xếp hạng trực tuyến..." else errorMessage,
                            leaderboardClient = leaderboardClient,
                            onUpdateOnlineProfile = { updated ->
                                onUpdateOnlineProfile(updated)
                                loadData(updated.publicPlayerId)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LucPhamLegendStrip(
    currentTier: RankTier?,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f))
            .border(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f), shape)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RankTier.entries.forEach { tier ->
            val isActive = tier == currentTier
            val shortLabel = when (tier) {
                RankTier.GRANDMASTER -> "Tam Thái"
                else -> tier.ceramicDisplayName()
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isActive) 34.dp else 30.dp)
                        .clip(CircleShape)
                        .then(
                            if (isActive) Modifier.border(1.4.dp, tier.ceramicAccentColor(), CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(tier.badgeDrawable),
                        contentDescription = tier.ceramicDisplayName(),
                        modifier = Modifier.size(if (isActive) 32.dp else 28.dp)
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = shortLabel,
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isActive) tier.ceramicAccentColor() else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun GlobalLeaderboardTab(
    response: LeaderboardResponse?,
    currentPlayerId: String?,
    errorMessage: String? = null,
) {
    val players = response?.topPlayers ?: emptyList()

    if (players.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = errorMessage ?: "Chưa có dữ liệu xếp hạng được xác minh.",
                fontSize = 13.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (errorMessage == null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Hoàn thành 1 ván Online 1v1 tại Sảnh Trực Tuyến để ghi tên lên Bảng Vinh Danh.",
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(players) { index, player ->
                LeaderboardRow(
                    entry = player,
                    isCurrentPlayer = player.playerId == currentPlayerId
                )
            }
        }
    }
}

@Composable
private fun LeaderboardRow(
    entry: PlayerLeaderboardEntry,
    isCurrentPlayer: Boolean
) {
    val rank = entry.rank
    val medalColor = when (rank) {
        1 -> TamThaiSon
        2 -> CobaltMid
        3 -> VanhNauSoCoLa
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val containerBg = when {
        isCurrentPlayer -> CobaltMid.copy(alpha = 0.09f)
        rank == 1 -> TamThaiSon.copy(alpha = 0.07f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
    }

    val borderStroke = when {
        isCurrentPlayer -> 1.4.dp to CobaltMid
        rank == 1 -> 1.dp to TamThaiSon.copy(alpha = 0.6f)
        else -> 0.8.dp to MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerBg,
        border = BorderStroke(borderStroke.first, borderStroke.second),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ceramic Seal Rank Badge
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (rank <= 3) medalColor else medalColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (rank <= 3) "$rank" else "#$rank",
                    fontSize = if (rank <= 3) 13.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (rank <= 3) MenTroTrauLight else medalColor
                )
            }

            Spacer(Modifier.width(8.dp))

            // Tier Emblem (Chu Đậu Ceramic Plate)
            Image(
                painter = painterResource(entry.tier.badgeDrawable),
                contentDescription = entry.tier.ceramicDisplayName(),
                modifier = Modifier.size(38.dp)
            )

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.playerName,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isCurrentPlayer) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "(BẠN)",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = TamThaiSon,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${entry.tier.ceramicDisplayName()} · ${entry.wins} thắng (${entry.winRatePercent}%)",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Rating Plaque
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CobaltMid.copy(alpha = 0.12f),
                border = BorderStroke(0.8.dp, CobaltMid.copy(alpha = 0.35f)),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    text = "${entry.rating} ĐIỂM",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = CobaltInkDeep,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun PlayerProfileTab(
    entry: PlayerLeaderboardEntry?,
    onlineProfile: OnlineProfile,
    localAiStats: LocalAiStats,
    errorMessage: String?,
    leaderboardClient: LeaderboardClient,
    onUpdateOnlineProfile: (OnlineProfile) -> Unit,
) {
    val scrollState = rememberScrollState()
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val accentPrimary = MaterialTheme.colorScheme.primary
    val isNight = FiveLinksTheme.colors.isNight

    var showImportBox by remember { mutableStateOf(false) }
    var importCodeInput by remember { mutableStateOf("") }
    var isTransferBusy by remember { mutableStateOf(false) }
    var transferNotice by remember { mutableStateOf<String?>(null) }
    var transferError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Online Verified ELO Section
        if (entry != null) {
            val tierAccent = entry.tier.ceramicAccentColor()
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(tierAccent.copy(alpha = 0.16f))
                )
                Image(
                    painter = painterResource(entry.tier.badgeDrawable),
                    contentDescription = entry.tier.ceramicDisplayName(),
                    modifier = Modifier.fillMaxSize()
                )
                ArtisanSealStamp(
                    playerName = entry.playerName,
                    size = 26.dp,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = "${entry.playerName} · ${entry.tier.ceramicDisplayName().uppercase()}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.4.sp,
                color = tierAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${entry.rating} MMR",
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileStatCard(
                    title = "TRẬN ONLINE",
                    value = "${entry.matchesPlayed}",
                    subtitle = "${entry.wins} trận thắng",
                    modifier = Modifier.weight(1f)
                )
                ProfileStatCard(
                    title = "TỈ LỆ THẮNG",
                    value = "${entry.winRatePercent}%",
                    subtitle = "Hạng #${entry.rank} toàn cầu",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileStatCard(
                    title = "MẠCH NGŨ LIÊN",
                    value = "${entry.sequencesCompleted}",
                    subtitle = "5 quân liên tiếp",
                    modifier = Modifier.weight(1f)
                )
                ProfileStatCard(
                    title = "RẠN MEN GỠ QUÂN",
                    value = "${entry.snipesCount}",
                    subtitle = "Quân đối thủ đã gỡ",
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                border = BorderStroke(0.9.dp, CobaltMid.copy(alpha = 0.24f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(RankTier.BRONZE.badgeDrawable),
                        contentDescription = null,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "XẾP HẠNG ONLINE 1V1",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            color = accentPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = errorMessage ?: "Chưa có trận Online xác minh",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Chơi 1 ván tại Sảnh Trực Tuyến để ghi điểm ELO Lục Phẩm.",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    ArtisanSealStamp(
                        playerName = onlineProfile.playerName,
                        size = 34.dp
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 2. Local AI Practice Stats Section
        LocalAiPracticeCard(
            stats = localAiStats,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        // 3. Multi-device Profile Transfer Section (Hướng A)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
            border = BorderStroke(0.9.dp, CobaltWash.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(13.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MÃ CHUYỂN HỒ SƠ · ĐA THIẾT BỊ",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            color = accentPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Dùng chung 1 hồ sơ ${onlineProfile.playerName} giữa Điện thoại & Web để cộng dồn ELO.",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                val token = onlineProfile.sessionToken
                if (token != null && token.length >= 12) {
                    val masked = "${token.take(6)}••••${token.takeLast(6)}"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = masked,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CobaltMid,
                            modifier = Modifier.clickable(role = Role.Button) {
                                clipboard.setText(AnnotatedString(token))
                                transferError = null
                                transferNotice = "Đã sao chép Mã Hồ Sơ! Dán mã này ở máy khác để đồng bộ."
                            }
                        ) {
                            Text(
                                text = "Sao chép",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MenTroTrauLight,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CobaltMid.copy(alpha = if (isTransferBusy) 0.5f else 1f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isTransferBusy, role = Role.Button) {
                                scope.launch {
                                    isTransferBusy = true
                                    transferError = null
                                    transferNotice = null
                                    leaderboardClient.registerProfile(onlineProfile.playerName)
                                        .onSuccess { created ->
                                            val updated = onlineProfile.copy(
                                                playerName = created.playerName,
                                                sessionToken = created.sessionToken,
                                                publicPlayerId = created.playerId,
                                            )
                                            onUpdateOnlineProfile(updated)
                                            clipboard.setText(AnnotatedString(created.sessionToken))
                                            transferNotice = "Đã tạo & sao chép Mã Hồ Sơ!"
                                        }
                                        .onFailure { err ->
                                            transferError = err.message ?: "Không thể tạo mã lúc này."
                                        }
                                    isTransferBusy = false
                                }
                            }
                    ) {
                        Text(
                            text = if (isTransferBusy) "Đang tạo mã..." else "Tạo Mã Hồ Sơ ngay",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MenTroTrauLight,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 9.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = if (showImportBox) "Ẩn ô nhập mã" else "Nhập mã từ thiết bị khác ›",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.Button) {
                            showImportBox = !showImportBox
                            transferError = null
                        }
                        .padding(vertical = 3.dp)
                )

                if (showImportBox) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = importCodeInput,
                        onValueChange = { importCodeInput = it.take(40) },
                        placeholder = { Text("Dán mã hồ sơ 32 ký tự...", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CobaltMid,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (importCodeInput.trim().length >= 32 && !isTransferBusy) TamThaiSon else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                enabled = importCodeInput.trim().length >= 32 && !isTransferBusy,
                                role = Role.Button
                            ) {
                                val cleaned = importCodeInput.trim().lowercase().replace("-", "").replace(" ", "")
                                scope.launch {
                                    isTransferBusy = true
                                    transferError = null
                                    transferNotice = null
                                    leaderboardClient.verifyProfile(cleaned)
                                        .onSuccess { verified ->
                                            val updated = OnlineProfile(
                                                playerName = verified.playerName,
                                                sessionToken = cleaned,
                                                publicPlayerId = verified.playerId,
                                            )
                                            onUpdateOnlineProfile(updated)
                                            importCodeInput = ""
                                            showImportBox = false
                                            transferNotice = "Đã liên kết hồ sơ ${verified.playerName}!"
                                        }
                                        .onFailure { err ->
                                            transferError = err.message ?: "Mã hồ sơ không hợp lệ."
                                        }
                                    isTransferBusy = false
                                }
                            }
                    ) {
                        Text(
                            text = if (isTransferBusy) "Đang xác minh..." else "Áp dụng mã hồ sơ",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MenTroTrauLight,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 9.dp)
                        )
                    }
                }

                transferNotice?.let { msg ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = msg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentPrimary
                    )
                }
                transferError?.let { err ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = err,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TamThaiSon
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun LocalAiPracticeCard(
    stats: LocalAiStats,
    modifier: Modifier = Modifier
) {
    val isNight = FiveLinksTheme.colors.isNight
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.46f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "LUYỆN TẬP VỚI AI · CỤC BỘ",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = if (isNight) GoldAccent else VanhNauSoCoLa
                )
                Text(
                    text = "${stats.matchesPlayed} trận",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniPracticeMetric("THẮNG", "${stats.wins} (${stats.winRatePercent}%)", Modifier.weight(1f))
                MiniPracticeMetric("NGŨ LIÊN", "${stats.sequencesCompleted}", Modifier.weight(1f))
                MiniPracticeMetric("RẠN MEN", "${stats.snipesCount}", Modifier.weight(1f))
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DifficultyWinPill("Dễ: ${stats.easyWins}", Modifier.weight(1f))
                DifficultyWinPill("Vừa: ${stats.mediumWins}", Modifier.weight(1f))
                DifficultyWinPill("Khó: ${stats.hardWins}", Modifier.weight(1f))
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Lưu riêng trên thiết bị này, không tính vào điểm ELO Toàn Cầu.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MiniPracticeMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DifficultyWinPill(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CobaltMid.copy(alpha = 0.08f),
        border = BorderStroke(0.6.dp, CobaltMid.copy(alpha = 0.20f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 4.dp)
        )
    }
}

@Composable
private fun ProfileStatCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

