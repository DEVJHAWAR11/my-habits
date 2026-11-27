package com.devjhawar.myhabits.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.devjhawar.myhabits.BuildConfig
import com.devjhawar.myhabits.R
import com.devjhawar.myhabits.UpdateStatus
import com.devjhawar.myhabits.data.ThemeChoice
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun SettingsScreen(
    theme: ThemeChoice,
    reminderEnabled: Boolean,
    reminderTime: LocalTime,
    updateStatus: UpdateStatus,
    onBack: () -> Unit,
    onThemeChange: (ThemeChoice) -> Unit,
    onReminderChange: (Boolean) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onAbout: () -> Unit,
) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val timeFormatter = DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a")
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Text(
                    text = stringResource(R.string.settings),
                    modifier = Modifier.padding(start = 4.dp),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HabitPanel {
                    val reminderLabel = stringResource(R.string.daily_reminder)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(reminderLabel, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = onReminderChange,
                            modifier = Modifier.semantics { contentDescription = reminderLabel },
                        )
                    }
                    TextButton(onClick = { showTimePicker = true }) {
                        Text(stringResource(R.string.reminder_time, reminderTime.format(timeFormatter)))
                    }
                }
                HabitPanel {
                    Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleMedium)
                    Column(Modifier.selectableGroup()) {
                        for (choice in ThemeChoice.entries) {
                            val label = when (choice) {
                                ThemeChoice.System -> R.string.theme_system
                                ThemeChoice.Light -> R.string.theme_light
                                ThemeChoice.Dark -> R.string.theme_dark
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .selectable(theme == choice, role = Role.RadioButton) { onThemeChange(choice) }
                                    .heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = theme == choice, onClick = null)
                                Text(stringResource(label), modifier = Modifier.padding(start = 12.dp))
                            }
                        }
                    }
                }
                HabitPanel {
                    Text(stringResource(R.string.backup_restore), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onExport) { Text(stringResource(R.string.export_backup)) }
                    TextButton(onClick = onImport) { Text(stringResource(R.string.import_backup)) }
                }
                HabitPanel {
                    Text(
                        stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = onCheckForUpdates, enabled = !updateStatus.checking) {
                        Text(stringResource(R.string.check_for_updates))
                    }
                    val release = updateStatus.release
                    val result = when {
                        updateStatus.checking -> stringResource(R.string.checking_for_updates)
                        release != null -> stringResource(R.string.update_available, release.tag)
                        updateStatus.checked -> stringResource(R.string.up_to_date)
                        else -> null
                    }
                    if (result != null) {
                        Text(result, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onAbout) { Text(stringResource(R.string.about)) }
                }
            }
        }
    }

    if (showTimePicker) {
        ReminderTimeDialog(
            time = reminderTime,
            is24Hour = is24Hour,
            onDismiss = { showTimePicker = false },
            onSave = {
                onTimeChange(it)
                showTimePicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    time: LocalTime,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onSave: (LocalTime) -> Unit,
) {
    val state = rememberTimePickerState(time.hour, time.minute, is24Hour)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(12.dp).widthIn(max = 360.dp).fillMaxWidth(),
            shape = HabitCardShape,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.choose_reminder_time), style = MaterialTheme.typography.titleMedium)
                TimePicker(state = state)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    TextButton(onClick = { onSave(LocalTime.of(state.hour, state.minute)) }) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    }
}
