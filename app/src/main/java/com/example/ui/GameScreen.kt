package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.game.CricketGameState
import com.example.game.GamePhase
import com.example.ui.theme.CardBackNavy
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CreamText
import com.example.ui.theme.FeltBorder
import com.example.ui.theme.FeltDeep
import com.example.ui.theme.FeltMid
import com.example.ui.theme.FeltSurface
import com.example.ui.theme.FeltSurfaceLight
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.JokerGold
import com.example.ui.theme.JokerPurple
import com.example.ui.theme.MintDark
import com.example.ui.theme.MintValid
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSage
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    state: CricketGameState,
    onBackToMenu: () -> Unit,
    onShowRules: () -> Unit,
    onCardTapped: (Int) -> Unit,
    onSetJokerValue: (Int?) -> Unit,
    onClearSelection: () -> Unit,
    onConfirmCombo: () -> Unit,
    onPlaceTopCardOnSlot: (Int) -> Unit,
    onFlipNextCard: () -> Unit,
    onWatchAdForJoker: () -> Unit,
    onCancelJokerPlacement: () -> Unit,
    onRequestHint: () -> Unit,
    onGiveUp: () -> Unit,
    onStartStandardGame: () -> Unit,
    onReplay: () -> Unit
) {
    BackHandler(onBack = onBackToMenu)

    val haptic = LocalHapticFeedback.current
    val slotBounds = remember { mutableStateMapOf<Int, Rect>() }
    var dragOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var isDraggingDrawCard by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    val pointerInRoot = dragOriginInRoot + dragOffset
    val hoveredTargetIndex = if (isDraggingDrawCard && state.phase == GamePhase.AWAITING_REPLACEMENT) {
        slotBounds.entries.firstOrNull { (idx, rect) ->
            idx in state.awaitingIndices && rect.contains(pointerInRoot)
        }?.key
    } else {
        null
    }

    val animatedProgress by animateFloatAsState(
        targetValue = state.deckProgress,
        label = "deck_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(FeltMid, FeltDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 540.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBackToMenu,
                    modifier = Modifier.testTag("back_to_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back_button_cd),
                        tint = CreamText
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = FeltSurface,
                    border = BorderStroke(1.dp, if (state.isTutorial) MintValid else FeltBorder)
                ) {
                    Text(
                        text = if (state.isTutorial) {
                            "Tutorial • ${state.drawPile.size} left"
                        } else {
                            "${state.difficulty.title} • ${state.drawPile.size} left"
                        },
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isTutorial) MintValid else GoldAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Row {
                    IconButton(onClick = onReplay, modifier = Modifier.testTag("restart_button")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Restart hand", tint = CreamText)
                    }
                    IconButton(onClick = onShowRules, modifier = Modifier.testTag("rules_icon_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = stringResource(R.string.rules_button_cd),
                            tint = CreamText
                        )
                    }
                }
            }

            // Deck Progress Bar
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (state.isTutorial) MintValid else GoldAccent,
                trackColor = FeltSurface,
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Status / Tutorial Coach Banner
            StatusBanner(state = state, onCancelJokerPlacement = onCancelJokerPlacement)

            // Combo Celebration Pill
            AnimatedVisibility(
                visible = state.lastComboLabel != null && state.phase == GamePhase.AWAITING_REPLACEMENT,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier.padding(top = 6.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = MintValid.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, MintValid)
                ) {
                    Text(
                        text = "✦ ${state.lastComboLabel ?: ""} (${state.combosCleared} cleared)",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MintValid,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3x3 Card Grid
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val spacing = 10.dp
                val maxCardWidthFromWidth = (maxWidth - spacing * 2) / 3f
                val maxCardWidthFromHeight = ((maxHeight - spacing * 2) / 3f) * 0.72f
                val cardWidth = min(min(maxCardWidthFromWidth, maxCardWidthFromHeight), 116.dp)

                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (row in 0 until 3) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (col in 0 until 3) {
                                val idx = row * 3 + col
                                val slot = state.grid.getOrNull(idx)
                                if (slot != null) {
                                    Box(
                                        modifier = Modifier
                                            .width(cardWidth)
                                            .onGloballyPositioned { coords ->
                                                slotBounds[idx] = coords.boundsInRoot()
                                            }
                                    ) {
                                        PlayingCardSlot(
                                            slot = slot,
                                            isSelected = idx in state.selectedIndices,
                                            isHinted = idx in state.hintedIndices,
                                            isDragHovered = hoveredTargetIndex == idx,
                                            isPlacingJokerMode = state.phase == GamePhase.PLACING_JOKER,
                                            assignedJokerValue = state.jokerAssignedValue,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (state.phase == GamePhase.AWAITING_REPLACEMENT && slot.awaitingCover) {
                                                    onPlaceTopCardOnSlot(idx)
                                                } else {
                                                    onCardTapped(idx)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Joker Value Selector when a Joker is included in the current selection
            if (state.hasSelectedJoker && state.phase != GamePhase.AWAITING_REPLACEMENT) {
                val otherSum = state.selectedIndices.sumOf { idx ->
                    val card = state.grid.getOrNull(idx)?.card
                    if (card != null && !card.isJoker) card.effectiveValue() else 0
                }
                JokerValuePickerCard(
                    currentValue = state.jokerAssignedValue,
                    otherSelectedSum = otherSum,
                    onSelectValue = { value ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetJokerValue(value)
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Compact Bottom Control Dock
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(20.dp),
                color = FeltSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, FeltBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .aspectRatio(0.72f)
                            .onGloballyPositioned { coords ->
                                dragOriginInRoot = coords.boundsInRoot().center
                            }
                            .pointerInput(state.phase, state.drawPile.size) {
                                if (state.phase == GamePhase.AWAITING_REPLACEMENT && state.drawPile.isNotEmpty()) {
                                    detectDragGestures(
                                        onDragStart = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            isDraggingDrawCard = true
                                            dragOffset = Offset.Zero
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffset += dragAmount
                                        },
                                        onDragEnd = {
                                            val target = slotBounds.entries.firstOrNull { (idx, rect) ->
                                                idx in state.awaitingIndices && rect.contains(dragOriginInRoot + dragOffset)
                                            }?.key
                                            if (target != null) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onPlaceTopCardOnSlot(target)
                                            }
                                            isDraggingDrawCard = false
                                            dragOffset = Offset.Zero
                                        },
                                        onDragCancel = {
                                            isDraggingDrawCard = false
                                            dragOffset = Offset.Zero
                                        }
                                    )
                                }
                            }
                            .testTag("draw_pile_card")
                    ) {
                        if (state.drawPile.size > 1) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .offset(x = 3.dp, y = 3.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = CardBackNavy.copy(alpha = 0.75f),
                                border = BorderStroke(1.dp, FeltBorder)
                            ) {}
                        }
                        val drawBorder = if (state.phase == GamePhase.AWAITING_REPLACEMENT) GoldAccent else FeltBorder
                        FaceDownCardContent(
                            borderColor = drawBorder,
                            borderWidth = if (state.phase == GamePhase.AWAITING_REPLACEMENT) 2.5.dp else 1.5.dp,
                            isTargetable = state.phase == GamePhase.AWAITING_REPLACEMENT,
                            badgeText = "${state.drawPile.size}"
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val canConfirm = state.isSelectionValidCombo &&
                                (state.phase == GamePhase.PLAYING || state.phase == GamePhase.DEADLOCKED_WITH_JOKER)
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onConfirmCombo()
                                },
                                enabled = canConfirm,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("clear_combo_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canConfirm) MintValid else FeltSurfaceLight,
                                    contentColor = if (canConfirm) MintDark else MutedSage
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.clear_combo),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }

                            val canFlip = state.phase == GamePhase.PLAYING && state.faceDownIndices.isNotEmpty()
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onFlipNextCard()
                                },
                                enabled = canFlip,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("flip_card_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (canFlip) GoldAccent else FeltBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CreamText),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.flip_next),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val canUseJoker = state.jokersRemaining > 0 &&
                                state.phase != GamePhase.AWAITING_REPLACEMENT &&
                                state.phase != GamePhase.PLACING_JOKER
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onWatchAdForJoker()
                                },
                                enabled = canUseJoker,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("watch_ad_joker_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = JokerPurple,
                                    contentColor = JokerGold,
                                    disabledContainerColor = FeltMid,
                                    disabledContentColor = MutedSage.copy(alpha = 0.5f)
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Joker (${state.jokersRemaining})",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }

                            if (state.difficulty.hintsEnabled || state.isTutorial) {
                                OutlinedButton(
                                    onClick = onRequestHint,
                                    enabled = state.phase == GamePhase.PLAYING,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("hint_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MintValid.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MintValid),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Icon(Icons.Rounded.Lightbulb, contentDescription = "Hint", modifier = Modifier.size(18.dp))
                                }
                            } else if (state.selectedIndices.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onClearSelection,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("deselect_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, FeltBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CreamText),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Text(stringResource(R.string.clear_selection))
                                }
                            }

                            if (state.phase == GamePhase.DEADLOCKED_WITH_JOKER) {
                                TextButton(
                                    onClick = onGiveUp,
                                    modifier = Modifier.height(48.dp).testTag("give_up_button")
                                ) {
                                    Text("End", color = CoralAlert)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating dragged facedown card visual overlay
        if (isDraggingDrawCard) {
            Box(
                modifier = Modifier
                    .zIndex(10f)
                    .offset {
                        IntOffset(
                            x = (dragOriginInRoot.x + dragOffset.x - 42.dp.toPx()).roundToInt(),
                            y = (dragOriginInRoot.y + dragOffset.y - 58.dp.toPx()).roundToInt()
                        )
                    }
                    .size(width = 84.dp, height = 116.dp)
            ) {
                FaceDownCardContent(
                    borderColor = GoldAccent,
                    borderWidth = 2.5.dp,
                    isTargetable = true
                )
            }
        }

        if (state.phase == GamePhase.WON || state.phase == GamePhase.LOST) {
            GameResultDialog(
                isWin = state.phase == GamePhase.WON,
                isTutorial = state.isTutorial,
                movesCount = state.movesCount,
                jokersUsed = state.jokersUsed,
                onPlayAgain = onReplay,
                onStartStandardGame = onStartStandardGame,
                onBackToMenu = onBackToMenu
            )
        }
    }
}

@Composable
private fun StatusBanner(
    state: CricketGameState,
    onCancelJokerPlacement: () -> Unit
) {
    val tutorialMsg = state.tutorialCoachMessage
    val message = when {
        tutorialMsg != null -> tutorialMsg
        state.phase == GamePhase.AWAITING_REPLACEMENT ->
            stringResource(R.string.drag_prompt, state.awaitingIndices.size)
        state.phase == GamePhase.PLACING_JOKER ->
            stringResource(R.string.joker_placing_banner)
        state.phase == GamePhase.DEADLOCKED_WITH_JOKER ->
            "No moves on board — watch an ad for a Joker or tap End."
        else -> when {
            state.isSelectedRoyalTriple -> "J + Q + K Royal Triple ready!"
            state.selectedIndices.isNotEmpty() -> {
                val suffix = if (state.isSelectionValidCombo) " ✓ Ready!" else " / 11"
                "Selected sum: ${state.selectedSum}$suffix"
            }
            state.statusMessage != null -> state.statusMessage
            else -> "Select cards totaling 11 (or J+Q+K), or flip a card."
        }
    }

    val bannerColor = when {
        state.phase == GamePhase.PLACING_JOKER -> JokerPurple
        state.isTutorial -> MintValid.copy(alpha = 0.16f)
        state.phase == GamePhase.AWAITING_REPLACEMENT -> GoldAccent.copy(alpha = 0.18f)
        state.phase == GamePhase.DEADLOCKED_WITH_JOKER -> CoralAlert.copy(alpha = 0.2f)
        state.isSelectionValidCombo -> MintValid.copy(alpha = 0.2f)
        else -> FeltSurface
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = bannerColor,
        border = BorderStroke(1.dp, if (state.isTutorial) MintValid.copy(alpha = 0.7f) else FeltBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (state.isTutorial) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    tint = MintValid,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = CreamText,
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f)
            )
            if (state.phase == GamePhase.PLACING_JOKER) {
                TextButton(onClick = onCancelJokerPlacement) {
                    Text(stringResource(R.string.cancel), color = JokerGold)
                }
            }
        }
    }
}
