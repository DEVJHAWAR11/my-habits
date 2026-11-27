package com.devjhawar.myhabits

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.devjhawar.myhabits.data.HabitRepository
import com.devjhawar.myhabits.ui.DashboardScreen
import com.devjhawar.myhabits.ui.HabitTheme
import com.devjhawar.myhabits.ui.HistoryScreen
import com.devjhawar.myhabits.widget.requestWidgetUpdate
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)

        val repository = HabitRepository.getInstance(applicationContext)
        setContent {
            HabitTheme {
                MyHabitsApp(repository) { requestWidgetUpdate(applicationContext) }
            }
        }
    }
}

@Composable
private fun MyHabitsApp(repository: HabitRepository, onHabitsChanged: () -> Unit) {
    val habits by repository.habits.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { today = LocalDate.now() }

    Scaffold { padding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            composable("dashboard") {
                DashboardScreen(
                    habits = habits,
                    today = today,
                    onOpenHabit = { id -> navController.navigate("history/$id") },
                    onAddHabit = { name, iconKey ->
                        if (repository.addHabit(name, iconKey)) onHabitsChanged()
                    },
                )
            }
            composable(
                route = "history/{habitId}",
                arguments = listOf(navArgument("habitId") { type = NavType.StringType }),
            ) { entry ->
                val habit = habits.firstOrNull { it.id == entry.arguments?.getString("habitId") }
                if (habit == null) {
                    Box(Modifier.fillMaxSize())
                    LaunchedEffect(entry) {
                        if (navController.currentBackStackEntry == entry) navController.popBackStack()
                    }
                } else {
                    HistoryScreen(
                        habit = habit,
                        today = today,
                        onBack = { navController.popBackStack() },
                        onDelete = {
                            navController.popBackStack()
                            if (repository.deleteHabit(habit.id)) onHabitsChanged()
                        },
                        onToggle = { date ->
                            if (!date.isAfter(LocalDate.now()) && repository.toggleDate(habit.id, date)) {
                                onHabitsChanged()
                            }
                        },
                    )
                }
            }
        }
    }
}
