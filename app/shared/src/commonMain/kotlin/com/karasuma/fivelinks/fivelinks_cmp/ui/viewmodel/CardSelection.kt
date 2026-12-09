package com.karasuma.fivelinks.fivelinks_cmp.ui.viewmodel

import com.karasuma.fivelinks.fivelinks_cmp.domain.BoardPosition
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.Move
import com.karasuma.fivelinks.fivelinks_cmp.domain.Player
import com.karasuma.fivelinks.fivelinks_cmp.domain.TacticalPatterns
import com.karasuma.fivelinks.fivelinks_cmp.domain.isOneEyedJack
import com.karasuma.fivelinks.fivelinks_cmp.domain.isTwoEyedJack

/** The cards or kiln technique a player has picked, and what targets they allow on the board. */
data class CardSelection(
    val indices: Set<Int> = emptySet(),
    val tacticalAction: TacticalAction? = null,
    val placements: Set<BoardPosition> = emptySet(),
    val snipes: Set<BoardPosition> = emptySet(),
    val glazes: Set<BoardPosition> = emptySet(),
    val kilnPower: KilnPower? = null,
)

/** Works out what [player] can do with the cards at [indices] (or an active [kilnPower]). */
fun cardSelection(
    state: GameState,
    player: Player,
    indices: Set<Int>,
    kilnPower: KilnPower? = null,
): CardSelection {
    val validPlacements = mutableSetOf<BoardPosition>()
    val validSnipes = mutableSetOf<BoardPosition>()
    val validGlazes = mutableSetOf<BoardPosition>()

    // Hỏa Lực Lò Nung (3/3): overrides card selection while picking a target on the board.
    if (kilnPower != null &&
        state.config.enableTacticalCrafting &&
        state.kilnFireOf(player.team) >= GameState.MAX_KILN_FIRE
    ) {
        when (kilnPower) {
            KilnPower.PLACE -> {
                for (pos in BoardPosition.all) {
                    if (!state.board.isCorner(pos) && !state.chips.contains(pos)) {
                        validPlacements.add(pos)
                    }
                }
            }
            KilnPower.REMOVE -> {
                for (pos in BoardPosition.all) {
                    val chip = state.chips.at(pos)
                    if (chip != null && chip != player.team && !state.isProtected(pos)) {
                        validSnipes.add(pos)
                    }
                }
            }
            KilnPower.GLAZE -> {
                for (pos in BoardPosition.all) {
                    if (state.chips.at(pos) == player.team && !state.isProtected(pos)) {
                        validGlazes.add(pos)
                    }
                }
            }
        }
        return CardSelection(
            indices = emptySet(),
            tacticalAction = TacticalAction.KilnAction(kilnPower),
            placements = validPlacements,
            snipes = validSnipes,
            glazes = validGlazes,
            kilnPower = kilnPower,
        )
    }

    val hand = state.handOf(player)
    val selectedCards = indices.map { hand[it] }
    var activeTactical: TacticalAction? = null

    if (state.config.enableTacticalCrafting) {
        when {
            // 5 same-suit cards: Hỏa Biến Nhất Sắc
            selectedCards.size == 5 && TacticalPatterns.isHoaBien(selectedCards) -> {
                activeTactical = TacticalAction.DivineWipe(selectedCards)
                for (pos in BoardPosition.all) {
                    val chip = state.chips.at(pos)
                    if (chip != null && chip != player.team && !state.isProtected(pos)) {
                        validSnipes.add(pos)
                    }
                }
            }
            // 4 suits (Mai + Cúc + Trúc + Tùng): Tứ Quý Khai Lò
            selectedCards.size == 4 && TacticalPatterns.isTuQuy(selectedCards) -> {
                activeTactical = TacticalAction.TuQuyCraft(selectedCards)
                for (pos in BoardPosition.all) {
                    if (!state.board.isCorner(pos) && !state.chips.contains(pos)) {
                        validPlacements.add(pos)
                    }
                }
            }
            // 2 cards: Hợp Đôi or Liền Mạch
            selectedCards.size == 2 -> {
                val c1 = selectedCards[0]
                val c2 = selectedCards[1]
                if (TacticalPatterns.isPair(c1, c2)) {
                    activeTactical = TacticalAction.PairWild(c1, c2)
                    for (pos in BoardPosition.all) {
                        if (!state.board.isCorner(pos) && !state.chips.contains(pos)) {
                            validPlacements.add(pos)
                        }
                    }
                } else if (TacticalPatterns.isSuitedConnector(c1, c2)) {
                    activeTactical = TacticalAction.ConnectorSnipe(c1, c2)
                    for (pos in BoardPosition.all) {
                        val chip = state.chips.at(pos)
                        if (chip != null && chip != player.team && !state.isProtected(pos)) {
                            validSnipes.add(pos)
                        }
                    }
                }
            }
        }
    }

    // Single Card Classic Play
    if (selectedCards.size == 1 && activeTactical == null) {
        val card = selectedCards.first()
        when {
            card.isTwoEyedJack() -> {
                for (pos in BoardPosition.all) {
                    if (!state.board.isCorner(pos) && !state.chips.contains(pos)) {
                        validPlacements.add(pos)
                    }
                }
            }
            card.isOneEyedJack() -> {
                for (pos in BoardPosition.all) {
                    val chip = state.chips.at(pos)
                    if (chip != null && chip != player.team && !state.isProtected(pos)) {
                        validSnipes.add(pos)
                    }
                }
            }
            else -> {
                val openPositions = state.board.positionsOf(card).filter { !state.chips.contains(it) }
                validPlacements.addAll(openPositions)
            }
        }
    }

    return CardSelection(
        indices = indices,
        tacticalAction = activeTactical,
        placements = validPlacements,
        snipes = validSnipes,
        glazes = validGlazes,
        kilnPower = null,
    )
}

/** The move a tap on [position] makes with [selection], or null when the tap does nothing. */
fun moveForTap(state: GameState, player: Player, selection: CardSelection, position: BoardPosition): Move? {
    val tactical = selection.tacticalAction
    val selectedIndices = selection.indices
    val hand = state.handOf(player)

    return when {
        tactical is TacticalAction.KilnAction -> when (tactical.power) {
            KilnPower.PLACE -> if (position in selection.placements) Move.KilnPlace(player.id, position) else null
            KilnPower.REMOVE -> if (position in selection.snipes) Move.KilnRemove(player.id, position) else null
            KilnPower.GLAZE -> if (position in selection.glazes) Move.KilnGlaze(player.id, position) else null
        }
        tactical is TacticalAction.TuQuyCraft -> {
            if (position in selection.placements) {
                Move.CraftTuQuy(player.id, tactical.cards, position)
            } else null
        }
        tactical is TacticalAction.PairWild -> {
            if (position in selection.placements) {
                Move.CraftPlace(player.id, tactical.card1, tactical.card2, position)
            } else null
        }
        tactical is TacticalAction.ConnectorSnipe -> {
            if (position in selection.snipes) {
                Move.CraftRemove(player.id, tactical.card1, tactical.card2, position)
            } else null
        }
        selectedIndices.size == 1 -> {
            val card = hand[selectedIndices.first()]
            when {
                card.isOneEyedJack() -> {
                    if (position in selection.snipes) {
                        Move.Remove(player.id, card, position)
                    } else null
                }
                else -> {
                    if (position in selection.placements) {
                        Move.Place(player.id, card, position)
                    } else null
                }
            }
        }
        else -> null
    }
}
