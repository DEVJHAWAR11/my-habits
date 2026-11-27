package com.devjhawar.myhabits.data

import android.content.Context
import java.time.LocalTime

internal enum class ThemeChoice { System, Light, Dark }

internal class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    var theme: ThemeChoice
        get() = ThemeChoice.entries.firstOrNull { it.name == preferences.getString("theme", null) }
            ?: ThemeChoice.System
        set(value) { preferences.edit().putString("theme", value.name).apply() }

    var reminderEnabled: Boolean
        get() = preferences.getBoolean("reminder_enabled", false)
        set(value) { preferences.edit().putBoolean("reminder_enabled", value).apply() }

    var reminderTime: LocalTime
        get() = LocalTime.ofSecondOfDay(preferences.getInt("reminder_minutes", 21 * 60).toLong() * 60)
        set(value) { preferences.edit().putInt("reminder_minutes", value.hour * 60 + value.minute).apply() }

    var reminderSchedule: String?
        get() = preferences.getString("reminder_schedule", null)
        set(value) { preferences.edit().putString("reminder_schedule", value).apply() }

    var lastReminderDate: String?
        get() = preferences.getString("last_reminder_date", null)
        set(value) { preferences.edit().putString("last_reminder_date", value).apply() }
}
