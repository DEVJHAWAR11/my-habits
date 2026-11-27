package com.devjhawar.myhabits.data

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import android.util.Log
import java.io.IOException
import java.io.StringReader
import java.time.LocalDate
import java.time.format.DateTimeParseException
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

    fun editHabit(id: String, name: String, iconKey: String): Boolean {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return false
        return updateHabits { habits ->
            habits.map { habit ->
                if (habit.id == id) habit.copy(name = trimmedName, iconKey = iconKey) else habit
            }
        }
    }

    fun moveHabit(id: String, offset: Int): Boolean = updateHabits { habits ->
        val index = habits.indexOfFirst { it.id == id }
        val destination = index + offset
        if (index == -1 || destination !in habits.indices) {
            habits
        } else {
            habits.toMutableList().apply { add(destination, removeAt(index)) }
        }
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

    fun exportBackup(): String = encodeHabits(state.value)

    @Synchronized
    fun importBackup(json: String): Boolean {
        val content = json.removePrefix("\uFEFF")
        val restored = try {
            JsonReader(StringReader(content)).use { reader ->
                if (reader.peek() != JsonToken.BEGIN_ARRAY) return false
                reader.skipValue()
                if (reader.peek() != JsonToken.END_DOCUMENT) return false
            }
            decodeHabits(content)
        } catch (_: IOException) {
            return false
        } catch (_: JSONException) {
            return false
        } catch (_: DateTimeParseException) {
            return false
        }
        if (!preferences.edit().putString(HABITS_KEY, encodeHabits(restored)).commit()) {
            saveHabits(state.value)
            return false
        }
        state.value = restored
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
            decodeHabits(saved)
        } catch (exception: JSONException) {
            Log.e("HabitRepository", "Could not read saved habits", exception)
            emptyList()
        } catch (exception: DateTimeParseException) {
            Log.e("HabitRepository", "Could not read saved check-in dates", exception)
            emptyList()
        }
    }

    private fun saveHabits(habits: List<Habit>) {
        preferences.edit().putString(HABITS_KEY, encodeHabits(habits)).apply()
    }

    private fun decodeHabits(json: String): List<Habit> {
        val array = JSONArray(json)
        val ids = mutableSetOf<String>()
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            val id = item.requiredString("id")
            if (id == "null" || !ids.add(id)) throw JSONException("Invalid habit ID")
            val dates = item.getJSONArray("checkedDates")
            Habit(
                id = id,
                name = item.requiredString("name"),
                iconKey = item.requiredString("iconKey"),
                checkedDates = buildSet {
                    for (dateIndex in 0 until dates.length()) {
                        val date = dates.get(dateIndex) as? String ?: throw JSONException("Invalid check-in date")
                        add(LocalDate.parse(date).toString())
                    }
                },
            )
        }
    }

    private fun JSONObject.requiredString(key: String): String {
        return (get(key) as? String)?.takeIf { it.isNotBlank() }
            ?: throw JSONException("Invalid habit field: $key")
    }

    private fun encodeHabits(habits: List<Habit>): String {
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
        return array.toString()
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
