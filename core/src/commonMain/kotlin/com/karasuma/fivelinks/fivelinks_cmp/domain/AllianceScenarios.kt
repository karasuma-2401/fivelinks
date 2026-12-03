package com.karasuma.fivelinks.fivelinks_cmp.domain

object AllianceScenarios {
    /** Authored one-card placement. The optional locked line makes this a winning move. */
    fun personalSequence(players: List<Player>, winning: Boolean): AllianceMatch {
        val game = AllianceEngine.start(players, seed = 0).match.game
        val actor = game.currentPlayer
        val needed = checkNotNull(game.board.cardAt(BoardPosition(4, 4)))
        val withoutNeeded = (game.deck.cards + game.hands.values.flatMap { it.cards }).toMutableList()
        check(withoutNeeded.remove(needed))
        val hands = players.associate { player ->
            val size = game.config.handSize
            player.id to Hand(
                if (player == actor) listOf(needed) + List(size - 1) { withoutNeeded.removeAt(0) }
                else List(size) { withoutNeeded.removeAt(0) },
            )
        }
        val existing = if (winning) {
            listOf(ChipSequence(actor.team, (1..5).map { BoardPosition(7, it) }))
        } else emptyList()
        val chips = listOf(2, 3, 5, 6).map { BoardPosition(4, it) } + existing.flatMap { it.positions }
        return AllianceEngine.startAt(game.copy(
            chips = ChipMap(chips.associate { it.flatIndex to actor.team }),
            hands = hands,
            deck = Deck(withoutNeeded),
            completedSequence = existing,
        )).match
    }

    /** Authored position: A2 can use A1's reserve to close two lines at their intersection. */
    fun doubleSequence(players: List<Player>): AllianceMatch {
        val game = AllianceEngine.start(players, seed = 0).match.game
        val contributor = players[0]
        val actor = players[2]
        val reserveCard = Card(Suit.CLUBS, Rank.NINE)
        val ownCard = Card(Suit.HEARTS, Rank.NINE)
        val remaining = game.deck.cards.plus(game.hands.values.flatMap { it.cards }).toMutableList()
        check(remaining.remove(reserveCard) && remaining.remove(ownCard))
        val hands = players.associate { player ->
            val reservedOrPrefilled = if (player == contributor || player == actor) 1 else 0
            val drawn = List(game.config.handSize - reservedOrPrefilled) { remaining.removeAt(0) }
            player.id to Hand(if (player == actor) listOf(ownCard) + drawn else drawn)
        }
        val positions = listOf(2, 3, 5, 6).flatMap { index ->
            listOf(BoardPosition(4, index), BoardPosition(index, 4))
        }
        val scenario = game.copy(
            chips = ChipMap(positions.associate { it.flatIndex to actor.team }),
            hands = hands,
            deck = Deck(remaining.toList()),
            turnNumber = 2,
            currentPlayerIndex = 2,
        )
        return AllianceEngine.startAt(
            scenario, mapOf(actor.team to TeamReserve(reserveCard, contributor.id, contributedOnTurn = 0)),
        ).match
    }
}
