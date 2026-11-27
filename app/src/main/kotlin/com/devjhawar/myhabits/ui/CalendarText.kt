package com.devjhawar.myhabits.ui

import java.time.format.DateTimeFormatter
import java.util.Locale

internal val MonthAndYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
internal val FullDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.ENGLISH)
internal val SundayFirstLabels = listOf("S", "M", "T", "W", "T", "F", "S")
