package com.karasuma.fivelinks.fivelinks_cmp.ui.screens.game

import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.Move
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.domain.isJack
import com.karasuma.fivelinks.fivelinks_cmp.domain.isTamQuy
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.GameNotice
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.LineIcon
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.displayName
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.BrandRed
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GoldAccent
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.primaryColor

/**
 * Describes what changed between two consecutive states, or null when there is
 * nothing worth announcing (a new game, the player's own move against the AI,
 * or the final move, which the end screen covers).
 */
internal fun moveNotice(previous: GameState, current: GameState, id: Long): GameNotice? {
    if (current.turnNumber <= previous.turnNumber || current.isGameOver) return null
    val soloVsAi = current.players.count { !it.isAi } == 1
    // A turn went by without a new move: that player had nothing playable.
    if (current.lastMove == previous.lastMove) {
        val passer = previous.currentPlayer
        return GameNotice(
            id = id,
            text = "${actorName(passer.team, current, soloVsAi)} hết nước đi, bỏ lượt",
            accent = passer.team.primaryColor(),
            icon = LineIcon.Restart
        )
    }
    val move = current.lastMove ?: return null
    val mover = current.players.firstOrNull { it.id == move.playerId } ?: return null

    // A completed sequence matters more than the move that made it.
    val newSequence = current.completedSequence.firstOrNull { it !in previous.completedSequence }
    if (newSequence != null) {
        val team = newSequence.team
        return GameNotice(
            id = id,
            text = "${actorName(team, current, soloVsAi)} kết thành 1 mạch Ngũ Liên! " +
                "(${current.sequencesOf(team)}/${current.config.sequenceToWin})",
            accent = team.primaryColor(),
            icon = LineIcon.Star
        )
    }

    val isTamQuyFireBonus = move is Move.Place &&
        move.card.rank.isTamQuy() &&
        current.config.enableTacticalCrafting &&
        current.kilnFireOf(mover.team) > previous.kilnFireOf(mover.team)

    // Against the AI the player already knows what they just did, except for signature moments.
    if (soloVsAi && !mover.isAi && move !is Move.DivineWipe && move !is Move.CraftTuQuy && !isTamQuyFireBonus) return null

    val actor = actorName(mover.team, current, soloVsAi)
    val teamColor = mover.team.primaryColor()
    return when (move) {
        is Move.Place -> when {
            move.card.isJack() -> GameNotice(id, "$actor dùng Phóng Bút, điểm men vào", teamColor, LineIcon.Sparkle, current.board.cardAt(move.position))
            isTamQuyFireBonus -> GameNotice(id, "$actor điểm Tam Quý (+1 Hỏa Lực) tại", GoldAccent, LineIcon.KilnFlame, current.board.cardAt(move.position))
            else -> GameNotice(id, "$actor điểm men vào", teamColor, LineIcon.Chip, current.board.cardAt(move.position))
        }
        is Move.CraftPlace ->
            GameNotice(id, "$actor Phối Men hợp đôi, điểm tự do vào", teamColor, LineIcon.Sparkle, current.board.cardAt(move.position))
        is Move.CraftTuQuy ->
            GameNotice(id, "$actor khai lò Tứ Quý · Tráng Men Khóa tại", GoldAccent, LineIcon.Sparkle, current.board.cardAt(move.position), emphasis = true)
        is Move.Remove, is Move.CraftRemove, is Move.KilnRemove -> {
            val position = when (move) {
                is Move.Remove -> move.position
                is Move.CraftRemove -> move.position
                is Move.KilnRemove -> move.position
            }
            val source = if (move is Move.KilnRemove) "dùng Hỏa Lực Rạn Men gỡ quân tại" else "dùng Rạn Men gỡ quân tại"
            GameNotice(id, "$actor $source", BrandRed, LineIcon.Crosshair, current.board.cardAt(position))
        }
        is Move.KilnPlace ->
            GameNotice(id, "$actor dùng Hỏa Lực điểm men vào", GoldAccent, LineIcon.KilnFlame, current.board.cardAt(move.position))
        is Move.KilnGlaze ->
            GameNotice(id, "$actor dùng Hỏa Lực Tráng Men Khóa tại", GoldAccent, LineIcon.Star, current.board.cardAt(move.position))
        is Move.DivineWipe -> {
            val text = when {
                !soloVsAi -> "$actor kích hoạt Hỏa Biến Nhất Sắc!"
                mover.isAi -> "AI kích hoạt Hỏa Biến Nhất Sắc! Quân chưa khóa bị rạn vỡ"
                else -> "Hỏa Biến Nhất Sắc! Quét sạch quân chưa khóa của đối thủ"
            }
            GameNotice(id, text, GoldAccent, LineIcon.KilnFlame, emphasis = true)
        }
        is Move.SwapDeadCard -> GameNotice(id, "$actor đổi một thẻ mẫu hết ô", teamColor, LineIcon.Restart)
    }
}

private fun actorName(team: Team, state: GameState, soloVsAi: Boolean): String {
    val members = state.players.filter { it.team == team }
    return when {
        members.any { it.isAi } -> "AI"
        soloVsAi -> "Bạn"
        else -> "Đội ${team.displayName()}"
    }
}
