package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.Difficulty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "cricket_prefs")

data class CricketStats(
    val difficulty: Difficulty = Difficulty.STANDARD,
    val gamesWon: Int = 0,
    val gamesPlayed: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val tutorialCompleted: Boolean = false
)

class CricketPreferences(private val context: Context) {

    private object Keys {
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val GAMES_WON = intPreferencesKey("games_won")
        val GAMES_PLAYED = intPreferencesKey("games_played")
        val CURRENT_STREAK = intPreferencesKey("current_streak")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val TUTORIAL_COMPLETED = booleanPreferencesKey("tutorial_completed")
    }

    val statsFlow: Flow<CricketStats> = context.dataStore.data.map { prefs ->
        val difficultyName = prefs[Keys.DIFFICULTY] ?: Difficulty.STANDARD.name
        val difficulty = runCatching { Difficulty.valueOf(difficultyName) }.getOrDefault(Difficulty.STANDARD)
        CricketStats(
            difficulty = difficulty,
            gamesWon = prefs[Keys.GAMES_WON] ?: 0,
            gamesPlayed = prefs[Keys.GAMES_PLAYED] ?: 0,
            currentStreak = prefs[Keys.CURRENT_STREAK] ?: 0,
            bestStreak = prefs[Keys.BEST_STREAK] ?: 0,
            tutorialCompleted = prefs[Keys.TUTORIAL_COMPLETED] ?: false
        )
    }

    suspend fun setDifficulty(difficulty: Difficulty) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DIFFICULTY] = difficulty.name
        }
    }

    suspend fun recordGameResult(won: Boolean) {
        context.dataStore.edit { prefs ->
            val played = prefs[Keys.GAMES_PLAYED] ?: 0
            val wonCount = prefs[Keys.GAMES_WON] ?: 0
            val currentStreak = prefs[Keys.CURRENT_STREAK] ?: 0
            val bestStreak = prefs[Keys.BEST_STREAK] ?: 0

            prefs[Keys.GAMES_PLAYED] = played + 1
            if (won) {
                val nextStreak = currentStreak + 1
                prefs[Keys.GAMES_WON] = wonCount + 1
                prefs[Keys.CURRENT_STREAK] = nextStreak
                if (nextStreak > bestStreak) {
                    prefs[Keys.BEST_STREAK] = nextStreak
                }
            } else {
                prefs[Keys.CURRENT_STREAK] = 0
            }
        }
    }

    suspend fun markTutorialCompleted() {
        context.dataStore.edit { prefs ->
            prefs[Keys.TUTORIAL_COMPLETED] = true
        }
    }
}
