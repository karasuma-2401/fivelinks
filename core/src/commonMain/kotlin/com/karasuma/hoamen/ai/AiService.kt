package com.karasuma.hoamen.ai

import com.karasuma.hoamen.domain.GameState
import com.karasuma.hoamen.domain.Move
import com.karasuma.hoamen.domain.PlayerId
import kotlinx.serialization.Serializable

@Serializable
enum class Difficulty (val topK: Int, val temperature: Double) {
    EASY(5, 0.9),
    MEDIUM(3, 0.35),
    HARD(1, 0.0),
}

interface AiService {
    suspend fun chooseMove(state: GameState, playerId: PlayerId, difficulty: Difficulty): Move
}