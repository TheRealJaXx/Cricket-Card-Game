package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CricketPreferences
import com.example.data.CricketStats
import com.example.game.AdManager
import com.example.game.CricketGameEngine
import com.example.game.CricketGameState
import com.example.game.Difficulty
import com.example.game.GamePhase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    MENU,
    GAME
}

class CricketViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = CricketPreferences(application.applicationContext)

    val stats: StateFlow<CricketStats> = preferences.statsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CricketStats())

    private val _screen = MutableStateFlow(AppScreen.MENU)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _gameState = MutableStateFlow(CricketGameEngine.newGame(Difficulty.STANDARD))
    val gameState: StateFlow<CricketGameState> = _gameState.asStateFlow()

    private var resultRecordedForCurrentHand = false

    fun selectDifficulty(difficulty: Difficulty) {
        viewModelScope.launch {
            preferences.setDifficulty(difficulty)
        }
    }

    fun startNewGame(difficulty: Difficulty = stats.value.difficulty) {
        resultRecordedForCurrentHand = false
        _gameState.value = CricketGameEngine.newGame(difficulty)
        _screen.value = AppScreen.GAME
    }

    fun startTutorial() {
        resultRecordedForCurrentHand = false
        _gameState.value = CricketGameEngine.newTutorialGame()
        _screen.value = AppScreen.GAME
    }

    fun returnToMenu() {
        _screen.value = AppScreen.MENU
    }

    fun onCardTapped(index: Int) {
        val current = _gameState.value
        val updated = when (current.phase) {
            GamePhase.PLACING_JOKER -> CricketGameEngine.placeJokerOnSlot(current, index)
            GamePhase.PLAYING, GamePhase.DEADLOCKED_WITH_JOKER -> {
                val slot = current.grid.getOrNull(index)
                if (slot != null && !slot.isFaceUp && current.phase == GamePhase.PLAYING) {
                    CricketGameEngine.flipNextFaceDown(current, specificIndex = index)
                } else {
                    CricketGameEngine.toggleSelectCard(current, index)
                }
            }
            else -> current
        }
        updateGameState(updated)
    }

    fun onSetJokerValue(value: Int?) {
        updateGameState(CricketGameEngine.setJokerValue(_gameState.value, value))
    }

    fun onClearSelection() {
        updateGameState(CricketGameEngine.clearSelection(_gameState.value))
    }

    fun onConfirmCombo() {
        updateGameState(CricketGameEngine.confirmSelectedCombo(_gameState.value))
    }

    fun onPlaceTopCardOnSlot(targetIndex: Int) {
        updateGameState(CricketGameEngine.placeTopDrawCardOnSlot(_gameState.value, targetIndex))
    }

    fun onFlipNextCard() {
        updateGameState(CricketGameEngine.flipNextFaceDown(_gameState.value))
    }

    fun onWatchAdForJoker() {
        AdManager.showRewardedAd {
            updateGameState(CricketGameEngine.activateJokerPlacement(_gameState.value))
        }
    }

    fun onCancelJokerPlacement() {
        updateGameState(CricketGameEngine.cancelJokerPlacement(_gameState.value))
    }

    fun onRequestHint() {
        updateGameState(CricketGameEngine.requestHint(_gameState.value))
    }

    fun onGiveUp() {
        updateGameState(CricketGameEngine.giveUp(_gameState.value))
    }

    private fun updateGameState(next: CricketGameState) {
        _gameState.value = next
        if (!resultRecordedForCurrentHand && (next.phase == GamePhase.WON || next.phase == GamePhase.LOST)) {
            resultRecordedForCurrentHand = true
            viewModelScope.launch {
                if (next.isTutorial) {
                    if (next.phase == GamePhase.WON) {
                        preferences.markTutorialCompleted()
                    }
                } else {
                    preferences.recordGameResult(next.phase == GamePhase.WON)
                }
            }
        }
    }
}
