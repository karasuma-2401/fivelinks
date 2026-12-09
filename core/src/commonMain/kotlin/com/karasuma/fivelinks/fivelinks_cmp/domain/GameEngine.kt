package com.karasuma.fivelinks.fivelinks_cmp.domain

import kotlin.math.abs

object GameEngine {
    fun initialize(
        config: GameConfig,
        players: List<Player>
    ): GameState {
        require(players.size == config.playerCount) { "Invalid number of players" }
        require(players.map { it.id }.toSet().size == players.size) { "Player IDs must be unique" }
        var deck: Deck = Deck.twoShuffleDeck(config.seed)
        val hands = mutableMapOf<PlayerId, Hand>()

        for (player in players) {
            val drawn = mutableListOf<Card>()
            repeat(config.handSize) {
                val (card, restOfDeck) = deck.draw()
                card?.let { drawn.add(it) }
                deck = restOfDeck
            }
            hands[player.id] = Hand(drawn)
        }
        return GameState(
            config = config,
            hands = hands,
            board = Board.standard,
            chips = ChipMap(),
            deck = deck,
            discard = emptyList(),
            players = players,
            currentPlayerIndex = 0
        )
    }

    fun applyMove(state: GameState, move: Move): Result<GameState> {
        val validation = MoveValidator.validate(move, state)
        if (validation.isFailure) return Result.failure(validation.exceptionOrNull()!!)

        val next = when (move) {
            is Move.Place -> applyPlace(state, move)
            is Move.Remove -> applyRemove(state, move)
            is Move.SwapDeadCard -> applySwapDeadCard(state, move)
            is Move.CraftPlace -> applyCraftPlace(state, move)
            is Move.CraftRemove -> applyCraftRemove(state, move)
            is Move.CraftTuQuy -> applyCraftTuQuy(state, move)
            is Move.DivineWipe -> applyDivineWipe(state, move)
            is Move.KilnPlace -> applyKilnPlace(state, move)
            is Move.KilnRemove -> applyKilnRemove(state, move)
            is Move.KilnGlaze -> applyKilnGlaze(state, move)
        }
        return Result.success(next)
    }

    fun advanceTurn(state: GameState): GameState {
        val nextPlayerIndex = (state.currentPlayerIndex + 1) % state.players.size
        return state.copy(currentPlayerIndex = nextPlayerIndex, turnNumber = state.turnNumber + 1)
    }

    /**
     * Late in a game the deck can run dry and leave the player to move with nothing
     * playable. They pass; if nobody can play any more, the game ends in a draw.
     * Call it after every turn change (moves, timeouts) and at the start of a game.
     */
    fun skipStuckTurns(state: GameState): SkippedTurns {
        if (state.isGameOver) return SkippedTurns(state, emptyList())
        var current = state
        val passed = mutableListOf<PlayerId>()
        repeat(state.players.size) {
            if (legalMoves(current, current.currentPlayer.id).isNotEmpty()) return SkippedTurns(current, passed)
            passed += current.currentPlayer.id
            current = advanceTurn(current)
        }
        return SkippedTurns(current.copy(isDraw = true), passed)
    }

    /**
     * Awards +1 Hỏa Lực Lò Nung (capped at [GameState.MAX_KILN_FIRE]) when playing in tactical mode
     * and the player performs a qualifying ceramic-craft action:
     * playing a Tam Quý card (1 Độc Bản · 11 Trân · 12 Kiệt), placing near a corner, or cutting an opponent line.
     */
    internal fun shouldAwardKilnFireForPlace(
        stateBefore: GameState,
        pos: BoardPosition,
        team: Team,
        card: Card? = null
    ): Boolean {
        if (!stateBefore.config.enableTacticalCrafting) return false
        if (card?.rank?.isTamQuy() == true) return true
        if (isNearCorner(pos)) return true
        val lines = BoardLines.throughPosition[pos] ?: return false
        val oppTeams = stateBefore.config.teams - team
        for (line in lines) {
            for (opp in oppTeams) {
                val status = lineStatus(stateBefore, line, opp)
                if (status.own >= 2 && status.opponent == 0) return true
            }
        }
        return false
    }

    private fun isNearCorner(pos: BoardPosition): Boolean =
        BoardPosition.corners.any { c -> abs(c.row - pos.row) <= 1 && abs(c.column - pos.column) <= 1 }

    private fun withAwardedKilnFire(before: GameState, after: GameState, team: Team, gained: Boolean): GameState {
        if (!before.config.enableTacticalCrafting || !gained) return after
        val next = (before.kilnFireOf(team) + 1).coerceAtMost(GameState.MAX_KILN_FIRE)
        return after.copy(kilnFire = after.kilnFire + (team to next))
    }

    private fun withSpentKilnFire(state: GameState, team: Team): GameState =
        state.copy(kilnFire = state.kilnFire + (team to 0))

    fun applyPlace(state: GameState, move: Move.Place): GameState {
        val player = state.players.first { it.id == move.playerId }
        val gainedFire = shouldAwardKilnFireForPlace(state, move.position, player.team, move.card)
        val chipsAfter = state.chips.place(move.position, player.team)
        val handAfter = state.handOf(player).without(move.card)
        val (card, deck) = state.deck.draw()
        val handFinal = if (card != null) handAfter.with(card) else handAfter
        val placed = withAwardedKilnFire(
            before = state,
            after = state.copy(
                chips = chipsAfter,
                deck = deck,
                hands = state.hands.plus(player.id to handFinal),
                lastMove = move,
                discard = state.discard.plus(move.card)
            ),
            team = player.team,
            gained = gainedFire,
        )
        return finishPlacement(placed, player.team)
    }

    fun applyRemove(state: GameState, move: Move.Remove): GameState {
        val player = state.players.first { it.id == move.playerId }
        val chipsAfter = state.chips.remove(move.position)
        val handAfter = state.handOf(player).without(move.card)
        val (card, deck) = state.deck.draw()
        val handFinal = if (card != null) handAfter.with(card) else handAfter

        val removed = withAwardedKilnFire(
            before = state,
            after = state.copy(
                hands = state.hands.plus(player.id to handFinal),
                chips = chipsAfter,
                deck = deck,
                discard = state.discard.plus(move.card),
                lastMove = move,
            ),
            team = player.team,
            gained = true,
        )
        return advanceTurn(removed)
    }

    fun applySwapDeadCard(state: GameState, move: Move.SwapDeadCard): GameState {
        val player = state.players.first { it.id == move.playerId }
        val handAfter = state.handOf(player).without(move.card)
        val (card, deck) = state.deck.draw()
        val handFinal = if (card != null) handAfter.with(card) else handAfter

        val swapped = state.copy(
            hands = state.hands.plus(player.id to handFinal),
            deck = deck,
            lastMove = move,
            discard = state.discard.plus(move.card)
        )
        return advanceTurn(swapped)
    }

    fun applyCraftPlace(state: GameState, move: Move.CraftPlace): GameState {
        val player = state.players.first { it.id == move.playerId }
        val gainedFire = shouldAwardKilnFireForPlace(state, move.position, player.team)
        val chipsAfter = state.chips.place(move.position, player.team)
        val cardsToDiscard = listOf(move.card1, move.card2)
        val handAfter = state.handOf(player).withoutAll(cardsToDiscard)
        val (drawnCards, deckAfter) = drawCards(state.deck, cardsToDiscard.size)
        val handFinal = handAfter.withAll(drawnCards)

        val placed = withAwardedKilnFire(
            before = state,
            after = state.copy(
                chips = chipsAfter,
                deck = deckAfter,
                hands = state.hands.plus(player.id to handFinal),
                lastMove = move,
                discard = state.discard.plus(cardsToDiscard)
            ),
            team = player.team,
            gained = gainedFire,
        )
        return finishPlacement(placed, player.team)
    }

    fun applyCraftTuQuy(state: GameState, move: Move.CraftTuQuy): GameState {
        val player = state.players.first { it.id == move.playerId }
        val gainedFire = shouldAwardKilnFireForPlace(state, move.position, player.team)
        val chipsAfter = state.chips.place(move.position, player.team)
        val handAfter = state.handOf(player).withoutAll(move.cards)
        val (drawnCards, deckAfter) = drawCards(state.deck, move.cards.size)
        val handFinal = handAfter.withAll(drawnCards)

        val placed = withAwardedKilnFire(
            before = state,
            after = state.copy(
                chips = chipsAfter,
                glazedPositions = state.glazedPositions + move.position,
                deck = deckAfter,
                hands = state.hands.plus(player.id to handFinal),
                lastMove = move,
                discard = state.discard.plus(move.cards)
            ),
            team = player.team,
            gained = gainedFire,
        )
        return finishPlacement(placed, player.team)
    }

    internal fun finishPlacement(placed: GameState, team: Team): GameState {
        val scored = scorePlacement(placed, team)
        return if (scored.winner != null) scored else advanceTurn(scored)
    }

    internal fun scorePlacement(placed: GameState, team: Team): GameState {
        val newSeqs = SequenceDetector.findSequence(placed, team)
        val withSeqs = if (newSeqs.isEmpty()) placed else placed.copy(completedSequence = placed.completedSequence.plus(newSeqs))
        return withSeqs.copy(winner = WinDetector.detect(withSeqs))
    }

    fun applyCraftRemove(state: GameState, move: Move.CraftRemove): GameState {
        val player = state.players.first { it.id == move.playerId }
        val chipsAfter = state.chips.remove(move.position)
        val cardsToDiscard = listOf(move.card1, move.card2)
        val handAfter = state.handOf(player).withoutAll(cardsToDiscard)
        val (drawnCards, deckAfter) = drawCards(state.deck, cardsToDiscard.size)
        val handFinal = handAfter.withAll(drawnCards)

        val removed = withAwardedKilnFire(
            before = state,
            after = state.copy(
                hands = state.hands.plus(player.id to handFinal),
                chips = chipsAfter,
                deck = deckAfter,
                discard = state.discard.plus(cardsToDiscard),
                lastMove = move
            ),
            team = player.team,
            gained = true,
        )
        return advanceTurn(removed)
    }

    /**
     * Hỏa Biến Nhất Sắc: sweeps all unlocked, unglazed opponent chips while keeping
     * completed 5-link sequences and Tráng Men Khóa protected chips intact.
     */
    fun applyDivineWipe(state: GameState, move: Move.DivineWipe): GameState {
        val player = state.players.first { it.id == move.playerId }
        val chipsAfter = state.chips.filterPositions { pos, team ->
            team == player.team || state.isProtected(pos)
        }
        val handAfter = state.handOf(player).withoutAll(move.cards)
        val (drawnCards, deckAfter) = drawCards(state.deck, move.cards.size)
        val handFinal = handAfter.withAll(drawnCards)

        val wiped = state.copy(
            hands = state.hands.plus(player.id to handFinal),
            chips = chipsAfter,
            deck = deckAfter,
            discard = state.discard.plus(move.cards),
            lastMove = move
        )
        return advanceTurn(wiped)
    }

    fun applyKilnPlace(state: GameState, move: Move.KilnPlace): GameState {
        val player = state.players.first { it.id == move.playerId }
        val placed = withSpentKilnFire(state, player.team).copy(
            chips = state.chips.place(move.position, player.team),
            lastMove = move,
        )
        return finishPlacement(placed, player.team)
    }

    fun applyKilnRemove(state: GameState, move: Move.KilnRemove): GameState {
        val player = state.players.first { it.id == move.playerId }
        val removed = withSpentKilnFire(state, player.team).copy(
            chips = state.chips.remove(move.position),
            lastMove = move,
        )
        return advanceTurn(removed)
    }

    fun applyKilnGlaze(state: GameState, move: Move.KilnGlaze): GameState {
        val player = state.players.first { it.id == move.playerId }
        val glazed = withSpentKilnFire(state, player.team).copy(
            glazedPositions = state.glazedPositions + move.position,
            lastMove = move,
        )
        return advanceTurn(glazed)
    }

    private fun drawCards(deck: Deck, count: Int): Pair<List<Card>, Deck> {
        var currentDeck = deck
        val drawn = mutableListOf<Card>()
        repeat(count) {
            val (card, nextDeck) = currentDeck.draw()
            if (card != null) {
                drawn.add(card)
                currentDeck = nextDeck
            }
        }
        return drawn to currentDeck
    }

    fun legalMoves(state: GameState, playerId: PlayerId): List<Move> =
        legalMoves(state, playerId, allTacticalCombinations = false)

    internal fun legalMoves(state: GameState, playerId: PlayerId, allTacticalCombinations: Boolean): List<Move> {
        if (state.isGameOver) return emptyList()
        val player = state.players.firstOrNull { it.id == playerId } ?: return emptyList()
        if (state.currentPlayer.id != playerId) return emptyList()

        val moves = mutableListOf<Move>()
        for (card in state.handOf(player).cards.distinct()) {
            when {
                card.isTwoEyedJack() -> {
                    for (pos in BoardPosition.all) {
                        if (state.board.isCorner(pos)) continue
                        if (state.chips.contains(pos)) continue

                        moves += Move.Place(player.id, card, pos)
                    }
                }
                card.isOneEyedJack() -> {
                    for (pos in BoardPosition.all) {
                        val chip = state.chips.at(pos) ?: continue
                        if (chip == player.team) continue
                        if (state.isProtected(pos)) continue

                        moves += Move.Remove(player.id, card, pos)
                    }
                }
                else -> {
                    val positions = state.board.positionsOf(card)
                    val openPositions = positions.filter { !state.chips.contains(it) }
                    for (pos in openPositions)
                        moves += Move.Place(player.id, card, pos)

                    if (positions.isNotEmpty() && openPositions.isEmpty() && !state.deck.isEmpty())
                        moves += Move.SwapDeadCard(player.id, card)
                }
            }
        }

        if (state.config.enableTacticalCrafting) {
            val hand = state.handOf(player)
            val openPositions by lazy {
                BoardPosition.all.filter { pos -> !state.board.isCorner(pos) && !state.chips.contains(pos) }
            }
            val removablePositions by lazy {
                BoardPosition.all.filter { pos ->
                    val chip = state.chips.at(pos)
                    chip != null && chip != player.team && !state.isProtected(pos)
                }
            }

            // Tactical: Hỏa Biến Nhất Sắc (5 same-suit cards)
            val flushes = if (allTacticalCombinations) TacticalPatterns.findStraightFlushes(hand)
            else listOfNotNull(TacticalPatterns.findStraightFlush(hand))
            for (flush in flushes) {
                moves += Move.DivineWipe(player.id, flush)
            }

            // Tactical: Tứ Quý Khai Lò (4 suits -> place + glaze lock)
            val tuQuys = if (allTacticalCombinations) TacticalPatterns.findAllTuQuy(hand)
            else listOfNotNull(TacticalPatterns.findTuQuy(hand))
            for (tuQuy in tuQuys) {
                for (pos in openPositions) {
                    moves += Move.CraftTuQuy(player.id, tuQuy, pos)
                }
            }

            // Tactical: Pairs -> CraftPlace
            val pairs = if (allTacticalCombinations) TacticalPatterns.findAllPairs(hand)
            else TacticalPatterns.findPairs(hand)
            for (pair in pairs) {
                for (pos in openPositions) {
                    moves += Move.CraftPlace(player.id, pair.first, pair.second, pos)
                }
            }

            // Tactical: Suited Connectors (1..12 ceramic ring) -> CraftRemove
            val connectors = TacticalPatterns.findSuitedConnectors(hand)
            for (conn in connectors) {
                for (pos in removablePositions) {
                    moves += Move.CraftRemove(player.id, conn.first, conn.second, pos)
                }
            }

            // Kiln Fire (3/3): Điểm Men / Rạn Men / Tráng Men Khóa
            if (state.kilnFireOf(player.team) >= GameState.MAX_KILN_FIRE) {
                for (pos in openPositions) {
                    moves += Move.KilnPlace(player.id, pos)
                }
                for (pos in removablePositions) {
                    moves += Move.KilnRemove(player.id, pos)
                }
                for (pos in BoardPosition.all) {
                    if (state.chips.at(pos) == player.team && !state.isProtected(pos)) {
                        moves += Move.KilnGlaze(player.id, pos)
                    }
                }
            }
        }

        return moves
    }
}

/** Result of [GameEngine.skipStuckTurns]: the state to play on and who had to pass, in order. */
data class SkippedTurns(val state: GameState, val passed: List<PlayerId>)
