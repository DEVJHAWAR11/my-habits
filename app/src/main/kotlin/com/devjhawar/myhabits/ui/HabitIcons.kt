package com.devjhawar.myhabits.ui

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.devjhawar.myhabits.R

internal enum class HabitIcon(val key: String, val label: Int, val drawable: Int) {
    Walk("walk", R.string.icon_walk, R.drawable.ic_habit_walk),
    Book("book", R.string.icon_book, R.drawable.ic_habit_book),
    Stretch("stretch", R.string.icon_stretch, R.drawable.ic_habit_stretch),
    Fitness("fitness", R.string.icon_fitness, R.drawable.ic_habit_fitness),
    Spa("spa", R.string.icon_spa, R.drawable.ic_habit_spa),
    Sleep("sleep", R.string.icon_sleep, R.drawable.ic_habit_sleep),
    Water("water", R.string.icon_water, R.drawable.ic_habit_water),
    Code("code", R.string.icon_code, R.drawable.ic_habit_code),
    Music("music", R.string.icon_music, R.drawable.ic_habit_music);

    companion object {
        fun fromKey(key: String): HabitIcon = entries.firstOrNull { it.key == key } ?: Book
    }
}

@Composable
internal fun HabitGlyph(icon: HabitIcon, tint: Color, modifier: Modifier = Modifier, contentDescription: String? = null) {
    Icon(painterResource(icon.drawable), contentDescription, modifier, tint)
}
