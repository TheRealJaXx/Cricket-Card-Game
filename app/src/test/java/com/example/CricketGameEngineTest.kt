package com.example

import com.example.game.CricketGameEngine
import com.example.game.Difficulty
import com.example.game.GamePhase
import com.example.game.GridSlot
import com.example.game.PlayingCard
import com.example.game.Rank
import com.example.game.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CricketGameEngineTest {

    @Test
    fun standardDeck_has52UniqueCardsWithNoJokers() {
        val deck = CricketGameEngine.createStandardDeck(Random(42))
        assertEquals(52, deck.size)
        assertEquals(52, deck.map { it.id }.toSet().size)
        assertTrue(deck.none { it.isJoker })
        assertEquals(1, PlayingCard("A_S", Rank.ACE, Suit.SPADES).effectiveValue())
        assertEquals(10, PlayingCard("K_H", Rank.KING, Suit.HEARTS).effectiveValue())
    }

    @Test
    fun newGame_deals9GridCardsAnd43DrawCardsAccordingToDifficulty() {
        val standard = CricketGameEngine.newGame(Difficulty.STANDARD)
        assertEquals(9, standard.grid.size)
        assertEquals(43, standard.drawPile.size)
        assertEquals(2, standard.grid.count { it.isFaceUp })
        assertEquals(2, standard.jokersRemaining)

        val casual = CricketGameEngine.newGame(Difficulty.CASUAL)
        assertEquals(3, casual.grid.count { it.isFaceUp })
        assertEquals(3, casual.jokersRemaining)

        val hard = CricketGameEngine.newGame(Difficulty.HARD)
        assertEquals(1, hard.grid.count { it.isFaceUp })
        assertEquals(1, hard.jokersRemaining)
    }

    @Test
    fun comboDetection_supportsMultiCardElevenAndRoyalTriple() {
        val grid = listOf(
            GridSlot(0, PlayingCard("2_S", Rank.TWO, Suit.SPADES), isFaceUp = true),
            GridSlot(1, PlayingCard("3_H", Rank.THREE, Suit.HEARTS), isFaceUp = true),
            GridSlot(2, PlayingCard("6_D", Rank.SIX, Suit.DIAMONDS), isFaceUp = true),
            GridSlot(3, PlayingCard("J_C", Rank.JACK, Suit.CLUBS), isFaceUp = true),
            GridSlot(4, PlayingCard("Q_H", Rank.QUEEN, Suit.HEARTS), isFaceUp = true),
            GridSlot(5, PlayingCard("K_S", Rank.KING, Suit.SPADES), isFaceUp = true),
            GridSlot(6, PlayingCard("4_S", Rank.FOUR, Suit.SPADES), isFaceUp = false),
            GridSlot(7, PlayingCard("7_C", Rank.SEVEN, Suit.CLUBS), isFaceUp = false),
            GridSlot(8, PlayingCard("9_D", Rank.NINE, Suit.DIAMONDS), isFaceUp = false)
        )

        assertTrue(CricketGameEngine.isSelectionValid(grid, setOf(0, 1, 2), null))
        assertTrue(CricketGameEngine.isSelectionValid(grid, setOf(3, 4, 5), null))
        assertFalse(CricketGameEngine.isSelectionValid(grid, setOf(0, 3), null))
        assertNotNull(CricketGameEngine.findFirstValidCombo(grid))
    }

    @Test
    fun lossDetection_triggersWhenAllFaceUpAndNoComboExists() {
        val noComboGrid = listOf(
            GridSlot(0, PlayingCard("2_S", Rank.TWO, Suit.SPADES), isFaceUp = true),
            GridSlot(1, PlayingCard("2_H", Rank.TWO, Suit.HEARTS), isFaceUp = true),
            GridSlot(2, PlayingCard("2_D", Rank.TWO, Suit.DIAMONDS), isFaceUp = true),
            GridSlot(3, PlayingCard("2_C", Rank.TWO, Suit.CLUBS), isFaceUp = true),
            GridSlot(4, PlayingCard("10_S", Rank.TEN, Suit.SPADES), isFaceUp = true),
            GridSlot(5, PlayingCard("10_H", Rank.TEN, Suit.HEARTS), isFaceUp = true),
            GridSlot(6, PlayingCard("10_D", Rank.TEN, Suit.DIAMONDS), isFaceUp = true),
            GridSlot(7, PlayingCard("10_C", Rank.TEN, Suit.CLUBS), isFaceUp = true),
            GridSlot(8, PlayingCard("J_S", Rank.JACK, Suit.SPADES), isFaceUp = true)
        )
        assertNull(CricketGameEngine.findFirstValidCombo(noComboGrid))
        val state = CricketGameEngine.evaluateBoardState(
            com.example.game.CricketGameState(
                grid = noComboGrid,
                drawPile = listOf(PlayingCard("A_S", Rank.ACE, Suit.SPADES)),
                jokersRemaining = 0
            )
        )
        assertEquals(GamePhase.LOST, state.phase)
    }

    @Test
    fun blindPlacement_emptiesDrawPileAndWins() {
        val deck = CricketGameEngine.createStandardDeck(Random(7))
        var state = CricketGameEngine.newGame(Difficulty.STANDARD, deck).copy(
            grid = listOf(
                GridSlot(0, PlayingCard("5_S", Rank.FIVE, Suit.SPADES), isFaceUp = true),
                GridSlot(1, PlayingCard("6_H", Rank.SIX, Suit.HEARTS), isFaceUp = true),
                GridSlot(2, PlayingCard("3_D", Rank.THREE, Suit.DIAMONDS), isFaceUp = true),
                GridSlot(3, PlayingCard("4_C", Rank.FOUR, Suit.CLUBS), isFaceUp = true),
                GridSlot(4, PlayingCard("7_S", Rank.SEVEN, Suit.SPADES), isFaceUp = true),
                GridSlot(5, PlayingCard("8_H", Rank.EIGHT, Suit.HEARTS), isFaceUp = true),
                GridSlot(6, PlayingCard("9_D", Rank.NINE, Suit.DIAMONDS), isFaceUp = true),
                GridSlot(7, PlayingCard("A_C", Rank.ACE, Suit.CLUBS), isFaceUp = true),
                GridSlot(8, PlayingCard("K_S", Rank.KING, Suit.SPADES), isFaceUp = true)
            ),
            drawPile = listOf(
                PlayingCard("2_D", Rank.TWO, Suit.DIAMONDS),
                PlayingCard("Q_C", Rank.QUEEN, Suit.CLUBS)
            )
        )
        state = CricketGameEngine.toggleSelectCard(state, 0)
        state = CricketGameEngine.toggleSelectCard(state, 1)
        state = CricketGameEngine.confirmSelectedCombo(state)
        assertEquals(GamePhase.AWAITING_REPLACEMENT, state.phase)

        state = CricketGameEngine.placeTopDrawCardOnSlot(state, 0)
        assertEquals(GamePhase.AWAITING_REPLACEMENT, state.phase)
        assertEquals(1, state.drawPile.size)

        state = CricketGameEngine.placeTopDrawCardOnSlot(state, 1)
        assertEquals(GamePhase.WON, state.phase)
        assertTrue(state.drawPile.isEmpty())
    }

    @Test
    fun tutorialGame_fullWalkthroughWins() {
        var state = CricketGameEngine.newTutorialGame()
        assertTrue(state.isTutorial)
        assertEquals(8, state.drawPile.size)

        // Step 1: 4 + 7 = 11 on slots 0 & 1
        state = CricketGameEngine.toggleSelectCard(state, 0)
        state = CricketGameEngine.toggleSelectCard(state, 1)
        state = CricketGameEngine.confirmSelectedCombo(state)
        state = CricketGameEngine.placeTopDrawCardOnSlot(state, 0) // 5C
        state = CricketGameEngine.placeTopDrawCardOnSlot(state, 1) // 5D

        // Step 2: Flip slot 2 (Ace) -> 5 + 5 + 1 = 11
        state = CricketGameEngine.flipNextFaceDown(state)
        state = CricketGameEngine.toggleSelectCard(state, 0)
        state = CricketGameEngine.toggleSelectCard(state, 1)
        state = CricketGameEngine.toggleSelectCard(state, 2)
        state = CricketGameEngine.confirmSelectedCombo(state)
        state = CricketGameEngine.placeTopDrawCardOnSlot(state, 0)
        state = CricketGameEngine.placeTopDrawCardOnSlot(state, 1)
        state = CricketGameEngine.placeTopDrawCardOnSlot(state, 2)

        // Step 3: Flip J, Q, K on slots 3, 4, 5 -> Royal Triple
        state = CricketGameEngine.flipNextFaceDown(state)
        state = CricketGameEngine.flipNextFaceDown(state)
        state = CricketGameEngine.flipNextFaceDown(state)
        state = CricketGameEngine.toggleSelectCard(state, 3)
        state = CricketGameEngine.toggleSelectCard(state, 4)
        state = CricketGameEngine.toggleSelectCard(state, 5)
        state = CricketGameEngine.confirmSelectedCombo(state)

        // Final 3 blind placements empty the draw pile -> WON
        state = CricketGameEngine.placeTopDrawCardOnSlot(state, 3)
        state = CricketGameEngine.placeTopDrawCardOnSlot(state, 4)
        state = CricketGameEngine.placeTopDrawCardOnSlot(state, 5)
        assertEquals(GamePhase.WON, state.phase)
        assertTrue(state.drawPile.isEmpty())
    }
}
