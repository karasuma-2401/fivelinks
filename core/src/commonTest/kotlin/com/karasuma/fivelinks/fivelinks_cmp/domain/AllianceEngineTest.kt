package com.karasuma.fivelinks.fivelinks_cmp.domain

import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProtocolJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AllianceEngineTest {
    private val seats = listOf(
        Player("a1", "A1", Team.RED), Player("b1", "B1", Team.BLUE),
        Player("a2", "A2", Team.RED), Player("b2", "B2", Team.BLUE),
    )
    private val nine = Card(Suit.HEARTS, Rank.NINE)
    private val diamondJack = Card(Suit.DIAMONDS, Rank.JACK)
    private val intersection = BoardPosition(4, 4)

    @Test
    fun startDealsFourHandsAndAlternatesTeamsFromAnyFirstSeat() {
        for (first in seats.indices) {
            val initial = AllianceEngine.start(seats, seed = 21, firstSeat = first).match
            assertEquals(80, initial.game.deck.size)
            assertEquals(2, initial.game.config.sequenceToWin)
            var match = initial
            repeat(4) { turn ->
                assertEquals(seats[(first + turn) % 4], match.game.currentPlayer)
                assertEquals(List(4) { 6 }, match.game.players.map { match.game.handOf(it).size })
                match = play(match).match
                assertCardsConserved(match)
            }
        }
        assertFailsWith<IllegalArgumentException> {
            AllianceEngine.start(listOf(seats[0], seats[2], seats[1], seats[3]), 21)
        }
    }

    @Test
    fun contributionAndPrimaryConsumePhysicalCopiesAtomically() {
        val initial = fixture(listOf(nine, diamondJack))
        val target = initial.game.board.positionsOf(nine).first()
        val move = AlliancePrimary.Personal(Move.Place("a1", nine, target))
        val illegal = command(initial, move, nine)
        assertRejected(AllianceTurnError.INVALID_PRIMARY, AllianceEngine.submit(initial, "a1", illegal))
        assertTrue(initial.reserves.isEmpty())
        assertCardsConserved(initial)
        assertRejected(
            AllianceTurnError.PRIMARY_REQUIRED,
            AllianceEngine.submit(initial, "a1", command(initial, contribution = nine)),
        )
        assertRejected(
            AllianceTurnError.NOT_YOUR_TURN,
            AllianceEngine.submit(initial, "b1", command(initial, move)),
        )

        val duplicate = fixture(listOf(nine, nine), seatOne = listOf(Card(Suit.SPADES, Rank.THREE)))
        val cmd = command(duplicate, move, nine)
        val accepted = assertIs<AllianceTransition>(AllianceEngine.submit(duplicate, "a1", cmd))
        assertEquals(1L, accepted.match.stateVersion)
        assertEquals(1, accepted.match.game.turnNumber)
        assertEquals(nine, accepted.match.reserves.getValue(Team.RED).card)
        assertEquals(listOf(nine), accepted.match.game.discard)
        assertEquals(Team.RED, accepted.match.game.chips.at(target))
        assertIs<AllianceEvent.ContributionPlaced>(accepted.events.first())
        assertRejected(AllianceTurnError.STALE_TURN, AllianceEngine.submit(accepted.match, "a1", cmd))
        assertCardsConserved(accepted.match)
    }

    @Test
    fun doubleSequenceDrawsForActorFirstAndFreezesMatch() {
        val scenario = AllianceScenarios.doubleSequence(seats)
        val primary = AlliancePrimary.TeamCraftPlace(nine, intersection)
        assertTrue(primary in AllianceEngine.legalPrimaries(scenario, "a2"))
        for (deckSize in 0..2) {
            val deck = scenario.game.deck.cards
            val game = scenario.game.copy(deck = Deck(deck.take(deckSize)), discard = deck.drop(deckSize))
            val match = scenario.copy(game = game)
            val accepted = play(match, primary)
            val next = accepted.match
            assertEquals(Team.RED, next.game.winner)
            assertEquals(AllianceEndReason.SEQUENCES, next.endReason)
            assertEquals(2, next.game.sequencesOf(Team.RED))
            assertEquals(2, accepted.events.filterIsInstance<AllianceEvent.SequenceCompleted>().size)
            val actorHand = game.handOf(seats[2]).without(nine)
            val contributorHand = game.handOf(seats[0])
            assertEquals(actorHand.withAll(deck.take(minOf(deckSize, 1))), next.game.handOf(seats[2]))
            assertEquals(contributorHand.withAll(deck.take(deckSize).drop(1)), next.game.handOf(seats[0]))
            assertEquals(listOf("a2", "a1").take(deckSize),
                accepted.events.filterIsInstance<AllianceEvent.CardsDrawn>().map { it.playerId })
            assertTrue(next.reserves.isEmpty())
            assertNull(accepted.events.filterIsInstance<AllianceEvent.TurnAdvanced>().firstOrNull())
            assertRejected(AllianceTurnError.MATCH_FINISHED, AllianceEngine.timeout(next, next.stateVersion))
            assertCardsConserved(next)
            val snapshot = ProtocolJson.encodeToString(AllianceMatch.serializer(), next)
            assertEquals(next, ProtocolJson.decodeFromString(AllianceMatch.serializer(), snapshot))
        }
    }

    @Test
    fun fullSlotRejectsNewContributionAndReturnsAfterTeammateTimeout() {
        val initial = fixture(
            listOf(nine, diamondJack),
            seatOne = listOf(Card(Suit.SPADES, Rank.THREE)),
            seatTwo = listOf(Card(Suit.CLUBS, Rank.NINE)),
            seatThree = listOf(Card(Suit.DIAMONDS, Rank.ACE)),
        )
        val first = AlliancePrimary.Personal(Move.Place("a1", diamondJack, intersection))
        val contributed = play(initial, first, nine).match
        val offTeam = AlliancePrimary.TeamCraftPlace(contributed.game.handOf(seats[1]).cards.first(), BoardPosition(4, 5))
        assertRejected(AllianceTurnError.INVALID_PRIMARY, AllianceEngine.submit(contributed, "b1", command(contributed, offTeam)))
        val beforeTeammate = play(contributed).match
        val theirCard = beforeTeammate.game.handOf(seats[2]).cards.first()
        assertRejected(
            AllianceTurnError.RESERVE_OCCUPIED,
            AllianceEngine.submit(beforeTeammate, "a2", command(beforeTeammate, contribution = theirCard)),
        )
        val afterTimeout = assertIs<AllianceTransition>(AllianceEngine.timeout(beforeTeammate, beforeTeammate.stateVersion)).match
        assertEquals(nine, afterTimeout.reserves.getValue(Team.RED).card)
        val returned = play(afterTimeout)
        assertEquals("a1", returned.match.game.currentPlayer.id)
        assertEquals(afterTimeout.game.handOf(seats[0]).with(nine), returned.match.game.handOf(seats[0]))
        assertFalse(Team.RED in returned.match.reserves)
        assertEquals(1, returned.events.filterIsInstance<AllianceEvent.SupportReturned>().size)
        assertCardsConserved(returned.match)
    }

    @Test
    fun teamRemovalRespectsOwnersPatternsAndLocks() {
        val reserve = Card(Suit.HEARTS, Rank.EIGHT)
        val base = fixture(listOf(diamondJack), seatTwo = listOf(nine))
        val dealt = base.game.deck.cards.toMutableList().also { check(it.remove(reserve)) }
        val open = BoardPosition(4, 5)
        val chips = ChipMap(mapOf(intersection.flatIndex to Team.BLUE, open.flatIndex to Team.BLUE))
        val game = base.game.copy(
            currentPlayerIndex = 2, turnNumber = 2, chips = chips, deck = Deck(dealt),
            completedSequence = listOf(ChipSequence(Team.BLUE, List(5) { BoardPosition(4, it) })),
        )
        val match = AllianceEngine.startAt(game, mapOf(Team.RED to TeamReserve(reserve, "a1", 0))).match
        val locked = AlliancePrimary.TeamCraftRemove(nine, intersection)
        assertRejected(AllianceTurnError.INVALID_PRIMARY, AllianceEngine.submit(match, "a2", command(match, locked)))
        val valid = AlliancePrimary.TeamCraftRemove(nine, open)
        assertTrue(valid in AllianceEngine.legalPrimaries(match, "a2"))
        val removed = play(match, valid)
        assertNull(removed.match.game.chips.at(open))
        assertEquals(Team.BLUE, removed.match.game.chips.at(intersection))
        assertIs<AllianceEvent.SupportConsumed>(removed.events.first())
        assertCardsConserved(removed.match)
    }

    @Test
    fun supportPassLoopReturnsReservesThenDrawsOnThirdOccurrence() {
        val blueCard = Card(Suit.DIAMONDS, Rank.FOUR)
        val initial = fixture(listOf(nine), seatOne = listOf(blueCard), deckEmpty = true, boardFull = true)
        var match = initial
        var turnsCommitted = 0
        while (!match.game.isGameOver && turnsCommitted < 8) {
            val actor = match.game.currentPlayer
            assertTrue(AllianceEngine.canSupportPass(match, actor.id))
            val result = AllianceEngine.submit(match, actor.id, command(match, contribution = match.game.handOf(actor).cards.single()))
            match = assertIs<AllianceTransition>(result).match
            turnsCommitted++
            assertCardsConserved(match)
        }
        assertEquals(5, turnsCommitted)
        assertEquals(AllianceEndReason.DRAW_REPETITION, match.endReason)
    }

    @Test
    fun staleTimeoutCannotChangeTurnAndThirdTimeoutForfeitsEvenWithMovesBetween() {
        var match = AllianceEngine.start(seats, seed = 19).match
        repeat(3) { cycle ->
            assertEquals("a1", match.game.currentPlayer.id)
            val oldVersion = match.stateVersion
            match = assertIs<AllianceTransition>(AllianceEngine.timeout(match, oldVersion)).match
            assertEquals(cycle + 1, match.timeouts["a1"])
            if (!match.game.isGameOver) {
                assertRejected(AllianceTurnError.STALE_TURN, AllianceEngine.timeout(match, oldVersion))
                // Reach A1 again. Before the second timeout, let A1 also play a legal turn.
                repeat(if (cycle == 0) 7 else 3) { match = play(match).match }
            }
        }
        assertEquals(AllianceEndReason.FORFEIT_AFK, match.endReason)
        assertEquals(Team.BLUE, match.game.winner)
        assertCardsConserved(match)
        for (seat in seats) {
            val matchToForfeit = AllianceEngine.start(seats, seed = 19).match
            val ended = assertIs<AllianceTransition>(AllianceEngine.forfeit(matchToForfeit, seat.id)).match
            assertEquals(seats.first { it.team != seat.team }.team, ended.game.winner)
        }
    }

    @Test
    fun noHandsSkipsAllFourSeatsAndDraws() {
        val ended = fixture(emptyList(), deckEmpty = true)
        assertEquals(AllianceEndReason.DRAW_NO_LEGAL_TURNS, ended.endReason)
        assertEquals(4, ended.game.turnNumber)
        assertCardsConserved(ended)
    }

    @Test
    fun fourSeatsCanFinishFromARealDealAndRestartWithFreshState() {
        var match = AllianceEngine.start(seats, seed = 61).match
        val playedBy = mutableSetOf<PlayerId>()
        var transitions = 0
        while (!match.game.isGameOver && transitions < 512) {
            val actor = match.game.currentPlayer
            playedBy += actor.id
            val primary = AllianceEngine.legalPrimaries(match, actor.id).firstOrNull()
            val contribution = if (primary == null) match.game.handOf(actor).cards.first() else null
            match = play(match, primary, contribution).match
            assertCardsConserved(match)
            transitions++
        }
        assertEquals(seats.map { it.id }.toSet(), playedBy)
        assertTrue(match.game.isGameOver)
        assertNotNull(match.endReason)
        val replay = AllianceEngine.start(seats, seed = 62, firstSeat = 1).match
        assertEquals("b1", replay.game.currentPlayer.id)
        assertEquals(0L, replay.stateVersion)
        assertTrue(replay.reserves.isEmpty())
        assertCardsConserved(replay)
    }

    private fun fixture(
        seatZero: List<Card>,
        seatOne: List<Card> = emptyList(),
        seatTwo: List<Card> = emptyList(),
        seatThree: List<Card> = emptyList(),
        deckEmpty: Boolean = false,
        boardFull: Boolean = false,
    ): AllianceMatch {
        val start = AllianceEngine.start(seats, seed = 7).match.game
        val hands = seats.zip(listOf(seatZero, seatOne, seatTwo, seatThree)).associate { (player, cards) ->
            player.id to Hand(cards)
        }
        val unallocated = (Cards.fullDeck + Cards.fullDeck).toMutableList()
        hands.values.flatMap { it.cards }.forEach { assertTrue(unallocated.remove(it)) }
        val chips = if (boardFull) {
            ChipMap(BoardPosition.all.filterNot(start.board::isCorner).associate { it.flatIndex to Team.RED })
        } else ChipMap()
        val game = start.copy(
            hands = hands, chips = chips,
            deck = Deck(if (deckEmpty) emptyList() else unallocated.toList()),
            discard = if (deckEmpty) unallocated.toList() else emptyList(),
        )
        return AllianceEngine.startAt(game).match
    }

    private fun play(
        match: AllianceMatch,
        primary: AlliancePrimary? = assertNotNull(AllianceEngine.legalPrimaries(match, match.game.currentPlayer.id)
            .firstOrNull()),
        contribution: Card? = null,
    ): AllianceTransition = assertIs<AllianceTransition>(
        AllianceEngine.submit(match, match.game.currentPlayer.id, command(match, primary, contribution)),
    )

    private fun command(match: AllianceMatch, primary: AlliancePrimary? = null, contribution: Card? = null) =
        AllianceTurn(match.stateVersion, match.game.turnNumber, contribution, primary)

    private fun assertRejected(expected: AllianceTurnError, result: AllianceTurnResult) {
        assertEquals(expected, assertIs<AllianceTurnResult.Rejected>(result).reason)
    }

    private fun assertCardsConserved(match: AllianceMatch) {
        val game = match.game
        val allCards = game.hands.values.flatMap { it.cards } + game.deck.cards + game.discard +
            match.reserves.values.map { it.card }
        assertEquals(Cards.fullDeck.associateWith { 2 }, allCards.groupingBy { it }.eachCount())
        for (player in game.players) {
            assertTrue(game.handOf(player).size + match.reserves.values.count { it.contributorId == player.id } <= 6)
        }
    }
}
