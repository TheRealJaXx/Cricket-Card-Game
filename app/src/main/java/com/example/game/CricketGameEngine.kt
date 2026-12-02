package com.example.game

import kotlin.random.Random

data class CricketGameState(
    val grid: List<GridSlot> = emptyList(),
    val drawPile: List<PlayingCard> = emptyList(),
    val initialDrawPileSize: Int = 43,
    val selectedIndices: Set<Int> = emptySet(),
    val jokerAssignedValue: Int? = null,
    val jokersRemaining: Int = 2,
    val jokersUsed: Int = 0,
    val difficulty: Difficulty = Difficulty.STANDARD,
    val isTutorial: Boolean = false,
    val phase: GamePhase = GamePhase.PLAYING,
    val hintedIndices: Set<Int> = emptySet(),
    val lastRevealedIndex: Int? = null,
    val movesCount: Int = 0,
    val combosCleared: Int = 0,
    val lastComboLabel: String? = null,
    val statusMessage: String? = null
) {
    val awaitingIndices: Set<Int>
        get() = grid.filter { it.awaitingCover }.map { it.index }.toSet()

    val faceDownIndices: List<Int>
        get() = grid.filter { !it.isFaceUp }.map { it.index }

    val hasSelectedJoker: Boolean
        get() = selectedIndices.any { idx -> grid.getOrNull(idx)?.card?.isJoker == true }

    val selectedSum: Int
        get() = selectedIndices.sumOf { idx ->
            val card = grid.getOrNull(idx)?.card ?: return@sumOf 0
            card.effectiveValue(if (card.isJoker) jokerAssignedValue else null)
        }

    val isSelectedRoyalTriple: Boolean
        get() {
            if (selectedIndices.size != 3) return false
            val cards = selectedIndices.mapNotNull { grid.getOrNull(it)?.card }
            if (cards.any { it.isJoker }) return false
            val ranks = cards.mapNotNull { it.rank }.toSet()
            return ranks == setOf(Rank.JACK, Rank.QUEEN, Rank.KING)
        }

    val isSelectionValidCombo: Boolean
        get() = CricketGameEngine.isSelectionValid(grid, selectedIndices, jokerAssignedValue)

    val deckProgress: Float
        get() = if (initialDrawPileSize <= 0) 1f else {
            ((initialDrawPileSize - drawPile.size).toFloat() / initialDrawPileSize).coerceIn(0f, 1f)
        }

    val tutorialCoachMessage: String?
        get() {
            if (!isTutorial) return null
            return when (phase) {
                GamePhase.WON -> "Tutorial complete! You're ready for a full 52-card game."
                GamePhase.AWAITING_REPLACEMENT ->
                    "Drag the facedown Draw Pile card onto a highlighted DROP slot (${awaitingIndices.size} left). It reveals on drop!"
                GamePhase.PLACING_JOKER ->
                    "Tap any card on the 3×3 grid to replace it with a Joker."
                else -> {
                    val combo = CricketGameEngine.findFirstValidCombo(grid)
                    if (combo != null) {
                        val cards = combo.mapNotNull { grid.getOrNull(it)?.card }
                        val isRoyal = cards.size == 3 &&
                            cards.mapNotNull { it.rank }.toSet() == setOf(Rank.JACK, Rank.QUEEN, Rank.KING)
                        when {
                            isSelectionValidCombo -> "Nice! Now tap Clear Combo below."
                            isRoyal -> "Royal Triple! Tap J, Q, and K together, then tap Clear Combo."
                            combo.size >= 3 -> "3-Card Combo! Tap ${cards.joinToString(" + ") { it.displayRank }} = 11."
                            else -> "Tap ${cards.joinToString(" + ") { it.displayRank }} to make 11, then tap Clear Combo."
                        }
                    } else if (faceDownIndices.isNotEmpty()) {
                        "No combo totals 11 yet — tap Flip Card (or a facedown card) to reveal the next card."
                    } else {
                        null
                    }
                }
            }
        }
}

/**
 * Pure Kotlin game state & rules engine with zero Android UI dependencies.
 */
object CricketGameEngine {

    fun createStandardDeck(random: Random = Random.Default): List<PlayingCard> {
        val deck = buildList {
            for (suit in Suit.entries) {
                for (rank in Rank.entries) {
                    add(PlayingCard(id = "${rank.code}_${suit.code}", rank = rank, suit = suit))
                }
            }
        }
        return deck.shuffled(random)
    }

    fun newGame(
        difficulty: Difficulty = Difficulty.STANDARD,
        deck: List<PlayingCard> = createStandardDeck()
    ): CricketGameState {
        require(deck.size >= 9) { "Deck must contain at least 9 cards" }
        val gridCards = deck.take(9)
        val remainingDraw = deck.drop(9)
        val initialGrid = gridCards.mapIndexed { index, card ->
            GridSlot(
                index = index,
                card = card,
                isFaceUp = index < difficulty.initialFaceUpCount,
                awaitingCover = false
            )
        }
        val base = CricketGameState(
            grid = initialGrid,
            drawPile = remainingDraw,
            initialDrawPileSize = remainingDraw.size,
            jokersRemaining = difficulty.maxJokers,
            jokersUsed = 0,
            difficulty = difficulty,
            isTutorial = false,
            phase = GamePhase.PLAYING
        )
        return evaluateBoardState(base)
    }

    /**
     * Curated 17-card mini-deck teaching 2-card 11, blind drop, flipping + 3-card 11, and J+Q+K.
     */
    fun newTutorialGame(): CricketGameState {
        val tutorialGrid = listOf(
            GridSlot(0, PlayingCard("T_4_S", Rank.FOUR, Suit.SPADES), isFaceUp = true),
            GridSlot(1, PlayingCard("T_7_H", Rank.SEVEN, Suit.HEARTS), isFaceUp = true),
            GridSlot(2, PlayingCard("T_A_H", Rank.ACE, Suit.HEARTS), isFaceUp = false),
            GridSlot(3, PlayingCard("T_J_S", Rank.JACK, Suit.SPADES), isFaceUp = false),
            GridSlot(4, PlayingCard("T_Q_H", Rank.QUEEN, Suit.HEARTS), isFaceUp = false),
            GridSlot(5, PlayingCard("T_K_D", Rank.KING, Suit.DIAMONDS), isFaceUp = false),
            GridSlot(6, PlayingCard("T_8_C", Rank.EIGHT, Suit.CLUBS), isFaceUp = false),
            GridSlot(7, PlayingCard("T_9_D", Rank.NINE, Suit.DIAMONDS), isFaceUp = false),
            GridSlot(8, PlayingCard("T_10_S", Rank.TEN, Suit.SPADES), isFaceUp = false)
        )
        val tutorialDrawPile = listOf(
            PlayingCard("T_5_C", Rank.FIVE, Suit.CLUBS),
            PlayingCard("T_5_D", Rank.FIVE, Suit.DIAMONDS),
            PlayingCard("T_10_C", Rank.TEN, Suit.CLUBS),
            PlayingCard("T_10_D", Rank.TEN, Suit.DIAMONDS),
            PlayingCard("T_10_H", Rank.TEN, Suit.HEARTS),
            PlayingCard("T_2_S", Rank.TWO, Suit.SPADES),
            PlayingCard("T_3_C", Rank.THREE, Suit.CLUBS),
            PlayingCard("T_6_D", Rank.SIX, Suit.DIAMONDS)
        )
        val hinted = findFirstValidCombo(tutorialGrid).orEmpty()
        return evaluateBoardState(
            CricketGameState(
                grid = tutorialGrid,
                drawPile = tutorialDrawPile,
                initialDrawPileSize = tutorialDrawPile.size,
                jokersRemaining = 1,
                jokersUsed = 0,
                difficulty = Difficulty.CASUAL,
                isTutorial = true,
                hintedIndices = hinted,
                phase = GamePhase.PLAYING
            )
        )
    }

    fun toggleSelectCard(state: CricketGameState, index: Int): CricketGameState {
        if (state.phase != GamePhase.PLAYING && state.phase != GamePhase.DEADLOCKED_WITH_JOKER) {
            return state
        }
        val slot = state.grid.getOrNull(index) ?: return state
        if (!slot.isFaceUp || slot.awaitingCover) return state

        val nextSelection = if (index in state.selectedIndices) {
            state.selectedIndices - index
        } else {
            state.selectedIndices + index
        }

        val stillHasJoker = nextSelection.any { state.grid.getOrNull(it)?.card?.isJoker == true }
        val nextJokerValue = if (stillHasJoker) state.jokerAssignedValue else null

        return state.copy(
            selectedIndices = nextSelection,
            jokerAssignedValue = nextJokerValue,
            statusMessage = null
        )
    }

    fun setJokerValue(state: CricketGameState, value: Int?): CricketGameState {
        if (value != null && value !in 1..11) return state
        return state.copy(jokerAssignedValue = value, statusMessage = null)
    }

    fun clearSelection(state: CricketGameState): CricketGameState {
        return state.copy(selectedIndices = emptySet(), jokerAssignedValue = null, statusMessage = null)
    }

    fun confirmSelectedCombo(state: CricketGameState): CricketGameState {
        if (state.phase != GamePhase.PLAYING && state.phase != GamePhase.DEADLOCKED_WITH_JOKER) {
            return state
        }
        if (!isSelectionValid(state.grid, state.selectedIndices, state.jokerAssignedValue)) {
            return state.copy(statusMessage = "Select cards totaling 11, or J + Q + K.")
        }

        val comboLabel = when {
            state.isSelectedRoyalTriple -> "Royal Triple J+Q+K!"
            state.selectedIndices.size >= 4 -> "${state.selectedIndices.size}-Card Combo!"
            state.selectedIndices.size == 3 -> "3-Card Combo!"
            else -> "11 Cleared!"
        }

        if (state.drawPile.isEmpty()) {
            return state.copy(
                selectedIndices = emptySet(),
                jokerAssignedValue = null,
                combosCleared = state.combosCleared + 1,
                lastComboLabel = comboLabel,
                phase = GamePhase.WON
            )
        }

        val updatedGrid = state.grid.map { slot ->
            if (slot.index in state.selectedIndices) {
                slot.copy(awaitingCover = true)
            } else {
                slot
            }
        }
        return state.copy(
            grid = updatedGrid,
            selectedIndices = emptySet(),
            jokerAssignedValue = null,
            hintedIndices = emptySet(),
            phase = GamePhase.AWAITING_REPLACEMENT,
            movesCount = state.movesCount + 1,
            combosCleared = state.combosCleared + 1,
            lastComboLabel = comboLabel,
            statusMessage = "Drag the top card onto each highlighted slot."
        )
    }

    /**
     * Blind placement: covers an awaiting slot with the top card of the draw pile and reveals it.
     */
    fun placeTopDrawCardOnSlot(state: CricketGameState, targetIndex: Int): CricketGameState {
        if (state.phase != GamePhase.AWAITING_REPLACEMENT) return state
        val targetSlot = state.grid.getOrNull(targetIndex) ?: return state
        if (!targetSlot.awaitingCover) return state
        if (state.drawPile.isEmpty()) {
            return state.copy(phase = GamePhase.WON)
        }

        val drawnCard = state.drawPile.first()
        val remainingPile = state.drawPile.drop(1)

        val updatedGrid = state.grid.map { slot ->
            if (slot.index == targetIndex) {
                slot.copy(card = drawnCard, isFaceUp = true, awaitingCover = false)
            } else {
                slot
            }
        }

        val stillAwaiting = updatedGrid.any { it.awaitingCover }
        if (remainingPile.isEmpty()) {
            val finalizedGrid = updatedGrid.map { it.copy(awaitingCover = false) }
            return state.copy(
                grid = finalizedGrid,
                drawPile = emptyList(),
                lastRevealedIndex = targetIndex,
                phase = GamePhase.WON,
                statusMessage = "Draw pile emptied!"
            )
        }

        val nextState = state.copy(
            grid = updatedGrid,
            drawPile = remainingPile,
            lastRevealedIndex = targetIndex,
            phase = if (stillAwaiting) GamePhase.AWAITING_REPLACEMENT else GamePhase.PLAYING,
            statusMessage = null
        )

        return if (stillAwaiting) nextState else evaluateBoardState(nextState)
    }

    /**
     * Flips the next facedown card on the 3x3 grid (or a tapped facedown slot).
     */
    fun flipNextFaceDown(state: CricketGameState, specificIndex: Int? = null): CricketGameState {
        if (state.phase != GamePhase.PLAYING) return state
        val targetIndex = when {
            specificIndex != null -> {
                val slot = state.grid.getOrNull(specificIndex)
                if (slot != null && !slot.isFaceUp) specificIndex else null
            }
            else -> state.grid.firstOrNull { !it.isFaceUp }?.index
        } ?: return state

        val updatedGrid = state.grid.map { slot ->
            if (slot.index == targetIndex) slot.copy(isFaceUp = true) else slot
        }

        return evaluateBoardState(
            state.copy(
                grid = updatedGrid,
                selectedIndices = emptySet(),
                jokerAssignedValue = null,
                hintedIndices = emptySet(),
                lastRevealedIndex = targetIndex,
                movesCount = state.movesCount + 1,
                lastComboLabel = null,
                statusMessage = null
            )
        )
    }

    fun activateJokerPlacement(state: CricketGameState): CricketGameState {
        if (state.jokersRemaining <= 0) return state
        if (state.phase == GamePhase.WON || state.phase == GamePhase.LOST || state.phase == GamePhase.AWAITING_REPLACEMENT) {
            return state
        }
        return state.copy(
            phase = GamePhase.PLACING_JOKER,
            selectedIndices = emptySet(),
            jokerAssignedValue = null,
            statusMessage = "Tap any card on the grid to place your Joker."
        )
    }

    fun cancelJokerPlacement(state: CricketGameState): CricketGameState {
        if (state.phase != GamePhase.PLACING_JOKER) return state
        return evaluateBoardState(state.copy(phase = GamePhase.PLAYING, statusMessage = null))
    }

    fun placeJokerOnSlot(state: CricketGameState, targetIndex: Int): CricketGameState {
        if (state.phase != GamePhase.PLACING_JOKER) return state
        if (targetIndex !in 0..8) return state
        if (state.jokersRemaining <= 0) return state

        val jokerCard = PlayingCard(
            id = "JOKER_${state.jokersUsed + 1}",
            isJoker = true
        )
        val updatedGrid = state.grid.map { slot ->
            if (slot.index == targetIndex) {
                slot.copy(card = jokerCard, isFaceUp = true, awaitingCover = false)
            } else {
                slot
            }
        }

        return evaluateBoardState(
            state.copy(
                grid = updatedGrid,
                jokersRemaining = state.jokersRemaining - 1,
                jokersUsed = state.jokersUsed + 1,
                lastRevealedIndex = targetIndex,
                phase = GamePhase.PLAYING,
                statusMessage = "Joker placed! Tap it in a combo and pick 1–11."
            )
        )
    }

    fun requestHint(state: CricketGameState): CricketGameState {
        if (!state.difficulty.hintsEnabled && !state.isTutorial) return state
        val validCombo = findFirstValidCombo(state.grid)
        return if (validCombo != null) {
            state.copy(
                hintedIndices = validCombo,
                statusMessage = "Hint highlighted on the board."
            )
        } else if (state.faceDownIndices.isNotEmpty()) {
            state.copy(
                hintedIndices = emptySet(),
                statusMessage = "No combo on board yet — flip the next facedown card."
            )
        } else {
            state
        }
    }

    fun giveUp(state: CricketGameState): CricketGameState {
        return state.copy(phase = GamePhase.LOST, statusMessage = "Game ended.")
    }

    fun evaluateBoardState(state: CricketGameState): CricketGameState {
        if (state.drawPile.isEmpty()) {
            return state.copy(phase = GamePhase.WON, hintedIndices = emptySet())
        }
        if (state.awaitingIndices.isNotEmpty()) {
            return state.copy(phase = GamePhase.AWAITING_REPLACEMENT)
        }
        if (state.phase == GamePhase.PLACING_JOKER) {
            return state
        }

        val combo = findFirstValidCombo(state.grid)
        val hasCombo = combo != null
        val hasFaceDown = state.grid.any { !it.isFaceUp }

        val nextPhase = when {
            hasCombo || hasFaceDown -> GamePhase.PLAYING
            state.jokersRemaining > 0 -> GamePhase.DEADLOCKED_WITH_JOKER
            else -> GamePhase.LOST
        }
        val tutorialHints = if (state.isTutorial && combo != null) combo else emptySet()
        return state.copy(
            phase = nextPhase,
            hintedIndices = if (state.isTutorial) tutorialHints else state.hintedIndices
        )
    }

    fun isSelectionValid(
        grid: List<GridSlot>,
        selectedIndices: Set<Int>,
        jokerAssignedValue: Int?
    ): Boolean {
        if (selectedIndices.isEmpty()) return false
        val cards = selectedIndices.mapNotNull { idx ->
            val slot = grid.getOrNull(idx) ?: return false
            if (!slot.isFaceUp || slot.awaitingCover) return false
            slot.card
        }
        if (cards.size != selectedIndices.size) return false

        val jokerCount = cards.count { it.isJoker }
        if (jokerCount == 0) {
            if (cards.size == 3) {
                val ranks = cards.mapNotNull { it.rank }.toSet()
                if (ranks == setOf(Rank.JACK, Rank.QUEEN, Rank.KING)) return true
            }
            if (cards.size < 2) return false
            return cards.sumOf { it.effectiveValue() } == 11
        } else {
            val nonJokerSum = cards.filter { !it.isJoker }.sumOf { it.effectiveValue() }
            if (jokerCount == 1) {
                val needed = 11 - nonJokerSum
                if (needed !in 1..11) return false
                return jokerAssignedValue == null || jokerAssignedValue == needed
            }
            val valPerJoker = jokerAssignedValue ?: return false
            return nonJokerSum + jokerCount * valPerJoker == 11
        }
    }

    /**
     * Finds any valid combo among face-up, non-awaiting cards on the 3x3 grid.
     * Supports subsets summing to 11 (2+ cards, or 1+ cards when Joker is used) and J+Q+K triple.
     */
    fun findFirstValidCombo(grid: List<GridSlot>): Set<Int>? {
        val faceUpSlots = grid.filter { it.isFaceUp && !it.awaitingCover }
        if (faceUpSlots.isEmpty()) return null

        val jack = faceUpSlots.firstOrNull { !it.card.isJoker && it.card.rank == Rank.JACK }
        val queen = faceUpSlots.firstOrNull { !it.card.isJoker && it.card.rank == Rank.QUEEN }
        val king = faceUpSlots.firstOrNull { !it.card.isJoker && it.card.rank == Rank.KING }
        if (jack != null && queen != null && king != null) {
            return setOf(jack.index, queen.index, king.index)
        }

        val numericSlots = faceUpSlots.filter { !it.card.isJoker }
        findSubsetSum(numericSlots, target = 11, minSize = 2)?.let { return it }

        val jokers = faceUpSlots.filter { it.card.isJoker }
        if (jokers.isNotEmpty()) {
            val firstJoker = jokers.first()
            for (subSum in 10 downTo 1) {
                findSubsetSum(numericSlots, target = subSum, minSize = 1)?.let { sub ->
                    return sub + firstJoker.index
                }
            }
            return setOf(firstJoker.index)
        }

        return null
    }

    private fun findSubsetSum(
        slots: List<GridSlot>,
        target: Int,
        minSize: Int
    ): Set<Int>? {
        val chosen = mutableListOf<Int>()
        fun dfs(pos: Int, currentSum: Int): Boolean {
            if (currentSum == target && chosen.size >= minSize) return true
            if (currentSum > target || pos >= slots.size) return false

            val slot = slots[pos]
            val value = slot.card.effectiveValue()
            if (value in 1..10 && currentSum + value <= target) {
                chosen.add(slot.index)
                if (dfs(pos + 1, currentSum + value)) return true
                chosen.removeAt(chosen.lastIndex)
            }
            return dfs(pos + 1, currentSum)
        }
        return if (dfs(0, 0)) chosen.toSet() else null
    }
}
