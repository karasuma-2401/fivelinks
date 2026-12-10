package com.karasuma.hoamen.model

import com.karasuma.hoamen.domain.Move
import com.karasuma.hoamen.domain.PlayerId
import kotlinx.serialization.Serializable

@Serializable
data class AiMoveResponse(
    val move: Move
)
