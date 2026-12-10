package com.karasuma.hoamen.ai.tactical

import com.karasuma.hoamen.domain.BoardLines
import com.karasuma.hoamen.domain.BoardPosition
import com.karasuma.hoamen.domain.GameState
import com.karasuma.hoamen.domain.Team
import com.karasuma.hoamen.domain.lineStatus

object ThreatDetector {
    fun countOpenFours(state: GameState, team: Team): Int {
        var count = 0
        for (line in BoardLines.all) {
            val s = lineStatus(state, line, team)
            if (s.openForTeam && s.controlledByTeam == 4 && s.empty == 1)  count++
        }
        return count
    }
    fun openFoursEmptyCells(state: GameState, team: Team): Set<BoardPosition> {
        val cells = mutableSetOf<BoardPosition>()
        for (line in BoardLines.all) {
            val s = lineStatus(state, line, team)
            if (s.openForTeam && s.controlledByTeam == 4 && s.empty == 1) {
                line.firstOrNull { state.chips.at(it) == null && !state.board.isCorner(it) }
                ?.let { cells.add(it) }
            }
        }
        return cells
    }
}