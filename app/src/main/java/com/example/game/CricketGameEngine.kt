package com.example.game

import kotlin.random.Random

data class CricketGameState(
    val grid: List<GridSlot> = emptyList(),
    val drawPile: List<PlayingCard> = emptyList(),
    val selectedIndices: Set<Int> = emptySet(),
    val jokerAssignedValue: Int? = null,
    val jokersRemaining: Int = 2,
    val jokersUsed: Int = 0,
    val difficulty: Difficulty = Difficulty.STANDARD,
    val phase: GamePhase = GamePhase.PLAYING,
    val hintedIndices: Set<Int> = emptySet(),
    val lastRevealedIndex: Int? = null,
    val movesCount: Int = 0,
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
            jokersRemaining = difficulty.maxJokers,
            jokersUsed = 0,
            difficulty = difficulty,
            phase = GamePhase.PLAYING
        )
        return evaluateBoardState(base)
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

        // If draw pile already has 0 cards (edge case), win immediately
        if (state.drawPile.isEmpty()) {
            return state.copy(
                selectedIndices = emptySet(),
                jokerAssignedValue = null,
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
        if (!state.difficulty.hintsEnabled) return state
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
            return state.copy(phase = GamePhase.WON)
        }
        if (state.awaitingIndices.isNotEmpty()) {
            return state.copy(phase = GamePhase.AWAITING_REPLACEMENT)
        }
        if (state.phase == GamePhase.PLACING_JOKER) {
            return state
        }

        val hasCombo = findFirstValidCombo(state.grid) != null
        val hasFaceDown = state.grid.any { !it.isFaceUp }

        val nextPhase = when {
            hasCombo || hasFaceDown -> GamePhase.PLAYING
            state.jokersRemaining > 0 -> GamePhase.DEADLOCKED_WITH_JOKER
            else -> GamePhase.LOST
        }
        return state.copy(phase = nextPhase)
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
            // If one or more Jokers are selected, require explicit assigned value 1..11 (or auto-match if 1 joker)
            val nonJokerSum = cards.filter { !it.isJoker }.sumOf { it.effectiveValue() }
            if (jokerCount == 1) {
                val needed = 11 - nonJokerSum
                if (needed !in 1..11) return false
                return jokerAssignedValue == null || jokerAssignedValue == needed
            }
            // Multiple jokers in one selection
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

        // 1. Check J + Q + K rule
        val jack = faceUpSlots.firstOrNull { !it.card.isJoker && it.card.rank == Rank.JACK }
        val queen = faceUpSlots.firstOrNull { !it.card.isJoker && it.card.rank == Rank.QUEEN }
        val king = faceUpSlots.firstOrNull { !it.card.isJoker && it.card.rank == Rank.KING }
        if (jack != null && queen != null && king != null) {
            return setOf(jack.index, queen.index, king.index)
        }

        // 2. Check non-joker subsets of size >= 2 summing to 11
        val numericSlots = faceUpSlots.filter { !it.card.isJoker }
        findSubsetSum(numericSlots, target = 11, minSize = 2)?.let { return it }

        // 3. Check face-up Jokers (each Joker can represent 1..11)
        val jokers = faceUpSlots.filter { it.card.isJoker }
        if (jokers.isNotEmpty()) {
            val firstJoker = jokers.first()
            // Joker alone = 11 is always valid, or Joker + subset <= 10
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
