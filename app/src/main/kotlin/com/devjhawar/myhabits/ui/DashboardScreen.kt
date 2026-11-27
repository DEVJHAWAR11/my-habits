package com.devjhawar.myhabits.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.devjhawar.myhabits.ReleaseUpdate
import com.devjhawar.myhabits.R
import com.devjhawar.myhabits.data.Habit
import com.devjhawar.myhabits.data.currentStreak
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun DashboardScreen(
    habits: List<Habit>,
    today: LocalDate,
    update: ReleaseUpdate?,
    onDownloadUpdate: (String) -> Unit,
    onDismissUpdate: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onAddHabit: (String, String) -> Unit,
    onEditHabit: (String, String, String) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onMoveHabit: (String, Int) -> Unit,
    onToggleToday: (String) -> Unit,
) {
    val currentMonth = YearMonth.from(today)
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editHabitId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteHabitId by rememberSaveable { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.habits_title),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = currentMonth.format(MonthAndYear),
                            modifier = Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                }
            }
            if (update != null) {
                item { UpdateBanner(update, onDownloadUpdate, onDismissUpdate) }
            }
            item {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(R.string.add_habit),
                        modifier = Modifier.padding(start = 8.dp),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
            itemsIndexed(habits, key = { _, habit -> habit.id }) { index, habit ->
                HabitListItem(
                    habit = habit,
                    today = today,
                    canMoveUp = index > 0,
                    canMoveDown = index < habits.lastIndex,
                    onClick = { onOpenHabit(habit.id) },
                    onToggleToday = { onToggleToday(habit.id) },
                    onMove = { offset -> onMoveHabit(habit.id, offset) },
                    onEdit = { editHabitId = habit.id },
                    onDelete = { deleteHabitId = habit.id },
                )
            }
            item {
                Box(Modifier.padding(top = 4.dp)) {
                    MonthSummary(habits, currentMonth)
                }
            }
        }
    }

    if (showAddDialog) {
        HabitEditorDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, iconKey ->
                onAddHabit(name, iconKey)
                showAddDialog = false
            },
        )
    }
    habits.firstOrNull { it.id == editHabitId }?.let { habit ->
        HabitEditorDialog(
            habit = habit,
            onDismiss = { editHabitId = null },
            onSave = { name, iconKey ->
                onEditHabit(habit.id, name, iconKey)
                editHabitId = null
            },
        )
    }
    habits.firstOrNull { it.id == deleteHabitId }?.let { habit ->
        DeleteHabitDialog(
            habitName = habit.name,
            onDismiss = { deleteHabitId = null },
            onDelete = {
                onDeleteHabit(habit.id)
                deleteHabitId = null
            },
        )
    }
}

@Composable
private fun UpdateBanner(update: ReleaseUpdate, onDownload: (String) -> Unit, onDismiss: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = HabitCardShape,
        color = CheckedGreen,
        contentColor = Color.White,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.update_available, update.tag),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            update.downloadUrl?.let { url ->
                TextButton(onClick = { onDownload(url) }) {
                    Text(stringResource(R.string.download), color = Color.White)
                }
            }
            IconButton(onClick = { onDismiss(update.tag) }) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.dismiss_update))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitListItem(
    habit: Habit,
    today: LocalDate,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onToggleToday: () -> Unit,
    onMove: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val checked = today.toString() in habit.checkedDates
    val streak = remember(habit.checkedDates, today) { habit.currentStreak(today) }

    Box {
        Surface(modifier = Modifier.fillMaxWidth(), shape = HabitCardShape, border = HabitCardBorder) {
            Row(
                modifier = Modifier.combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuOpen = true },
                    onLongClickLabel = stringResource(R.string.more_options),
                ).heightIn(min = 68.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(40.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = HabitIcon.fromKey(habit.iconKey).image,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = pluralStringResource(R.plurals.day_streak, streak, streak),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconToggleButton(checked = checked, onCheckedChange = { onToggleToday() }) {
                    Box(
                        modifier = Modifier.size(32.dp).then(
                            if (checked) Modifier.background(CheckedGreen, CircleShape)
                            else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.check_in_today, habit.name),
                            tint = if (checked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Icon(Icons.Default.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.move_up)) },
                enabled = canMoveUp,
                onClick = {
                    menuOpen = false
                    onMove(-1)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.move_down)) },
                enabled = canMoveDown,
                onClick = {
                    menuOpen = false
                    onMove(1)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.edit)) },
                onClick = {
                    menuOpen = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
                onClick = {
                    menuOpen = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun MonthSummary(habits: List<Habit>, month: YearMonth) {
    HabitPanel {
        Text(
            text = stringResource(R.string.month_summary, month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Column(
            modifier = Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (habits.isEmpty()) {
                Text(stringResource(R.string.no_habits), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val days = month.lengthOfMonth()
            for (habit in habits) {
                val checked = (1..days).count { day -> month.atDay(day).toString() in habit.checkedDates }
                val progress = checked.toFloat() / days
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = habit.name,
                        modifier = Modifier.weight(0.8f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        modifier = Modifier.weight(1.4f).height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .progressSemantics(progress),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(progress).height(8.dp)
                                .background(CheckedGreen, RoundedCornerShape(50)),
                        )
                    }
                    Text(
                        text = stringResource(R.string.month_progress, checked, days),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun HabitEditorDialog(habit: Habit? = null, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by rememberSaveable(habit?.id) { mutableStateOf(habit?.name.orEmpty()) }
    var selectedIconKey by rememberSaveable(habit?.id) {
        mutableStateOf(habit?.iconKey ?: HabitIcon.Book.key)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(if (habit == null) R.string.add_habit else R.string.edit_habit),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.habit_name)) },
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    for (icon in HabitIcon.entries) {
                        val selected = selectedIconKey == icon.key
                        IconToggleButton(
                            checked = selected,
                            onCheckedChange = { selectedIconKey = icon.key },
                        ) {
                            val colors = MaterialTheme.colorScheme
                            Box(
                                modifier = Modifier.size(40.dp).background(
                                    color = if (selected) colors.primaryContainer else Color.Transparent,
                                    shape = CircleShape,
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon.image,
                                    contentDescription = icon.label,
                                    tint = if (selected) colors.primary else colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, selectedIconKey) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
internal fun DeleteHabitDialog(habitName: String, onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_title, habitName)) },
        text = { Text(stringResource(R.string.delete_message)) },
        confirmButton = {
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
