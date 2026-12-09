package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.TextUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.PlayerId
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.primaryColor

@Composable
fun GameHeader(
    gameState: GameState,
    isAiThinking: Boolean,
    elapsedSeconds: Int,
    onRestartClick: (() -> Unit)?,
    onRulesClick: () -> Unit = {},
    onMenuClick: () -> Unit,
    viewerId: PlayerId? = null,
    turnSecondsRemaining: Int? = null,
    modifier: Modifier = Modifier
) {
    val currentPlayer = gameState.currentPlayer
    val humanCount = gameState.players.count { !it.isAi }
    val isThinking = isAiThinking && currentPlayer.isAi
    val titleKey = when {
        isThinking -> "AI_THINKING"
        viewerId != null && currentPlayer.id == viewerId -> "Lượt Của Bạn"
        viewerId != null -> "Lượt Của ${currentPlayer.name}"
        currentPlayer.isAi -> "Lượt Của AI"
        humanCount == 1 -> "Lượt Của Bạn"
        else -> "Lượt Đội ${currentPlayer.team.displayName()}"
    }
    val teams = gameState.players.map { it.team }.distinct()

    fun teamLabel(team: Team): String {
        val members = gameState.players.filter { it.team == team }
        return when {
            viewerId != null && members.any { it.id == viewerId } -> "BẠN"
            viewerId != null -> "ĐỐI THỦ"
            members.any { it.isAi } -> "AI"
            humanCount == 1 -> "BẠN"
            else -> team.label()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TurnDot(color = currentPlayer.team.primaryColor(), pulsing = isAiThinking)
            Spacer(modifier = Modifier.width(10.dp))
            AnimatedContent(
                targetState = titleKey,
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 2 }) togetherWith
                        (fadeOut() + slideOutVertically { -it / 2 })
                },
                modifier = Modifier.weight(1f)
            ) { key ->
                if (key == "AI_THINKING") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Suy nghĩ",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        ThinkingAnimatedDots(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 17.sp
                        )
                    }
                } else {
                    Text(
                        text = key,
                        fontFamily = ChuDauCalligraphyFont,
                        fontSize = 26.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.2.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HeaderIconButton(LineIcon.Help, "Luật chơi", onRulesClick)
            Spacer(modifier = Modifier.width(8.dp))
            if (onRestartClick != null) {
                HeaderIconButton(LineIcon.Restart, "Chơi lại", onRestartClick)
                Spacer(modifier = Modifier.width(8.dp))
            }
            HeaderIconButton(LineIcon.Menu, "Về menu", onMenuClick)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Scoreboard in the reference's stats style: big figures, tiny spaced labels.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            teams.forEach { team ->
                ScoreStat(
                    count = gameState.sequencesOf(team),
                    target = gameState.config.sequenceToWin,
                    label = teamLabel(team),
                    color = team.primaryColor()
                )
            }
            DeckStat(deckSize = gameState.deck.size)
            Stat(value = "${gameState.turnNumber + 1}", label = "LƯỢT")
            Stat(
                value = turnSecondsRemaining?.let(::formatElapsed) ?: formatElapsed(elapsedSeconds),
                label = if (turnSecondsRemaining != null) "CÒN LẠI" else "THỜI GIAN"
            )
        }
    }
}

/** Team colour name as shown to players ("Xanh", "Đỏ", ...). */
fun Team.displayName(): String = when (this) {
    Team.BLUE -> "Xanh"
    Team.RED -> "Đỏ"
    Team.GREEN -> "Xanh lá"
}

fun Team.label(): String = displayName().uppercase()

/** mm:ss, or h:mm:ss past the hour. */
fun formatElapsed(totalSeconds: Int): String {
    fun two(value: Int) = value.toString().padStart(2, '0')
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "$hours:${two(minutes)}:${two(seconds)}" else "${two(minutes)}:${two(seconds)}"
}

/** Tabular figures keep the timer from jittering as digits change. */
private val StatValueStyle = TextStyle(
    fontSize = 22.sp,
    lineHeight = 26.sp,
    fontWeight = FontWeight.ExtraBold,
    fontFeatureSettings = "tnum"
)

@Composable
private fun DeckStat(deckSize: Int) {
    Column(horizontalAlignment = Alignment.Start) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Miniature stacked Chu Đậu porcelain card-back deck icon
            Box(
                modifier = Modifier.size(width = 22.dp, height = 26.dp),
                contentAlignment = Alignment.Center
            ) {
                PorcelainCardBack(
                    width = 16.dp,
                    modifier = Modifier.rotate(-8f)
                )
                PorcelainCardBack(
                    width = 16.dp,
                    modifier = Modifier.rotate(6f)
                )
            }
            Text(
                text = "$deckSize",
                style = StatValueStyle,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        StatLabel("THẺ MẪU")
    }
}

@Composable
private fun StatLabel(text: String) {
    Text(
        text = text,
        fontSize = 9.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun Stat(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = LocalTextStyle.current.merge(StatValueStyle),
            color = MaterialTheme.colorScheme.onBackground
        )
        StatLabel(label)
    }
}

@Composable
private fun ScoreStat(count: Int, target: Int, label: String, color: Color) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = color)) { append("$count") }
                withStyle(SpanStyle(color = muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)) {
                    append("/$target")
                }
            },
            style = LocalTextStyle.current.merge(StatValueStyle)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(4.dp))
            StatLabel(label)
        }
    }
}

@Composable
private fun TurnDot(color: Color, pulsing: Boolean) {
    val alpha = if (pulsing && !LocalReduceMotion.current) {
        val pulse by rememberInfiniteTransition().animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            )
        )
        pulse
    } else {
        1f
    }
    Box(
        modifier = Modifier
            .size(10.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun HeaderIconButton(
    icon: LineIcon,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        LineIconView(
            icon = icon,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun ThinkingAnimatedDots(
    color: Color = MaterialTheme.colorScheme.onBackground,
    fontSize: TextUnit = 17.sp,
    maxDots: Int = 4,
    intervalMs: Long = 260L,
    modifier: Modifier = Modifier
) {
    val dotCount by produceState(initialValue = 1) {
        while (isActive) {
            delay(intervalMs)
            value = (value % maxDots) + 1
        }
    }
    Text(
        text = ".".repeat(dotCount),
        fontSize = fontSize,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.sp,
        color = color,
        modifier = modifier.widthIn(min = 28.dp)
    )
}
