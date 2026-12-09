package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.ceramicOrder
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GoldAccent
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauBase
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.PureWhite
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiLuc
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.VanhNauSoCoLa
import com.karasuma.fivelinks.fivelinks_cmp.ui.viewmodel.KilnPower
import com.karasuma.fivelinks.fivelinks_cmp.ui.viewmodel.TacticalAction
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.art_phong_but
import fivelinks_cmp.app.shared.generated.resources.art_ran_men
import org.jetbrains.compose.resources.painterResource

private val MiniCardWidth = 26.dp

@Composable
fun TacticalCraftingBar(
    tacticalAction: TacticalAction?,
    onTriggerDivineWipe: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectKilnPower: (KilnPower?) -> Unit = {},
) {
    AnimatedContent(
        targetState = tacticalAction,
        contentKey = { action -> action?.let { it::class } },
        transitionSpec = {
            (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 4 } + scaleIn(initialScale = 0.96f, animationSpec = tween(180)))
                .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(120)) { it / 5 } + scaleOut(targetScale = 0.96f, animationSpec = tween(120)))
        },
        modifier = modifier.fillMaxWidth()
    ) { action ->
        if (action == null) {
            Spacer(modifier = Modifier.fillMaxWidth())
        } else {
            TacticalCard(
                action = action,
                onTriggerDivineWipe = onTriggerDivineWipe,
                onSelectKilnPower = onSelectKilnPower,
            )
        }
    }
}

@Composable
private fun TacticalCard(
    action: TacticalAction,
    onTriggerDivineWipe: () -> Unit,
    onSelectKilnPower: (KilnPower?) -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val isNight = FiveLinksTheme.colors.isNight

    val accentRim = when (action) {
        is TacticalAction.PairWild -> CobaltMid.copy(alpha = 0.45f)
        is TacticalAction.ConnectorSnipe -> TamThaiSon.copy(alpha = 0.45f)
        is TacticalAction.TuQuyCraft -> GoldAccent.copy(alpha = 0.65f)
        is TacticalAction.DivineWipe -> TamThaiSon.copy(alpha = 0.65f)
        is TacticalAction.KilnAction -> GoldAccent.copy(alpha = 0.65f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
            .shadow(if (isNight) 2.dp else 10.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.1.dp, if (isNight) MaterialTheme.colorScheme.outline else accentRim, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (action is TacticalAction.KilnAction) {
            KilnPowerSelectorContent(
                activePower = action.power,
                onSelect = onSelectKilnPower,
            )
            return@Column
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            when (action) {
                is TacticalAction.PairWild -> CraftRecipe(listOf(action.card1, action.card2), isWild = true)
                is TacticalAction.ConnectorSnipe -> CraftRecipe(listOf(action.card1, action.card2), isWild = false)
                is TacticalAction.TuQuyCraft -> CardStack(action.cards.sortedBy { it.suit.ordinal }, step = 18.dp)
                is TacticalAction.DivineWipe -> CardStack(action.cards.sortedBy { it.rank.ceramicOrder ?: 99 }, step = 18.dp)
                is TacticalAction.KilnAction -> Unit
            }

            Spacer(modifier = Modifier.width(14.dp))

            val (title, subtitle) = when (action) {
                is TacticalAction.PairWild -> "Phối Men · Hợp đôi" to "Chạm ô trống để Phóng Bút điểm men"
                is TacticalAction.ConnectorSnipe -> "Phối Men · Liền mạch" to "Chạm quân đối thủ để Rạn Men gỡ quân"
                is TacticalAction.TuQuyCraft -> "Tứ Quý Khai Lò" to "Chạm ô trống để đặt 1 quân & Tráng Men Khóa"
                is TacticalAction.DivineWipe -> "Hỏa Biến Nhất Sắc" to "Quét sạch mọi quân chưa khóa của đối thủ"
                is TacticalAction.KilnAction -> "" to ""
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (action is TacticalAction.DivineWipe) {
            Spacer(modifier = Modifier.height(10.dp))
            BoOCartoucheButton(
                title = "Kích Hoạt Hỏa Biến",
                style = PorcelainPlaqueStyle.CINNABAR_ACCENT,
                onClick = onTriggerDivineWipe
            )
        }
    }
}

@Composable
private fun KilnPowerSelectorContent(
    activePower: KilnPower,
    onSelect: (KilnPower?) -> Unit,
) {
    val hint = when (activePower) {
        KilnPower.PLACE -> "Chạm ô trống bất kỳ để Điểm Men tự do (tiêu 3/3 lửa)"
        KilnPower.REMOVE -> "Chạm quân chưa khóa của đối thủ để Rạn Men (tiêu 3/3 lửa)"
        KilnPower.GLAZE -> "Chạm quân của bạn để Tráng Men Khóa vĩnh viễn (tiêu 3/3 lửa)"
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LineIconView(icon = LineIcon.KilnFlame, color = GoldAccent, modifier = Modifier.size(16.dp))
                Text(
                    text = "Kỹ Nghệ Lò Gốm (3/3)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = "Đóng",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onSelect(null) }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            KilnChip(
                label = "Điểm Men",
                selected = activePower == KilnPower.PLACE,
                accent = CobaltMid,
                onClick = { onSelect(KilnPower.PLACE) },
                modifier = Modifier.weight(1f),
            )
            KilnChip(
                label = "Rạn Men",
                selected = activePower == KilnPower.REMOVE,
                accent = TamThaiSon,
                onClick = { onSelect(KilnPower.REMOVE) },
                modifier = Modifier.weight(1f),
            )
            KilnChip(
                label = "Tráng Men",
                selected = activePower == KilnPower.GLAZE,
                accent = TamThaiLuc,
                onClick = { onSelect(KilnPower.GLAZE) },
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = hint,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun KilnChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) accent else accent.copy(alpha = 0.12f)
    val fg = if (selected) MenTroTrauLight else accent
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, accent.copy(alpha = if (selected) 0.9f else 0.4f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Two Tứ Quý tiles → the Chu Đậu Phóng Bút / Rạn Men ceramic power tile they fuse into. */
@Composable
private fun CraftRecipe(cards: List<Card>, isWild: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CardStack(cards, step = MiniCardWidth + 3.dp)
        LineIconView(
            icon = LineIcon.ArrowRight,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        CraftedPowerTile(isWild = isWild)
    }
}

@Composable
private fun CardStack(cards: List<Card>, step: Dp) {
    val cardShape = RoundedCornerShape(MiniCardWidth * 0.22f)
    Box(
        modifier = Modifier
            .width(MiniCardWidth + step * (cards.size - 1))
            .height(MiniCardWidth * 1.25f)
    ) {
        cards.forEachIndexed { index, card ->
            MiniCard(
                card = card,
                width = MiniCardWidth,
                modifier = Modifier
                    .offset(x = step * index)
                    .shadow(if (index > 0 && step < MiniCardWidth) 3.dp else 0.dp, cardShape)
            )
        }
    }
}

@Composable
private fun CraftedPowerTile(isWild: Boolean) {
    val shape = RoundedCornerShape(MiniCardWidth * 0.22f)
    val rim = if (isWild) CobaltInkDeep else VanhNauSoCoLa
    val innerRim = if (isWild) CobaltMid else TamThaiSon
    Box(
        modifier = Modifier
            .size(MiniCardWidth, MiniCardWidth * 1.25f)
            .shadow(3.dp, shape)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(PureWhite, MenTroTrauLight, MenTroTrauBase)
                )
            )
            .border(1.2.dp, rim.copy(alpha = 0.85f), shape)
            .padding(2.dp)
            .border(0.7.dp, innerRim.copy(alpha = 0.55f), RoundedCornerShape(MiniCardWidth * 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(if (isWild) Res.drawable.art_phong_but else Res.drawable.art_ran_men),
            contentDescription = if (isWild) "Phóng Bút" else "Rạn Men",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
        )
    }
}
