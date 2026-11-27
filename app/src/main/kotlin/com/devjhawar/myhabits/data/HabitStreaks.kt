package com.devjhawar.myhabits.data

import java.time.LocalDate

internal fun Habit.currentStreak(today: LocalDate): Int {
    // A streak stays active through today until the user misses a full day.
    var date = if (today.toString() in checkedDates) today else today.minusDays(1)
    var days = 0
    while (date.toString() in checkedDates) {
        days++
        if (date == LocalDate.MIN) break
        date = date.minusDays(1)
    }
    return days
}

internal fun Habit.bestStreak(today: LocalDate): Int {
    var previous: LocalDate? = null
    var consecutive = 0
    var best = 0
    val dates = checkedDates.map(LocalDate::parse).filter { !it.isAfter(today) }.sorted()
    for (date in dates) {
        consecutive = if (previous?.plusDays(1) == date) consecutive + 1 else 1
        best = maxOf(best, consecutive)
        previous = date
    }
    return best
}
