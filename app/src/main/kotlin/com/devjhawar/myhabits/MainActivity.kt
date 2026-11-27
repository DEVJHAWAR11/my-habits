package com.devjhawar.myhabits

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.devjhawar.myhabits.data.AppPreferences
import com.devjhawar.myhabits.data.HabitRepository
import com.devjhawar.myhabits.data.ThemeChoice
import com.devjhawar.myhabits.ui.DashboardScreen
import com.devjhawar.myhabits.ui.HabitEditorScreen
import com.devjhawar.myhabits.ui.HabitTheme
import com.devjhawar.myhabits.ui.HistoryScreen
import com.devjhawar.myhabits.ui.SettingsScreen
import com.devjhawar.myhabits.widget.ensureWidgetMidnightRefresh
import com.devjhawar.myhabits.widget.requestWidgetUpdate
import java.io.IOException
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val repository by lazy { HabitRepository.getInstance(applicationContext) }
    private val preferences by lazy { AppPreferences(applicationContext) }
    private val updateChecker by lazy { UpdateChecker(applicationContext) }
    private var theme by mutableStateOf(ThemeChoice.System)
    private var reminderEnabled by mutableStateOf(false)
    private var reminderTime by mutableStateOf(LocalTime.of(21, 0))
    private var today by mutableStateOf(LocalDate.now())

    private val clockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            refreshToday()
        }
    }

    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) updateReminderEnabled(true)
        else Toast.makeText(this, R.string.notification_permission_denied, Toast.LENGTH_SHORT).show()
    }

    private val createBackup = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) transferBackup(R.string.backup_exported, R.string.backup_export_failed) {
            val output = contentResolver.openOutputStream(uri) ?: return@transferBackup false
            output.bufferedWriter(Charsets.UTF_8).use { it.write(repository.exportBackup()) }
            true
        }
    }

    private val openBackup = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) transferBackup(R.string.backup_imported, R.string.backup_import_failed) {
            val input = contentResolver.openInputStream(uri) ?: return@transferBackup false
            val json = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            repository.importBackup(json).also { if (it) requestWidgetUpdate(applicationContext) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        theme = preferences.theme
        reminderEnabled = preferences.reminderEnabled
        reminderTime = preferences.reminderTime
        val systemDark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        val bars = if (theme == ThemeChoice.Dark || (theme == ThemeChoice.System && systemDark)) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        ensureReminderScheduled(applicationContext)
        ensureWidgetMidnightRefresh(applicationContext)
        requestWidgetUpdate(applicationContext)

        setContent {
            val systemDark = isSystemInDarkTheme()
            val dark = theme == ThemeChoice.Dark || (theme == ThemeChoice.System && systemDark)
            val updates by updateChecker.status.collectAsStateWithLifecycle()
            HabitTheme(dark = dark) {
                DayformApp(
                    repository = repository,
                    dark = dark,
                    today = today,
                    update = updates.banner,
                    onDownloadUpdate = ::openLink,
                    onDismissUpdate = updateChecker::dismiss,
                    onHabitsChanged = { requestWidgetUpdate(applicationContext) },
                    onSystemBarAppearance = { darkStatusIcons, darkNavigationIcons ->
                        insetsController.isAppearanceLightStatusBars = darkStatusIcons
                        insetsController.isAppearanceLightNavigationBars = darkNavigationIcons
                    },
                    settings = { onBack ->
                        SettingsScreen(
                            theme = theme,
                            reminderEnabled = reminderEnabled,
                            reminderTime = reminderTime,
                            updateStatus = updates,
                            onBack = onBack,
                            onThemeChange = {
                                preferences.theme = it
                                theme = it
                                requestWidgetUpdate(applicationContext)
                            },
                            onReminderChange = ::changeReminder,
                            onTimeChange = {
                                configureReminder(applicationContext, time = it)
                                reminderTime = it
                            },
                            onExport = { createBackup.launch("dayform-backup.json") },
                            onImport = {
                                openBackup.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                            },
                            onCheckForUpdates = { lifecycleScope.launch { updateChecker.check(force = true) } },
                            onDownload = ::openLink,
                            onAbout = { openLink(ProjectUrl) },
                        )
                    },
                )
            }
        }
        lifecycleScope.launch { updateChecker.check() }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(Intent.ACTION_DATE_CHANGED).apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(this, clockReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onResume() {
        super.onResume()
        refreshToday()
    }

    override fun onStop() {
        unregisterReceiver(clockReceiver)
        super.onStop()
    }

    private fun refreshToday() {
        val date = LocalDate.now()
        if (today == date) return
        today = date
        requestWidgetUpdate(applicationContext)
    }

    private fun changeReminder(enabled: Boolean) {
        if (enabled && Build.VERSION.SDK_INT >= 33 && !canPostNotifications(this)) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            updateReminderEnabled(enabled)
        }
    }

    private fun updateReminderEnabled(enabled: Boolean) {
        configureReminder(applicationContext, enabled = enabled)
        reminderEnabled = enabled
    }

    private fun openLink(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    private fun transferBackup(success: Int, failure: Int, transfer: () -> Boolean) {
        lifecycleScope.launch {
            val transferred = withContext(Dispatchers.IO) {
                try {
                    transfer()
                } catch (_: IOException) {
                    false
                } catch (_: SecurityException) {
                    false
                } catch (_: IllegalArgumentException) {
                    false
                }
            }
            Toast.makeText(this@MainActivity, if (transferred) success else failure, Toast.LENGTH_SHORT).show()
        }
    }
}

private const val DashboardRoute = "dashboard"
private const val SettingsRoute = "settings"
private const val NewHabitRoute = "habit/new"
private const val EditHabitRoute = "habit/{habitId}/edit"
private const val HabitDetailsRoute = "history/{habitId}"

@Composable
private fun DayformApp(
    repository: HabitRepository,
    dark: Boolean,
    today: LocalDate,
    update: ReleaseUpdate?,
    onDownloadUpdate: (String) -> Unit,
    onDismissUpdate: (String) -> Unit,
    onHabitsChanged: () -> Unit,
    onSystemBarAppearance: (Boolean, Boolean) -> Unit,
    settings: @Composable (() -> Unit) -> Unit,
) {
    val habits by repository.habits.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val currentDate by rememberUpdatedState(today)
    val currentUpdate by rememberUpdatedState(update)
    val currentSettings by rememberUpdatedState(settings)
    val route = entry?.destination?.route ?: DashboardRoute

    SideEffect {
        onSystemBarAppearance(!dark && route == DashboardRoute, !dark && route != SettingsRoute)
    }

    NavHost(
        navController = navController,
        startDestination = DashboardRoute,
        modifier = Modifier.fillMaxSize(),
    ) {
        composable(DashboardRoute) {
            DashboardScreen(
                habits = habits,
                today = currentDate,
                update = currentUpdate,
                onDownloadUpdate = onDownloadUpdate,
                onDismissUpdate = onDismissUpdate,
                onOpenSettings = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                onOpenHabit = { id -> navController.navigate("history/${Uri.encode(id)}") { launchSingleTop = true } },
                onAddHabit = { navController.navigate(NewHabitRoute) { launchSingleTop = true } },
                onEditHabit = { id -> navController.navigate("habit/${Uri.encode(id)}/edit") { launchSingleTop = true } },
                onDeleteHabit = { id ->
                    if (repository.deleteHabit(id)) onHabitsChanged()
                },
                onMoveHabit = { id, offset ->
                    if (repository.moveHabit(id, offset)) onHabitsChanged()
                },
                onToggleToday = { id ->
                    if (repository.toggleDate(id, LocalDate.now())) onHabitsChanged()
                },
            )
        }
        composable(SettingsRoute) {
            currentSettings { navController.popBackStack() }
        }
        composable(NewHabitRoute) { editor ->
            HabitEditorScreen(
                onBack = { navController.popBackStack() },
                onSave = { name, iconKey ->
                    if (navController.currentBackStackEntry == editor && repository.addHabit(name, iconKey)) {
                        onHabitsChanged()
                        navController.popBackStack()
                    }
                },
            )
        }
        composable(EditHabitRoute, arguments = listOf(navArgument("habitId") { type = NavType.StringType })) { editor ->
            val habit = habits.firstOrNull { it.id == editor.arguments?.getString("habitId") }
            if (habit == null) {
                MissingHabit(editor) {
                    if (navController.currentBackStackEntry == editor) navController.popBackStack()
                }
            } else {
                HabitEditorScreen(
                    habit = habit,
                    onBack = { navController.popBackStack() },
                    onSave = { name, iconKey ->
                        if (navController.currentBackStackEntry == editor) {
                            if (repository.editHabit(habit.id, name, iconKey)) onHabitsChanged()
                            navController.popBackStack()
                        }
                    },
                )
            }
        }
        composable(
            HabitDetailsRoute,
            arguments = listOf(navArgument("habitId") { type = NavType.StringType }),
        ) { details ->
            val habit = habits.firstOrNull { it.id == details.arguments?.getString("habitId") }
            if (habit == null) {
                MissingHabit(details) {
                    if (navController.currentBackStackEntry == details) navController.popBackStack()
                }
            } else {
                HistoryScreen(
                    habit = habit,
                    today = currentDate,
                    onBack = { navController.popBackStack() },
                    onEdit = {
                        navController.navigate("habit/${Uri.encode(habit.id)}/edit") { launchSingleTop = true }
                    },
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

@Composable
private fun MissingHabit(entry: NavBackStackEntry, onPop: () -> Unit) {
    Box(Modifier.fillMaxSize())
    LaunchedEffect(entry) { onPop() }
}
