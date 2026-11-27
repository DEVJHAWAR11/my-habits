package com.devjhawar.myhabits.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

internal enum class HabitIcon(val key: String, val label: String, val image: ImageVector) {
    Book("book", "Book", Icons.Default.MenuBook),
    Walk("walk", "Walking", Icons.Default.DirectionsWalk),
    Stretch("stretch", "Stretching", Icons.Default.SelfImprovement),
    Fitness("fitness", "Fitness", Icons.Default.FitnessCenter),
    Water("water", "Water", Icons.Default.WaterDrop),
    Sleep("sleep", "Sleep", Icons.Default.Bedtime),
    Code("code", "Code", Icons.Default.Code),
    Music("music", "Music", Icons.Default.MusicNote);

    companion object {
        fun fromKey(key: String): HabitIcon = entries.firstOrNull { it.key == key } ?: Book
    }
}
