package com.karasuma.fivelinks.fivelinks_cmp.domain

object AllianceEngine {
    const val TURN_SECONDS = 60
    const val TIMEOUT_LIMIT = 3
    private const val REPETITION_LIMIT = 3

    fun start(players: List<Player>, seed: Long, firstSeat: Int = 0): AllianceTransition {
        require(players.size == 4 && firstSeat in players.indices)
        val teams = players.map { it.team }
        require(teams[0] == teams[2] && teams[1] == teams[3] && teams[0] != teams[1])
        val config = GameConfig(4, teams, handSize = 6, sequenceToWin = 2, seed = seed, enableTacticalCrafting = true)
        val game = GameEngine.initialize(config, players).copy(currentPlayerIndex = firstSeat)
        return startAt(game)
    }

    internal fun startAt(game: GameState, reserves: Map<Team, TeamReserve> = emptyMap()): AllianceTransition {
        val events = mutableListOf<AllianceEvent>()
        return AllianceTransition(openTurn(AllianceMatch(game, reserves = reserves), events), events.toList())
    }

    fun canContribute(match: AllianceMatch, actorId: PlayerId): Boolean {
        val game = match.game
        return !game.isGameOver && game.currentPlayer.id == actorId &&
            game.currentPlayer.team !in match.reserves && game.handOf(game.currentPlayer).cards.isNotEmpty()
    }

    fun legalPrimaries(match: AllianceMatch, actorId: PlayerId, contribution: Card? = null): List<AlliancePrimary> {
        if (match.game.isGameOver || match.game.currentPlayer.id != actorId) return emptyList()
        val prepared = if (contribution == null) match else prepareContribution(match, contribution) ?: return emptyList()
        val game = prepared.game
        val actor = game.currentPlayer
        val reserve = teammateReserve(prepared)
        return buildList {
            GameEngine.legalMoves(game, actor.id, allTacticalCombinations = true).forEach {
                add(AlliancePrimary.Personal(it))
            }
            if (reserve != null) {
                for (ownCard in game.handOf(actor).cards.distinct()) {
                    val pair = TacticalPatterns.isPair(ownCard, reserve.card)
                    val connector = TacticalPatterns.isSuitedConnector(ownCard, reserve.card)
                    if (!pair && !connector) continue
                    for (position in BoardPosition.all) {
                        if (pair && canPlace(game, position)) add(AlliancePrimary.TeamCraftPlace(ownCard, position))
                        if (connector && canRemove(game, position)) add(AlliancePrimary.TeamCraftRemove(ownCard, position))
                    }
                }
            }
        }.distinct()
    }

    fun canSupportPass(match: AllianceMatch, actorId: PlayerId): Boolean =
        canContribute(match, actorId) && legalPrimaries(match, actorId).isEmpty()

    /** A rejected submission returns neither a state nor any events. */
    fun submit(match: AllianceMatch, actorId: PlayerId, turn: AllianceTurn): AllianceTurnResult {
        val game = match.game
        if (game.isGameOver) return reject(AllianceTurnError.MATCH_FINISHED)
        if (turn.expectedStateVersion != match.stateVersion || turn.expectedTurnNumber != game.turnNumber) {
            return reject(AllianceTurnError.STALE_TURN)
        }
        val actor = game.currentPlayer
        if (actor.id != actorId) return reject(AllianceTurnError.NOT_YOUR_TURN)
        val events = mutableListOf<AllianceEvent>()
        val prepared = if (turn.contribution != null) {
            if (actor.team in match.reserves) return reject(AllianceTurnError.RESERVE_OCCUPIED)
            val contributed = prepareContribution(match, turn.contribution)
                ?: return reject(AllianceTurnError.CONTRIBUTION_NOT_IN_HAND)
            events += AllianceEvent.ContributionPlaced(actor.team, contributed.reserves.getValue(actor.team))
            contributed
        } else match

        val next = when (val primary = turn.primary) {
            null -> {
                if (turn.contribution == null || !canSupportPass(match, actorId)) {
                    return reject(AllianceTurnError.PRIMARY_REQUIRED)
                }
                events += AllianceEvent.TurnPassed(actor.id, AllianceEvent.PassReason.SUPPORT)
                prepared.copy(game = GameEngine.advanceTurn(prepared.game))
            }
            is AlliancePrimary.Personal -> applyPersonal(prepared, primary, events)
            is AlliancePrimary.TeamCraftPlace -> applyTeamCraft(prepared, primary, primary.ownCard, primary.position, true, events)
            is AlliancePrimary.TeamCraftRemove -> applyTeamCraft(prepared, primary, primary.ownCard, primary.position, false, events)
        } ?: return reject(AllianceTurnError.INVALID_PRIMARY)

        // A primary permanently adds to the discard pile; earlier positions cannot recur.
        val afterTurn = if (next.game.winner != null) {
            val finished = next.copy(game = next.game.copy(turnNumber = game.turnNumber + 1))
            finish(finished, next.game.winner, AllianceEndReason.SEQUENCES, events)
        } else openTurn(if (turn.primary == null) next else next.copy(repetitions = emptyMap()), events)
        return commit(afterTurn, events)
    }

    /** The clock owner supplies the version for which its deadline was scheduled. */
    fun timeout(match: AllianceMatch, expectedStateVersion: Long): AllianceTurnResult {
        if (match.game.isGameOver) return reject(AllianceTurnError.MATCH_FINISHED)
        if (expectedStateVersion != match.stateVersion) return reject(AllianceTurnError.STALE_TURN)
        val actor = match.game.currentPlayer
        val count = (match.timeouts[actor.id] ?: 0) + 1
        val events = mutableListOf<AllianceEvent>(AllianceEvent.PlayerTimedOut(actor.id, count))
        val next = match.copy(timeouts = match.timeouts + (actor.id to count), repetitions = emptyMap())
        val afterTurn = if (count >= TIMEOUT_LIMIT) {
            val finished = next.copy(game = next.game.copy(turnNumber = next.game.turnNumber + 1))
            finish(finished, opposingTeam(next, actor), AllianceEndReason.FORFEIT_AFK, events)
        } else {
            events += AllianceEvent.TurnPassed(actor.id, AllianceEvent.PassReason.TIMEOUT)
            openTurn(next.copy(game = GameEngine.advanceTurn(next.game)), events)
        }
        return commit(afterTurn, events)
    }

    fun forfeit(match: AllianceMatch, playerId: PlayerId, disconnected: Boolean = false): AllianceTurnResult {
        if (match.game.isGameOver) return reject(AllianceTurnError.MATCH_FINISHED)
        val player = match.game.players.firstOrNull { it.id == playerId }
            ?: return reject(AllianceTurnError.NOT_A_PARTICIPANT)
        val reason = if (disconnected) AllianceEndReason.FORFEIT_DISCONNECTED else AllianceEndReason.FORFEIT_LEFT
        val events = mutableListOf<AllianceEvent>()
        return commit(finish(match, opposingTeam(match, player), reason, events), events)
    }

    fun abandon(match: AllianceMatch): AllianceTurnResult {
        if (match.game.isGameOver) return reject(AllianceTurnError.MATCH_FINISHED)
        val events = mutableListOf<AllianceEvent>()
        return commit(finish(match, null, AllianceEndReason.ABANDONED, events), events)
    }

    private fun applyPersonal(
        match: AllianceMatch,
        primary: AlliancePrimary.Personal,
        events: MutableList<AllianceEvent>,
    ): AllianceMatch? {
        val before = match.game
        val next = GameEngine.applyMove(before, primary.move).getOrNull() ?: return null
        val cardsPlayed = next.discard.drop(before.discard.size)
        val actor = before.currentPlayer
        events += AllianceEvent.CardsPlayed(actor.id, primary, cardsPlayed)
        recordBoardChanges(before, next, events)
        val draws = before.deck.size - next.deck.size
        if (draws > 0) events += AllianceEvent.CardsDrawn(actor.id, draws)
        return match.copy(game = next)
    }

    private fun applyTeamCraft(
        match: AllianceMatch,
        primary: AlliancePrimary,
        ownCard: Card,
        position: BoardPosition,
        placing: Boolean,
        events: MutableList<AllianceEvent>,
    ): AllianceMatch? {
        val game = match.game
        val actor = game.currentPlayer
        val reserve = teammateReserve(match) ?: return null
        if (ownCard !in game.handOf(actor)) return null
        val chips = teamCraftChips(game, reserve, ownCard, position, placing) ?: return null
        val played = listOf(ownCard, reserve.card)
        val (actorDraw, afterActor) = game.deck.draw()
        val (contributorDraw, remainingDeck) = afterActor.draw()
        val actorHand = game.handOf(actor).without(ownCard)
        val hands = game.hands.toMutableMap()
        hands[actor.id] = if (actorDraw == null) actorHand else actorHand.with(actorDraw)
        if (contributorDraw != null) {
            hands[reserve.contributorId] = hands.getValue(reserve.contributorId).with(contributorDraw)
        }
        val craftMove = if (placing) Move.CraftPlace(actor.id, ownCard, reserve.card, position)
        else Move.CraftRemove(actor.id, ownCard, reserve.card, position)
        val crafted = game.copy(
            hands = hands.toMap(), deck = remainingDeck, chips = chips,
            discard = game.discard + played, lastMove = craftMove,
        )
        val next = if (placing) GameEngine.finishPlacement(crafted, actor.team) else GameEngine.advanceTurn(crafted)
        events += AllianceEvent.SupportConsumed(actor.team, reserve)
        events += AllianceEvent.CardsPlayed(actor.id, primary, played)
        recordBoardChanges(game, next, events)
        if (actorDraw != null) events += AllianceEvent.CardsDrawn(actor.id, 1)
        if (contributorDraw != null) events += AllianceEvent.CardsDrawn(reserve.contributorId, 1)
        return match.copy(game = next, reserves = match.reserves - actor.team)
    }

    private fun recordBoardChanges(before: GameState, after: GameState, events: MutableList<AllianceEvent>) {
        after.chips.chips.keys.minus(before.chips.chips.keys).sorted().forEach { index ->
            events += AllianceEvent.ChipPlaced(BoardPosition.fromFlatIndex(index), after.chips.chips.getValue(index))
        }
        val removed = before.chips.chips.keys.minus(after.chips.chips.keys).sorted()
        if (removed.isNotEmpty()) {
            events += AllianceEvent.ChipsRemoved(removed.map { BoardPosition.fromFlatIndex(it) })
        }
        (after.completedSequence - before.completedSequence.toSet()).forEach {
            events += AllianceEvent.SequenceCompleted(it)
        }
    }

    internal fun prepareContribution(match: AllianceMatch, card: Card): AllianceMatch? {
        val game = match.game
        val actor = game.currentPlayer
        val hand = game.handOf(actor)
        if (actor.team in match.reserves || card !in hand) return null
        return match.copy(
            game = game.copy(hands = game.hands + (actor.id to hand.without(card))),
            reserves = match.reserves + (actor.team to TeamReserve(card, actor.id, game.turnNumber)),
        )
    }

    internal fun primaryBoardEffect(match: AllianceMatch, primary: AlliancePrimary): GameState? {
        val game = match.game
        val team = game.currentPlayer.team
        return when (primary) {
            is AlliancePrimary.Personal -> {
                val move = primary.move
                if (MoveValidator.validate(move, game).isFailure) return null
                when (move) {
                    is Move.Place -> GameEngine.scorePlacement(game.copy(chips = game.chips.place(move.position, team)), team)
                    is Move.CraftPlace -> GameEngine.scorePlacement(game.copy(chips = game.chips.place(move.position, team)), team)
                    is Move.Remove -> game.copy(chips = game.chips.remove(move.position))
                    is Move.CraftRemove -> game.copy(chips = game.chips.remove(move.position))
                    is Move.DivineWipe -> game.copy(
                        chips = game.chips.keepOnlyTeam(team), completedSequence = game.completedSequence.filter { it.team == team },
                    )
                    is Move.SwapDeadCard -> null
                }
            }
            is AlliancePrimary.TeamCraftPlace -> {
                val reserve = teammateReserve(match) ?: return null
                val chips = teamCraftChips(game, reserve, primary.ownCard, primary.position, true) ?: return null
                GameEngine.scorePlacement(game.copy(chips = chips), team)
            }
            is AlliancePrimary.TeamCraftRemove -> {
                val reserve = teammateReserve(match) ?: return null
                val chips = teamCraftChips(game, reserve, primary.ownCard, primary.position, false) ?: return null
                game.copy(chips = chips)
            }
        }
    }

    private fun teamCraftChips(
        game: GameState, reserve: TeamReserve, ownCard: Card, position: BoardPosition, placing: Boolean,
    ): ChipMap? {
        val actor = game.currentPlayer
        if (ownCard !in game.handOf(actor)) return null
        return if (placing) {
            if (!TacticalPatterns.isPair(ownCard, reserve.card) || !canPlace(game, position)) return null
            game.chips.place(position, actor.team)
        } else {
            if (!TacticalPatterns.isSuitedConnector(ownCard, reserve.card) || !canRemove(game, position)) return null
            game.chips.remove(position)
        }
    }

    private fun teammateReserve(match: AllianceMatch): TeamReserve? {
        val actor = match.game.currentPlayer
        val reserve = match.reserves[actor.team] ?: return null
        return reserve.takeIf {
            it.contributorId != actor.id && match.game.players.any { player ->
                player.id == it.contributorId && player.team == actor.team
            }
        }
    }

    private fun canPlace(game: GameState, position: BoardPosition): Boolean =
        !game.board.isCorner(position) && position !in game.chips

    private fun canRemove(game: GameState, position: BoardPosition): Boolean {
        val chipTeam = game.chips.at(position) ?: return false
        return chipTeam != game.currentPlayer.team && game.completedSequence.none { position in it.positions }
    }

    private fun openTurn(match: AllianceMatch, events: MutableList<AllianceEvent>): AllianceMatch {
        var next = match
        repeat(match.game.players.size) {
            val actor = next.game.currentPlayer
            val reserve = next.reserves[actor.team]
            if (reserve != null && reserve.contributorId == actor.id && reserve.contributedOnTurn < next.game.turnNumber) {
                val game = next.game
                next = next.copy(
                    game = game.copy(hands = game.hands + (actor.id to game.handOf(actor).with(reserve.card))),
                    reserves = next.reserves - actor.team,
                )
                events += AllianceEvent.SupportReturned(actor.team, reserve)
            }
            if (canContribute(next, actor.id) || legalPrimaries(next, actor.id).isNotEmpty()) {
                val key = next.positionKey()
                val seen = (next.repetitions[key] ?: 0) + 1
                next = next.copy(repetitions = next.repetitions + (key to seen))
                if (seen >= REPETITION_LIMIT) return finish(next, null, AllianceEndReason.DRAW_REPETITION, events)
                events += AllianceEvent.TurnAdvanced(actor.id, next.game.turnNumber)
                return next
            }
            events += AllianceEvent.TurnPassed(actor.id, AllianceEvent.PassReason.NO_LEGAL_TURN)
            next = next.copy(game = GameEngine.advanceTurn(next.game))
        }
        return finish(next, null, AllianceEndReason.DRAW_NO_LEGAL_TURNS, events)
    }

    private fun finish(
        match: AllianceMatch, winner: Team?, reason: AllianceEndReason, events: MutableList<AllianceEvent>,
    ): AllianceMatch {
        events += AllianceEvent.MatchFinished(winner, reason)
        return match.copy(game = match.game.copy(winner = winner, isDraw = winner == null), endReason = reason)
    }

    private fun opposingTeam(match: AllianceMatch, loser: Player): Team =
        match.game.config.teams.single { it != loser.team }

    private fun reject(reason: AllianceTurnError) = AllianceTurnResult.Rejected(reason)

    private fun commit(match: AllianceMatch, events: List<AllianceEvent>) =
        AllianceTransition(match.copy(stateVersion = match.stateVersion + 1), events.toList())
}

/** Stable across platforms and hand ordering. Turn and contribution numbers are absolute timestamps. */
private fun AllianceMatch.positionKey(): String = buildString {
    append("$rulesetId/$rulesetVersion|")
    append("${game.config.handSize}/${game.config.sequenceToWin}/${game.config.enableTacticalCrafting}|")
    append(game.board.cells.joinToString(",") { if (it is Cell.Slot) it.card.code else "-" })
    append('|')
    append(game.chips.chips.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value.name}" })
    append('|')
    append(game.completedSequence.map { sequence ->
        "${sequence.team.name}:${sequence.positions.map { it.flatIndex }.sorted().joinToString(",")}"
    }.sorted().joinToString("/"))
    append("|${game.currentPlayerIndex}|")
    for (player in game.players) {
        append(player.team.name).append(':')
        append(game.handOf(player).cards.map { it.code }.sorted().joinToString(",")).append('|')
    }
    append(game.deck.cards.joinToString(",") { it.code }).append('|')
    append(game.discard.map { it.code }.sorted().joinToString(",")).append('|')
    for ((team, reserve) in reserves.entries.sortedBy { it.key.name }) {
        val contributorSeat = game.players.indexOfFirst { it.id == reserve.contributorId }
        append("${team.name}:$contributorSeat:${reserve.card.code}|")
    }
}
