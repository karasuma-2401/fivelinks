package com.karasuma.hoamen.ai.eval

import com.karasuma.hoamen.domain.GameState
import com.karasuma.hoamen.domain.Move
import com.karasuma.hoamen.domain.PlayerId
import com.karasuma.hoamen.domain.Team

fun interface IPositionEvaluator {
    fun value(state: GameState, perspective: Team): Float
}

fun interface IPolicyPrior {
    fun priors(state: GameState, playerId: PlayerId, moves: List<Move>): FloatArray
}

data class EvalResult(
    val value: Float,
    val priors: FloatArray?,
)

interface IEvaluationEngine {
    suspend fun evaluate(
        state: GameState,
        perspective: Team,
        playerId: PlayerId,
        moves: List<Move>,
        wantPriors: Boolean,
    ): EvalResult
}
