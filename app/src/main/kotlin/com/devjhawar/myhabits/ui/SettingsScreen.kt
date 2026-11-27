package com.devjhawar.myhabits.ui

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.devjhawar.myhabits.BuildConfig
import com.devjhawar.myhabits.ProjectUrl
import com.devjhawar.myhabits.R
import com.devjhawar.myhabits.UpdateStatus
import com.devjhawar.myhabits.data.ThemeChoice
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val ReminderTimeFormat = DateTimeFormatter.ofPattern("HH:mm")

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
    onDownload: (String) -> Unit,
    onAbout: () -> Unit,
) {
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    val reminderLabel = stringResource(R.string.daily_reminder)

    Column(
        Modifier.fillMaxSize().background(Ink).navigationBarsPadding().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BlueHero(
            stringResource(R.string.settings),
            onBack,
            Modifier.clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)),
        )
        Column(
            Modifier.widthIn(max = ContentWidth).fillMaxWidth()
                .padding(start = 17.dp, end = 17.dp, top = 15.dp, bottom = 12.dp),
        ) {
            SettingsHeading(R.drawable.ic_alarm, R.string.daily_reminder) {
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = onReminderChange,
                    modifier = Modifier.semantics { contentDescription = reminderLabel },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Ink,
                        checkedTrackColor = Lime,
                        checkedBorderColor = Lime,
                        uncheckedThumbColor = Cream,
                        uncheckedTrackColor = Ink,
                        uncheckedBorderColor = Cream,
                    ),
                )
            }
            SettingsOutlineButton(
                text = reminderTime.format(ReminderTimeFormat),
                icon = R.drawable.ic_chevron_down,
                onClick = { showTimePicker = true },
                modifier = Modifier.padding(start = 58.dp),
                iconAfterText = true,
            )
            SettingsRule()

            SettingsHeading(R.drawable.ic_theme, R.string.theme)
            DayformSegments(
                choices = ThemeChoice.entries,
                selected = theme,
                ink = Cream,
                selectedFill = Lime,
                selectedInk = Ink,
                onSelect = onThemeChange,
                modifier = Modifier.padding(start = 58.dp, top = 4.dp),
                minHeight = 39.dp,
                separate = true,
            ) { choice, color ->
                val label = when (choice) {
                    ThemeChoice.System -> R.string.theme_system
                    ThemeChoice.Light -> R.string.theme_light
                    ThemeChoice.Dark -> R.string.theme_dark
                }
                Text(stringResource(label), color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            SettingsRule()

            SettingsHeading(R.drawable.ic_backup, R.string.backup_restore)
            Row(
                Modifier.fillMaxWidth().padding(start = 7.dp, top = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsOutlineButton(
                    stringResource(R.string.export_backup),
                    R.drawable.ic_upload,
                    onExport,
                    Modifier.weight(1f),
                )
                SettingsOutlineButton(
                    stringResource(R.string.import_backup),
                    R.drawable.ic_download,
                    onImport,
                    Modifier.weight(1f),
                )
            }
            SettingsRule()

            SettingsHeading(R.drawable.ic_github, R.string.github_updates)
            val release = updateStatus.release
            val status = when {
                updateStatus.checking -> R.string.checking_for_updates
                release != null -> R.string.update_available
                updateStatus.checked -> R.string.up_to_date
                else -> R.string.check_for_updates
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(status),
                    Modifier.weight(1f).padding(start = 8.dp),
                    color = Cream,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                )
                DayformPill(
                    onClick = {
                        if (release == null) onCheckForUpdates()
                        else onDownload(release.downloadUrl ?: "$ProjectUrl/releases/latest")
                    },
                    fill = Lime,
                    ink = Ink,
                    modifier = Modifier.widthIn(min = if (release == null) 89.dp else 138.dp),
                    enabled = !updateStatus.checking,
                ) {
                    if (release != null) {
                        Icon(painterResource(R.drawable.ic_download), contentDescription = null, Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        stringResource(if (release == null) R.string.check else R.string.download),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onAbout) {
                    Text(stringResource(R.string.app_version, BuildConfig.VERSION_NAME), color = Cream, fontSize = 12.sp)
                }
                Spacer(Modifier.weight(1f))
                if (release != null) {
                    TextButton(onClick = onCheckForUpdates, enabled = !updateStatus.checking) {
                        Text(
                            stringResource(R.string.check_for_updates),
                            color = Cream.copy(alpha = if (updateStatus.checking) 0.5f else 1f),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        HabitTheme(dark = true) {
            ReminderTimeDialog(
                time = reminderTime,
                onDismiss = { showTimePicker = false },
                onSave = {
                    onTimeChange(it)
                    showTimePicker = false
                },
            )
        }
    }
}

@Composable
private fun SettingsHeading(icon: Int, title: Int, end: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 45.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(39.dp), tint = Cream)
        DisplayText(
            stringResource(title),
            29.sp,
            Cream,
            Modifier.weight(1f).padding(start = 18.dp),
            maxLines = 2,
        )
        end()
    }
}

@Composable
private fun SettingsRule() {
    DayformRule(Cream, Modifier.padding(top = 18.dp, bottom = 12.dp))
}

@Composable
private fun SettingsOutlineButton(
    text: String,
    icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconAfterText: Boolean = false,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, Cream),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Cream, containerColor = Color.Transparent),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
    ) {
        if (!iconAfterText) {
            Icon(painterResource(icon), contentDescription = null, Modifier.size(22.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text, fontSize = if (iconAfterText) 19.sp else 14.sp, fontWeight = FontWeight.SemiBold)
        if (iconAfterText) {
            Spacer(Modifier.width(13.dp))
            Icon(painterResource(icon), contentDescription = null, Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(time: LocalTime, onDismiss: () -> Unit, onSave: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(time.hour, time.minute, DateFormat.is24HourFormat(LocalContext.current))
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(12.dp).widthIn(max = 360.dp).fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DisplayText(stringResource(R.string.choose_reminder_time), 21.sp, Cream)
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
