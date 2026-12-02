package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.CardTextures
import com.example.game.GridSlot
import com.example.game.PlayingCard
import com.example.ui.theme.CardBackAccent
import com.example.ui.theme.CardBackNavy
import com.example.ui.theme.CreamText
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.FeltBorder
import com.example.ui.theme.FeltMid
import com.example.ui.theme.FeltSurface
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.JokerGold
import com.example.ui.theme.JokerPurple
import com.example.ui.theme.MintValid
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSage
import kotlin.math.abs

@Composable
fun PlayingCardSlot(
    slot: GridSlot,
    isSelected: Boolean,
    isHinted: Boolean,
    isDragHovered: Boolean,
    isPlacingJokerMode: Boolean,
    assignedJokerValue: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density

    // Track 3D flip rotation: 0f = facedown, 180f = faceup.
    // Also triggers a fresh 0f -> 180f flip whenever a new blind-placed card lands on this slot.
    var previousCardId by remember { mutableStateOf(slot.card.id) }
    var previousFaceUp by remember { mutableStateOf(slot.isFaceUp) }
    val flipRotation = remember { Animatable(if (slot.isFaceUp) 180f else 0f) }

    LaunchedEffect(slot.isFaceUp, slot.card.id) {
        val cardReplacedWhileFaceUp = slot.isFaceUp && slot.card.id != previousCardId
        if (cardReplacedWhileFaceUp) {
            // Newly dropped card from draw pile starts facedown and flips open!
            flipRotation.snapTo(0f)
            flipRotation.animateTo(
                targetValue = 180f,
                animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
            )
        } else if (slot.isFaceUp != previousFaceUp) {
            flipRotation.animateTo(
                targetValue = if (slot.isFaceUp) 180f else 0f,
                animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing)
            )
        } else {
            flipRotation.snapTo(if (slot.isFaceUp) 180f else 0f)
        }
        previousCardId = slot.card.id
        previousFaceUp = slot.isFaceUp
    }

    val rotation = flipRotation.value
    // Lift scale subtly at the 90-degree midpoint so the flip looks physical off the felt
    val flipLiftScale = 1f + 0.09f * (1f - abs(rotation - 90f) / 90f)

    val selectionScale by animateFloatAsState(
        targetValue = when {
            isDragHovered -> 1.06f
            isSelected -> 1.04f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.7f),
        label = "card_scale"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isDragHovered -> MintValid
            slot.awaitingCover -> GoldAccent
            isSelected -> GoldAccent
            isHinted -> MintValid
            isPlacingJokerMode -> JokerGold
            else -> Color.White.copy(alpha = 0.2f)
        },
        label = "card_border"
    )

    val borderWidth = when {
        isDragHovered || slot.awaitingCover || isSelected || isHinted -> 3.dp
        isPlacingJokerMode -> 2.dp
        else -> 1.dp
    }

    val showFront = rotation >= 90f

    Box(
        modifier = modifier
            .aspectRatio(0.72f)
            .scale(selectionScale * flipLiftScale)
            .graphicsLayer {
                rotationY = if (showFront) rotation - 180f else rotation
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("grid_card_${slot.index}")
    ) {
        if (!showFront) {
            FaceDownCardContent(
                borderColor = borderColor,
                borderWidth = borderWidth,
                isTargetable = isPlacingJokerMode
            )
        } else {
            FaceUpCardContent(
                card = slot.card,
                isSelected = isSelected,
                isAwaitingCover = slot.awaitingCover,
                isDragHovered = isDragHovered,
                borderColor = borderColor,
                borderWidth = borderWidth,
                assignedJokerValue = if (isSelected && slot.card.isJoker) assignedJokerValue else null
            )
        }
    }
}

@Composable
fun FaceDownCardContent(
    borderColor: Color,
    borderWidth: androidx.compose.ui.unit.Dp,
    isTargetable: Boolean = false,
    badgeText: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = 4.dp,
        color = CardBackNavy
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(CardBackNavy, CardBackAccent, CardBackNavy)
                    )
                )
                .padding(6.dp)
                .border(
                    width = 1.dp,
                    color = GoldAccent.copy(alpha = if (isTargetable) 0.85f else 0.42f),
                    shape = RoundedCornerShape(9.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "✦",
                    color = GoldAccent.copy(alpha = 0.8f),
                    fontSize = 18.sp
                )
                if (badgeText != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = CreamText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FaceUpCardContent(
    card: PlayingCard,
    isSelected: Boolean,
    isAwaitingCover: Boolean,
    isDragHovered: Boolean,
    borderColor: Color,
    borderWidth: androidx.compose.ui.unit.Dp,
    assignedJokerValue: Int?
) {
    val visual = CardTextures.get(card)
    val bgColor = if (isAwaitingCover) {
        visual.backgroundColor.copy(alpha = 0.42f)
    } else {
        visual.backgroundColor
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (isSelected) 10.dp else 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(7.dp)
        ) {
            if (card.isJoker) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Joker card",
                        tint = JokerGold,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (assignedJokerValue != null) "$assignedJokerValue" else "JOKER",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (assignedJokerValue != null) 22.sp else 12.sp,
                        color = JokerGold
                    )
                    Text(
                        text = "1–11",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = CreamText.copy(alpha = 0.8f)
                    )
                }
            } else {
                // Top-left corner
                Column(
                    modifier = Modifier.align(Alignment.TopStart),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = visual.rankLabel,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        lineHeight = 17.sp,
                        color = visual.accentColor
                    )
                    Text(
                        text = visual.suitSymbol,
                        fontSize = 12.sp,
                        lineHeight = 13.sp,
                        color = visual.accentColor
                    )
                }

                // Center pip
                Text(
                    text = visual.suitSymbol,
                    fontSize = 30.sp,
                    color = visual.accentColor.copy(alpha = if (isAwaitingCover) 0.35f else 0.92f),
                    modifier = Modifier.align(Alignment.Center)
                )

                // Bottom-right corner
                Text(
                    text = visual.rankLabel,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = visual.accentColor.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }

            if (isAwaitingCover) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            color = if (isDragHovered) MintValid.copy(alpha = 0.32f) else GoldAccent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = if (isDragHovered) MintValid else GoldAccent,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = "Drop target",
                                tint = GoldDark,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "DROP",
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JokerValuePickerCard(
    currentValue: Int?,
    otherSelectedSum: Int,
    onSelectValue: (Int) -> Unit
) {
    val recommendedValue = (11 - otherSelectedSum).takeIf { it in 1..11 }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("joker_value_picker"),
        shape = RoundedCornerShape(16.dp),
        color = JokerPurple.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, JokerGold.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(R.string.choose_joker_value),
                style = MaterialTheme.typography.titleMedium,
                color = JokerGold
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (value in 1..11) {
                    val isSelected = currentValue == value
                    val isRecommended = recommendedValue == value
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectValue(value) },
                        label = {
                            Text(
                                text = if (isRecommended) "$value ★" else "$value",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = FeltMid,
                            labelColor = CreamText,
                            selectedContainerColor = GoldAccent,
                            selectedLabelColor = GoldDark
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = if (isRecommended) MintValid else FeltBorder
                        ),
                        modifier = Modifier.testTag("joker_value_$value")
                    )
                }
            }
        }
    }
}

@Composable
fun GameResultDialog(
    isWin: Boolean,
    isTutorial: Boolean,
    movesCount: Int,
    jokersUsed: Int,
    onPlayAgain: () -> Unit,
    onStartStandardGame: () -> Unit,
    onBackToMenu: () -> Unit
) {
    val titleText = when {
        isTutorial && isWin -> "Tutorial Complete!"
        isWin -> stringResource(R.string.win_title)
        else -> stringResource(R.string.loss_title)
    }
    val subtitleText = when {
        isTutorial && isWin -> "You mastered 11-sums, blind drops, flipping, and Royal Triples. Ready for a full 52-card hand?"
        isWin -> stringResource(R.string.win_subtitle)
        else -> stringResource(R.string.loss_subtitle)
    }

    AlertDialog(
        onDismissRequest = {},
        containerColor = FeltSurface,
        titleContentColor = CreamText,
        textContentColor = MutedSage,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (isWin) MintValid.copy(alpha = 0.2f) else GoldAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isWin) "🏆" else "🃏",
                        fontSize = 28.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FeltMid,
                    border = BorderStroke(1.dp, FeltBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatBadge(label = "Moves", value = "$movesCount")
                        StatBadge(label = "Jokers", value = "$jokersUsed")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = if (isTutorial && isWin) onStartStandardGame else onPlayAgain,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = GoldDark),
                modifier = Modifier.testTag("play_again_button")
            ) {
                Text(if (isTutorial && isWin) "Deal Full Game" else stringResource(R.string.play_again))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onBackToMenu,
                modifier = Modifier.testTag("result_menu_button")
            ) {
                Text(stringResource(R.string.back_to_menu), color = CreamText)
            }
        }
    )
}

@Composable
fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = GoldAccent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSage
        )
    }
}

@Composable
fun RulesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FeltSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("How to Play Cricket", style = MaterialTheme.typography.titleLarge, color = CreamText)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close rules", tint = CreamText)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RuleLine("1. Deck & Values", "Standard 52-card deck. A = 1, 2–9 = face value, 10/J/Q/K = 10.")
                RuleLine("2. Find 11 or J+Q+K", "Tap 2 or more face-up cards summing to 11, or tap Jack + Queen + King together.")
                RuleLine("3. Blind Placement", "Clear a combo, then drag the facedown top card from the Draw Pile onto each highlighted slot. It flips open on drop.")
                RuleLine("4. Flip When Stuck", "Tap any facedown card or Flip Card to flip the next grid card.")
                RuleLine("5. Win & Loss", "Win by emptying the draw pile. Lose if no combo equals 11 and no facedown cards remain.")
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = GoldDark)
            ) {
                Text("Got It")
            }
        }
    )
}

@Composable
private fun RuleLine(title: String, body: String) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge, color = GoldAccent)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = CreamText.copy(alpha = 0.9f))
    }
}
