package com.example.data

import android.content.Context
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
    val gamesPlayed: Int = 0
)

class CricketPreferences(private val context: Context) {

    private object Keys {
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val GAMES_WON = intPreferencesKey("games_won")
        val GAMES_PLAYED = intPreferencesKey("games_played")
    }

    val statsFlow: Flow<CricketStats> = context.dataStore.data.map { prefs ->
        val difficultyName = prefs[Keys.DIFFICULTY] ?: Difficulty.STANDARD.name
        val difficulty = runCatching { Difficulty.valueOf(difficultyName) }.getOrDefault(Difficulty.STANDARD)
        CricketStats(
            difficulty = difficulty,
            gamesWon = prefs[Keys.GAMES_WON] ?: 0,
            gamesPlayed = prefs[Keys.GAMES_PLAYED] ?: 0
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
            prefs[Keys.GAMES_PLAYED] = played + 1
            if (won) {
                prefs[Keys.GAMES_WON] = wonCount + 1
            }
        }
    }
}
