package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CardIvory
import com.example.ui.theme.JokerGold
import com.example.ui.theme.JokerPurple
import com.example.ui.theme.SuitBlack
import com.example.ui.theme.SuitRed

enum class Suit(val code: String, val symbol: String, val isRed: Boolean) {
    SPADES("S", "♠", false),
    HEARTS("H", "♥", true),
    DIAMONDS("D", "♦", true),
    CLUBS("C", "♣", false)
}

enum class Rank(val code: String, val label: String, val numericValue: Int) {
    ACE("A", "A", 1),
    TWO("2", "2", 2),
    THREE("3", "3", 3),
    FOUR("4", "4", 4),
    FIVE("5", "5", 5),
    SIX("6", "6", 6),
    SEVEN("7", "7", 7),
    EIGHT("8", "8", 8),
    NINE("9", "9", 9),
    TEN("10", "10", 10),
    JACK("J", "J", 10),
    QUEEN("Q", "Q", 10),
    KING("K", "K", 10)
}

data class PlayingCard(
    val id: String,
    val rank: Rank? = null,
    val suit: Suit? = null,
    val isJoker: Boolean = false,
    val assignedJokerValue: Int? = null
) {
    val textureKey: String
        get() = if (isJoker) "JOKER" else "${rank?.code}_${suit?.code}"

    val displayRank: String
        get() = when {
            isJoker -> if (assignedJokerValue != null) "★$assignedJokerValue" else "★"
            else -> rank?.label ?: "?"
        }

    val displaySuit: String
        get() = if (isJoker) "JOKER" else suit?.symbol ?: ""

    fun effectiveValue(overrideJokerValue: Int? = null): Int =
        if (isJoker) (overrideJokerValue ?: assignedJokerValue ?: 0) else (rank?.numericValue ?: 0)
}

data class GridSlot(
    val index: Int,
    val card: PlayingCard,
    val isFaceUp: Boolean = false,
    val awaitingCover: Boolean = false
)

enum class Difficulty(
    val title: String,
    val subtitle: String,
    val initialFaceUpCount: Int,
    val maxJokers: Int,
    val hintsEnabled: Boolean
) {
    CASUAL(
        title = "Casual",
        subtitle = "3 cards flipped at start • 3 Ad Jokers • Combo hints",
        initialFaceUpCount = 3,
        maxJokers = 3,
        hintsEnabled = true
    ),
    STANDARD(
        title = "Standard",
        subtitle = "2 cards flipped at start • 2 Ad Jokers • Classic rules",
        initialFaceUpCount = 2,
        maxJokers = 2,
        hintsEnabled = false
    ),
    HARD(
        title = "Hard",
        subtitle = "1 card flipped at start • 1 Ad Joker • No hints",
        initialFaceUpCount = 1,
        maxJokers = 1,
        hintsEnabled = false
    )
}

enum class GamePhase {
    PLAYING,
    AWAITING_REPLACEMENT,
    PLACING_JOKER,
    DEADLOCKED_WITH_JOKER,
    WON,
    LOST
}

data class CardVisualSpec(
    val key: String,
    val backgroundColor: Color,
    val accentColor: Color,
    val rankLabel: String,
    val suitSymbol: String
)

/**
 * Single place to swap placeholder card colors/labels for a sprite atlas or drawable map later.
 */
object CardTextures {
    val entries: Map<String, CardVisualSpec> = buildMap {
        for (suit in Suit.entries) {
            for (rank in Rank.entries) {
                val key = "${rank.code}_${suit.code}"
                put(
                    key,
                    CardVisualSpec(
                        key = key,
                        backgroundColor = CardIvory,
                        accentColor = if (suit.isRed) SuitRed else SuitBlack,
                        rankLabel = rank.label,
                        suitSymbol = suit.symbol
                    )
                )
            }
        }
        put(
            "JOKER",
            CardVisualSpec(
                key = "JOKER",
                backgroundColor = JokerPurple,
                accentColor = JokerGold,
                rankLabel = "★",
                suitSymbol = "JOKER"
            )
        )
    }

    fun get(card: PlayingCard): CardVisualSpec {
        return entries[card.textureKey] ?: CardVisualSpec(
            key = card.textureKey,
            backgroundColor = CardIvory,
            accentColor = SuitBlack,
            rankLabel = card.displayRank,
            suitSymbol = card.displaySuit
        )
    }
}
