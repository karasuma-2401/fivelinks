package com.karasuma.hoamen.model

import com.karasuma.hoamen.protocol.ErrorCodes
import kotlinx.serialization.Serializable

@Serializable
data class ErrorResponse(
    val code: ErrorCodes,
    val message: String,
    val details: String? = null
)
