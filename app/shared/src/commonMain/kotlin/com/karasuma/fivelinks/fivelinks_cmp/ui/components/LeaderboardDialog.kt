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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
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
import com.karasuma.fivelinks.fivelinks_cmp.online.ServerConfig
import com.karasuma.fivelinks.fivelinks_cmp.ui.screens.menu.components.SegmentedSelector
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltWash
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
    serverUrl: String = ServerConfig.DEV_URL,
    leaderboardClient: LeaderboardClient = remember(serverUrl) { LeaderboardClient(defaultHttpServerUrl = serverUrl) }
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var response by remember { mutableStateOf<LeaderboardResponse?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var showColdStartHint by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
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

    fun loadData() {
        scope.launch {
            isLoading = true
            errorMessage = null
            leaderboardClient.getLeaderboard(playerId = playerId)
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

    LaunchedEffect(playerId) {
        loadData()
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
                            isLoading -> {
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
                                    currentPlayerId = playerId,
                                )
                            }
                            else -> {
                                val entry = response?.currentPlayer
                                if (entry != null) PlayerProfileTab(entry)
                                else Box(
                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = errorMessage ?: "Chưa có thành tích được xác minh.",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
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
) {
    val players = response?.topPlayers ?: emptyList()

    if (players.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Chưa có dữ liệu xếp hạng được xác minh.",
                fontSize = 13.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
    entry: PlayerLeaderboardEntry
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Tier Emblem (Museum Chu Đậu Ceramic Medallion)
        val tierAccent = entry.tier.ceramicAccentColor()
        Box(
            modifier = Modifier
                .size(104.dp)
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(tierAccent.copy(alpha = 0.16f))
            )
            Image(
                painter = painterResource(entry.tier.badgeDrawable),
                contentDescription = entry.tier.ceramicDisplayName(),
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = entry.tier.ceramicDisplayName().uppercase(),
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp,
            color = tierAccent
        )

        Text(
            text = "${entry.rating} MMR",
            fontSize = 28.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(16.dp))

        // Stats Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileStatCard(
                title = "TRẬN ĐẤU",
                value = "${entry.matchesPlayed}",
                subtitle = "${entry.wins} trận thắng",
                modifier = Modifier.weight(1f)
            )
            ProfileStatCard(
                title = "TỈ LỆ THẮNG",
                value = "${entry.winRatePercent}%",
                subtitle = "Chuỗi đỉnh cao",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProfileStatCard(
                title = "MẠCH NGŨ LIÊN",
                value = "${entry.sequencesCompleted}",
                subtitle = "5 quân liên tiếp đã khóa",
                modifier = Modifier.weight(1f)
            )
            ProfileStatCard(
                title = "RẠN MEN GỠ QUÂN",
                value = "${entry.snipesCount}",
                subtitle = "Quân đối thủ đã gỡ",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))

        // Ceramic account sync note
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(0.8.dp, CobaltWash.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LineIconView(LineIcon.Star, color = CobaltMid, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Hồ sơ nghệ nhân được lưu và đồng bộ tự động theo thiết bị.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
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

