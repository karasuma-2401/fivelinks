package com.karasuma.hoamen.ai.debug

import com.karasuma.hoamen.ai.EvalMode
import com.karasuma.hoamen.ai.search.MoveKey

data class AiDebugInfo(
    val tacticalHit: Boolean,
    val simulationsRun: Int,
    val determinizations: Int,
    val chosenKey: MoveKey,
    val evalMode: EvalMode,
)
