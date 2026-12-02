package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CricketColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = GoldDark,
    primaryContainer = FeltSurfaceLight,
    onPrimaryContainer = CreamText,
    secondary = MintValid,
    onSecondary = MintDark,
    secondaryContainer = FeltSurface,
    onSecondaryContainer = CreamText,
    tertiary = JokerGold,
    background = FeltDeep,
    onBackground = CreamText,
    surface = FeltMid,
    onSurface = CreamText,
    surfaceVariant = FeltSurface,
    onSurfaceVariant = MutedSage,
    outline = FeltBorder,
    error = CoralAlert,
    onError = SuitBlack
)

@Composable
fun CricketTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CricketColorScheme,
        typography = CricketTypography,
        content = content
    )
}
