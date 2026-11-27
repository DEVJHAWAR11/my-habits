package com.devjhawar.myhabits.data

import android.content.Context
import android.util.Log
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class Habit(
    val id: String,
    val name: String,
    val iconKey: String,
    val checkedDates: Set<String> = emptySet(),
)

class HabitRepository private constructor(context: Context) {
    private val preferences = context.getSharedPreferences("my_habits", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(loadHabits())
    val habits: StateFlow<List<Habit>> = state.asStateFlow()

    fun addHabit(name: String, iconKey: String): Boolean {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return false
        val habit = Habit(UUID.randomUUID().toString(), trimmedName, iconKey)
        return updateHabits { it + habit }
    }

    fun deleteHabit(id: String): Boolean = updateHabits { habits ->
        habits.filterNot { it.id == id }
    }

    fun toggleDate(id: String, date: LocalDate): Boolean {
        val isoDate = date.toString()
        return updateHabits { habits ->
            habits.map { habit ->
                if (habit.id != id) return@map habit
                val dates = habit.checkedDates
                habit.copy(checkedDates = if (isoDate in dates) dates - isoDate else dates + isoDate)
            }
        }
    }

    @Synchronized
    private fun updateHabits(transform: (List<Habit>) -> List<Habit>): Boolean {
        val current = state.value
        val updated = transform(current)
        if (updated == current) return false
        saveHabits(updated)
        state.value = updated
        return true
    }

    private fun loadHabits(): List<Habit> {
        val saved = preferences.getString(HABITS_KEY, null)
        if (saved == null) {
            return listOf(
                Habit("read", "Read", "book"),
                Habit("walk", "Walk", "walk"),
                Habit("stretch", "Stretch", "stretch"),
            ).also(::saveHabits)
        }

        return try {
            val array = JSONArray(saved)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                val dates = item.getJSONArray("checkedDates")
                Habit(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    iconKey = item.getString("iconKey"),
                    checkedDates = buildSet {
                        for (dateIndex in 0 until dates.length()) add(dates.getString(dateIndex))
                    },
                )
            }
        } catch (exception: JSONException) {
            Log.e("HabitRepository", "Could not read saved habits", exception)
            emptyList()
        }
    }

    private fun saveHabits(habits: List<Habit>) {
        val array = JSONArray()
        habits.forEach { habit ->
            array.put(
                JSONObject()
                    .put("id", habit.id)
                    .put("name", habit.name)
                    .put("iconKey", habit.iconKey)
                    .put("checkedDates", JSONArray(habit.checkedDates.sorted())),
            )
        }
        preferences.edit().putString(HABITS_KEY, array.toString()).apply()
    }

    companion object {
        private const val HABITS_KEY = "habits"

        @Volatile
        private var instance: HabitRepository? = null

        fun getInstance(context: Context): HabitRepository = instance ?: synchronized(this) {
            instance ?: HabitRepository(context.applicationContext).also { instance = it }
        }
    }
}
