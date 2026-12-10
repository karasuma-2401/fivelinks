package com.karasuma.hoamen.route

import com.karasuma.hoamen.ai.AiFacadeService
import com.karasuma.hoamen.ai.AiService
import com.karasuma.hoamen.ai.HeuristicEvaluator
import com.karasuma.hoamen.model.AiMoveRequest
import com.karasuma.hoamen.model.AiMoveResponse
import com.karasuma.hoamen.model.ErrorResponse
import com.karasuma.hoamen.protocol.ErrorCodes
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.aiRoute(ai: AiService = AiFacadeService()) {
    route("/ai") {
        post("/move") {
            val request = call.receive<AiMoveRequest>()
            val move = runCatching {
                ai.chooseMove(request.gameState, request.playerId, request.difficulty)
            }.getOrElse {
                val errorResponse = ErrorResponse(ErrorCodes.INVALID_REQUEST, "Invalid request: ${it.message}")
                call.respond(HttpStatusCode.BadRequest, errorResponse)
                return@post
            }
            call.respond(HttpStatusCode.OK, AiMoveResponse(move))
        }
    }

}