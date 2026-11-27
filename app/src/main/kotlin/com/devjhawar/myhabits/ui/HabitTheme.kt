package com.devjhawar.myhabits.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.devjhawar.myhabits.R

internal val Cobalt = Color(0xFF1F3BAE)
internal val Lime = Color(0xFFE9F94C)
internal val Cream = Color(0xFFFBEFD9)
internal val Beige = Color(0xFFF1DFBE)
internal val Ink = Color(0xFF141414)
internal val Anton = FontFamily(Font(R.font.anton))
internal val LocalDayformDark = staticCompositionLocalOf { false }

private val DayformLight = lightColorScheme(
    primary = Cobalt,
    onPrimary = Cream,
    primaryContainer = Lime,
    onPrimaryContainer = Ink,
    background = Cream,
    onBackground = Ink,
    surface = Cream,
    onSurface = Ink,
    surfaceVariant = Beige,
    onSurfaceVariant = Ink,
    surfaceContainerHigh = Cream,
    outline = Ink,
)

private val DayformDark = darkColorScheme(
    primary = Lime,
    onPrimary = Ink,
    primaryContainer = Cobalt,
    onPrimaryContainer = Cream,
    background = Ink,
    onBackground = Cream,
    surface = Ink,
    onSurface = Cream,
    surfaceVariant = Color(0xFF36332C),
    onSurfaceVariant = Cream,
    surfaceContainerHigh = Color(0xFF242424),
    outline = Cream,
)

@Composable
internal fun HabitTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDayformDark provides dark) {
        MaterialTheme(colorScheme = if (dark) DayformDark else DayformLight, content = content)
    }
}
