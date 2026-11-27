package com.devjhawar.myhabits.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal val CheckedGreen = Color(0xFF2E7D32)
internal val UncheckedGray = Color(0xFFE6E6E6)
internal val FillerGray = Color(0xFFF3F2F0)
internal val HabitCardShape = RoundedCornerShape(16.dp)
internal val HabitCardBorder = BorderStroke(1.dp, Color(0xFFE7E3DF))

internal val HabitColors = lightColorScheme(
    primary = Color(0xFF2E6B30),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4F1E3),
    onPrimaryContainer = Color(0xFF1B4C1E),
    background = Color(0xFFF7F5F2),
    onBackground = Color(0xFF1F1F1F),
    surface = Color.White,
    onSurface = Color(0xFF1F1F1F),
    onSurfaceVariant = Color(0xFF646464),
    outline = Color(0xFF797773),
    outlineVariant = Color(0xFFE7E3DF),
    surfaceContainerHigh = Color.White,
)

@Composable
internal fun HabitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = HabitColors, content = content)
}

@Composable
internal fun HabitPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = HabitCardShape,
        border = HabitCardBorder,
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}
