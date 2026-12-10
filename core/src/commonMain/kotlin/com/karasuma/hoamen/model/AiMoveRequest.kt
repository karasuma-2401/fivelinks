package com.karasuma.hoamen.model

import com.karasuma.hoamen.ai.Difficulty
import com.karasuma.hoamen.domain.GameState
import com.karasuma.hoamen.domain.PlayerId
import kotlinx.serialization.Serializable

@Serializable
data class AiMoveRequest(
    val gameState: GameState,
    val playerId: PlayerId,
    val difficulty: Difficulty = Difficulty.EASY,
)
