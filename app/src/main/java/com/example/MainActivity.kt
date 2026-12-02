package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.CricketViewModel
import com.example.ui.GameScreen
import com.example.ui.MenuScreen
import com.example.ui.RulesDialog
import com.example.ui.theme.CricketTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CricketTheme {
                val viewModel: CricketViewModel = viewModel()
                val screen by viewModel.screen.collectAsStateWithLifecycle()
                val stats by viewModel.stats.collectAsStateWithLifecycle()
                val gameState by viewModel.gameState.collectAsStateWithLifecycle()
                var showRules by remember { mutableStateOf(false) }

                when (screen) {
                    AppScreen.MENU -> MenuScreen(
                        stats = stats,
                        onSelectDifficulty = viewModel::selectDifficulty,
                        onPlayClick = { viewModel.startNewGame(stats.difficulty) },
                        onStartTutorial = viewModel::startTutorial,
                        onShowRules = { showRules = true }
                    )
                    AppScreen.GAME -> GameScreen(
                        state = gameState,
                        onBackToMenu = viewModel::returnToMenu,
                        onShowRules = { showRules = true },
                        onCardTapped = viewModel::onCardTapped,
                        onSetJokerValue = viewModel::onSetJokerValue,
                        onClearSelection = viewModel::onClearSelection,
                        onConfirmCombo = viewModel::onConfirmCombo,
                        onPlaceTopCardOnSlot = viewModel::onPlaceTopCardOnSlot,
                        onFlipNextCard = viewModel::onFlipNextCard,
                        onWatchAdForJoker = viewModel::onWatchAdForJoker,
                        onCancelJokerPlacement = viewModel::onCancelJokerPlacement,
                        onRequestHint = viewModel::onRequestHint,
                        onGiveUp = viewModel::onGiveUp,
                        onStartStandardGame = { viewModel.startNewGame(stats.difficulty) },
                        onReplay = {
                            if (gameState.isTutorial) {
                                viewModel.startTutorial()
                            } else {
                                viewModel.startNewGame(stats.difficulty)
                            }
                        }
                    )
                }

                if (showRules) {
                    RulesDialog(onDismiss = { showRules = false })
                }
            }
        }
    }
}
