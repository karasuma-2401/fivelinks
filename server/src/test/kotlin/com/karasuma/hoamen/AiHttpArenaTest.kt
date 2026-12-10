package com.karasuma.hoamen

import com.karasuma.hoamen.database.LeaderboardDatabase
import com.karasuma.hoamen.ai.Difficulty
import com.karasuma.hoamen.ai.HeuristicEvaluator
import com.karasuma.hoamen.domain.GameConfig
import com.karasuma.hoamen.domain.GameEngine
import com.karasuma.hoamen.domain.GameState
import com.karasuma.hoamen.domain.Move
import com.karasuma.hoamen.domain.Player
import com.karasuma.hoamen.domain.Team
import com.karasuma.hoamen.model.AiMoveRequest
import com.karasuma.hoamen.model.AiMoveResponse
import com.karasuma.hoamen.model.NewGameRequest
import com.karasuma.hoamen.protocol.ProtocolJson
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class AiHttpArenaTest {

    private fun playersMatchingGameRoute(config: GameConfig): List<Player> =
        config.teamsByPlayerIndex.mapIndexed { index, team ->
            Player(id = "p$index", name = team.name, team = team, isAi = true)
        }

    private suspend fun playInProcess(seed: Long): Team? {
        val config = GameConfig.forPlayer(2, 2, seed)
        val ai = HeuristicEvaluator(random = Random(0))
        var state = GameEngine.initialize(config, playersMatchingGameRoute(config))
        var guard = 0
        while (!state.isGameOver && guard++ < 500) {
            val move = ai.chooseMove(state, state.currentPlayer.id, Difficulty.HARD)
            state = GameEngine.applyMove(state, move).getOrThrow()
        }
        return state.winner
    }

    @Test
    fun httpArena_hard_matchesInProcessForSameSeeds() = testApplication {
        application { module(HeuristicEvaluator(random = Random(0)), database = LeaderboardDatabase(inMemoryOnly = true)) }

        suspend fun playViaHttp(seed: Long): Team? {
            val created = client.post("/game/new") {
                contentType(ContentType.Application.Json)
                setBody(
                    ProtocolJson.encodeToString(
                        NewGameRequest.serializer(),
                        NewGameRequest(playerCount = 2, teamCount = 2, seed = seed),
                    ),
                )
            }
            assertEquals(HttpStatusCode.Created, created.status)
            var state = ProtocolJson.decodeFromString(GameState.serializer(), created.bodyAsText())
            var guard = 0
            while (!state.isGameOver && guard++ < 500) {
                val res = client.post("/ai/move") {
                    contentType(ContentType.Application.Json)
                    setBody(
                        ProtocolJson.encodeToString(
                            AiMoveRequest.serializer(),
                            AiMoveRequest(state, state.currentPlayer.id, Difficulty.HARD),
                        ),
                    )
                }
                assertEquals(HttpStatusCode.OK, res.status, res.bodyAsText())
                val move = ProtocolJson.decodeFromString(AiMoveResponse.serializer(), res.bodyAsText()).move
                state = GameEngine.applyMove(state, move).getOrThrow()
            }
            return state.winner
        }

        for (seed in 1000L..1004L) {
            assertEquals(
                playInProcess(seed),
                playViaHttp(seed),
                "winner mismatch for seed=$seed",
            )
        }
    }
}
