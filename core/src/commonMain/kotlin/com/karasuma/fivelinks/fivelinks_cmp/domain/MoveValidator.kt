package com.karasuma.fivelinks.fivelinks_cmp.domain

object MoveValidator {
    fun validate(move: Move, state: GameState): Result<Unit> {
        if (state.isGameOver) return Result.failure(IllegalStateException("Game is over!"))

        val player = state.players.firstOrNull { it.id == move.playerId }
            ?: return Result.failure(IllegalStateException("Player not found!"))

        if (player.id != state.currentPlayer.id) return Result.failure(IllegalStateException("It's not your turn"))

        val hand = state.handOf(player)

        return when (move) {
            is Move.Place -> {
                if (move.card !in hand) return Result.failure(IllegalStateException("Card not in hand"))
                validatePlace(state, move, player)
            }
            is Move.Remove -> {
                if (move.card !in hand) return Result.failure(IllegalStateException("Card not in hand"))
                validateRemove(state, move, player)
            }
            is Move.SwapDeadCard -> {
                if (move.card !in hand) return Result.failure(IllegalStateException("Card not in hand"))
                validateSwapDeadCard(state, move, player)
            }
            is Move.CraftPlace -> validateCraftPlace(state, move, player)
            is Move.CraftRemove -> validateCraftRemove(state, move, player)
            is Move.CraftTuQuy -> validateCraftTuQuy(state, move, player)
            is Move.DivineWipe -> validateDivineWipe(state, move, player)
            is Move.KilnPlace -> validateKilnPlace(state, move, player)
            is Move.KilnRemove -> validateKilnRemove(state, move, player)
            is Move.KilnGlaze -> validateKilnGlaze(state, move, player)
        }
    }

    private fun validatePlace(state: GameState, move: Move.Place, player: Player): Result<Unit> {
        if (state.board.isCorner(move.position)) return Result.failure(IllegalStateException("Cannot place on a corner"))
        if (state.chips.at(move.position) != null) return Result.failure(IllegalStateException("Position is already occupied!"))

        if (move.card.isTwoEyedJack()) return Result.success(Unit)
        if (move.card.isOneEyedJack()) return Result.failure(IllegalStateException("Cannot place a one-eyed jack"))

        val boardCard = state.board.cardAt(move.position)
        if (boardCard != null && boardCard != move.card) {
            return Result.failure(IllegalStateException("Cannot place a card that is not the same as the one on the board"))
        }
        return Result.success(Unit)
    }

    private fun validateRemove(state: GameState, move: Move.Remove, player: Player): Result<Unit> {
        if (!move.card.isOneEyedJack()) return Result.failure(IllegalStateException("Remove requires a one-eyed Jack"))
        return validateRemovableOpponentChip(state, move.position, player)
    }

    private fun validateRemovableOpponentChip(state: GameState, position: BoardPosition, player: Player): Result<Unit> {
        val chipTeam = state.chips.at(position) ?: return Result.failure(IllegalStateException("no chip at $position"))
        if (chipTeam == player.team) return Result.failure(IllegalStateException("cannot remove own team's chip"))
        if (position in state.glazedPositions) {
            return Result.failure(IllegalStateException("cannot remove a chip that is glaze-protected"))
        }
        val locked = state.completedSequence.any { it.positions.contains(position) }
        if (locked) return Result.failure(IllegalStateException("cannot remove a chip that is locked"))
        return Result.success(Unit)
    }

    private fun validateSwapDeadCard(state: GameState, move: Move.SwapDeadCard, player: Player): Result<Unit> {
        if (move.card.isJack()) return Result.failure(IllegalStateException("Jacks are never dead"))
        val positions = state.board.positionsOf(move.card)
        if (positions.isEmpty()) return Result.failure(IllegalStateException("card ${move.card} is not on the board"))
        if (positions.any { !state.chips.contains(it) }) return Result.failure(IllegalStateException("card ${move.card} is not dead"))
        if (state.deck.isEmpty()) return Result.failure(IllegalStateException("cannot swap: draw pile is empty"))
        return Result.success(Unit)
    }

    private fun validateCraftPlace(state: GameState, move: Move.CraftPlace, player: Player): Result<Unit> {
        if (!state.config.enableTacticalCrafting) {
            return Result.failure(IllegalStateException("Tactical crafting is disabled in this game mode"))
        }
        val hand = state.handOf(player)
        if (!hand.hasCards(listOf(move.card1, move.card2))) {
            return Result.failure(IllegalStateException("Player does not hold both crafting cards in hand"))
        }
        if (!TacticalPatterns.isPair(move.card1, move.card2)) {
            return Result.failure(IllegalStateException("CraftPlace requires two cards of the same rank (pair)"))
        }
        if (state.board.isCorner(move.position)) {
            return Result.failure(IllegalStateException("Cannot place on a corner"))
        }
        if (state.chips.at(move.position) != null) {
            return Result.failure(IllegalStateException("Position is already occupied!"))
        }
        return Result.success(Unit)
    }

    private fun validateCraftRemove(state: GameState, move: Move.CraftRemove, player: Player): Result<Unit> {
        if (!state.config.enableTacticalCrafting) {
            return Result.failure(IllegalStateException("Tactical crafting is disabled in this game mode"))
        }
        val hand = state.handOf(player)
        if (!hand.hasCards(listOf(move.card1, move.card2))) {
            return Result.failure(IllegalStateException("Player does not hold both crafting cards in hand"))
        }
        if (!TacticalPatterns.isSuitedConnector(move.card1, move.card2)) {
            return Result.failure(IllegalStateException("CraftRemove requires two suited connector cards"))
        }
        return validateRemovableOpponentChip(state, move.position, player)
    }

    private fun validateCraftTuQuy(state: GameState, move: Move.CraftTuQuy, player: Player): Result<Unit> {
        if (!state.config.enableTacticalCrafting) {
            return Result.failure(IllegalStateException("Tactical crafting is disabled in this game mode"))
        }
        if (move.cards.size != 4) {
            return Result.failure(IllegalStateException("CraftTuQuy requires exactly 4 cards"))
        }
        val hand = state.handOf(player)
        if (!hand.hasCards(move.cards)) {
            return Result.failure(IllegalStateException("Player does not hold all 4 Tứ Quý cards in hand"))
        }
        if (!TacticalPatterns.isTuQuy(move.cards)) {
            return Result.failure(IllegalStateException("CraftTuQuy requires 4 cards of all 4 Tứ Quý suits"))
        }
        if (state.board.isCorner(move.position)) {
            return Result.failure(IllegalStateException("Cannot place on a corner"))
        }
        if (state.chips.at(move.position) != null) {
            return Result.failure(IllegalStateException("Position is already occupied!"))
        }
        return Result.success(Unit)
    }

    private fun validateDivineWipe(state: GameState, move: Move.DivineWipe, player: Player): Result<Unit> {
        if (!state.config.enableTacticalCrafting) {
            return Result.failure(IllegalStateException("Tactical crafting is disabled in this game mode"))
        }
        if (move.cards.size != 5) {
            return Result.failure(IllegalStateException("DivineWipe requires exactly 5 cards"))
        }
        val hand = state.handOf(player)
        if (!hand.hasCards(move.cards)) {
            return Result.failure(IllegalStateException("Player does not hold all 5 cards in hand"))
        }
        if (!TacticalPatterns.isHoaBien(move.cards)) {
            return Result.failure(IllegalStateException("DivineWipe requires 5 cards of the same Tứ Quý suit"))
        }
        return Result.success(Unit)
    }

    private fun validateKilnReady(state: GameState, player: Player): Result<Unit> {
        if (!state.config.enableTacticalCrafting) {
            return Result.failure(IllegalStateException("Kiln fire is disabled in classic mode"))
        }
        if (state.kilnFireOf(player.team) < GameState.MAX_KILN_FIRE) {
            return Result.failure(IllegalStateException("Kiln fire is not full"))
        }
        return Result.success(Unit)
    }

    private fun validateKilnPlace(state: GameState, move: Move.KilnPlace, player: Player): Result<Unit> {
        validateKilnReady(state, player).onFailure { return Result.failure(it) }
        if (state.board.isCorner(move.position)) {
            return Result.failure(IllegalStateException("Cannot place on a corner"))
        }
        if (state.chips.at(move.position) != null) {
            return Result.failure(IllegalStateException("Position is already occupied!"))
        }
        return Result.success(Unit)
    }

    private fun validateKilnRemove(state: GameState, move: Move.KilnRemove, player: Player): Result<Unit> {
        validateKilnReady(state, player).onFailure { return Result.failure(it) }
        return validateRemovableOpponentChip(state, move.position, player)
    }

    private fun validateKilnGlaze(state: GameState, move: Move.KilnGlaze, player: Player): Result<Unit> {
        validateKilnReady(state, player).onFailure { return Result.failure(it) }
        val chipTeam = state.chips.at(move.position)
            ?: return Result.failure(IllegalStateException("no chip at ${move.position}"))
        if (chipTeam != player.team) {
            return Result.failure(IllegalStateException("can only glaze own team's chip"))
        }
        if (move.position in state.glazedPositions) {
            return Result.failure(IllegalStateException("chip is already glaze-protected"))
        }
        if (state.completedSequence.any { move.position in it.positions }) {
            return Result.failure(IllegalStateException("chip is already locked in a sequence"))
        }
        return Result.success(Unit)
    }
}
