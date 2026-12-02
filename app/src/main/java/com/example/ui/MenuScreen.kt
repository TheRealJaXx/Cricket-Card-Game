package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CricketStats
import com.example.game.Difficulty
import com.example.ui.theme.CreamText
import com.example.ui.theme.FeltBorder
import com.example.ui.theme.FeltDeep
import com.example.ui.theme.FeltMid
import com.example.ui.theme.FeltSurface
import com.example.ui.theme.FeltSurfaceLight
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.MintDark
import com.example.ui.theme.MintValid
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSage

@Composable
fun MenuScreen(
    stats: CricketStats,
    onSelectDifficulty: (Difficulty) -> Unit,
    onPlayClick: () -> Unit,
    onStartTutorial: () -> Unit,
    onShowRules: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(FeltMid, FeltDeep)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 540.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Emblem + Title
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FeltSurface,
                border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.65f)),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Style,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "3×3 ELEVEN SOLITAIRE",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge,
                color = CreamText
            )
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MutedSage
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Local Stats Strip with Best Streak
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = FeltSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, FeltBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatBadge(
                        label = stringResource(R.string.games_won_label),
                        value = "${stats.gamesWon}"
                    )
                    StatBadge(
                        label = stringResource(R.string.games_played_label),
                        value = "${stats.gamesPlayed}"
                    )
                    val winRate = if (stats.gamesPlayed > 0) {
                        "${(stats.gamesWon * 100) / stats.gamesPlayed}%"
                    } else {
                        "—"
                    }
                    StatBadge(label = "Win Rate", value = winRate)
                    StatBadge(label = "Best Streak", value = "${stats.bestStreak}")
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Interactive Tutorial Banner Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onStartTutorial)
                    .testTag("tutorial_button"),
                shape = RoundedCornerShape(16.dp),
                color = if (!stats.tutorialCompleted) MintValid.copy(alpha = 0.16f) else FeltSurface.copy(alpha = 0.7f),
                border = BorderStroke(
                    width = if (!stats.tutorialCompleted) 1.5.dp else 1.dp,
                    color = if (!stats.tutorialCompleted) MintValid else FeltBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = if (!stats.tutorialCompleted) MintValid else GoldAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Interactive Tutorial",
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamText
                            )
                            Text(
                                text = "Guided 1-minute hand covering 11-sums, blind drops & J+Q+K",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSage
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (!stats.tutorialCompleted) MintValid else FeltSurfaceLight
                    ) {
                        Text(
                            text = if (stats.tutorialCompleted) "REPLAY" else "START",
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!stats.tutorialCompleted) MintDark else CreamText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Difficulty Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = stringResource(R.string.difficulty_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldAccent
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Difficulty.entries.forEach { difficulty ->
                    val selected = stats.difficulty == difficulty
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectDifficulty(difficulty) }
                            .testTag("difficulty_${difficulty.name.lowercase()}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) FeltSurfaceLight else FeltSurface.copy(alpha = 0.65f),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) GoldAccent else FeltBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = difficulty.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) GoldAccent else CreamText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = difficulty.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSage
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected difficulty",
                                    tint = GoldAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onPlayClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("deal_new_hand_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldAccent,
                    contentColor = GoldDark
                ),
                contentPadding = PaddingValues(horizontal = 24.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.play_game),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onShowRules,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("how_to_play_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, FeltBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CreamText)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.how_to_play))
            }
        }
    }
}
