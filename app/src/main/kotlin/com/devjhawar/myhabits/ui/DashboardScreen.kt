package com.devjhawar.myhabits.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devjhawar.myhabits.ProjectUrl
import com.devjhawar.myhabits.R
import com.devjhawar.myhabits.ReleaseUpdate
import com.devjhawar.myhabits.data.Habit
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class HomeTab(val label: Int) { Today(R.string.habits_tab), History(R.string.history_tab) }
private val DashboardDate = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)

@Composable
internal fun DashboardScreen(
    habits: List<Habit>,
    today: LocalDate,
    update: ReleaseUpdate?,
    onDownloadUpdate: (String) -> Unit,
    onDismissUpdate: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onAddHabit: () -> Unit,
    onEditHabit: (String) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onMoveHabit: (String, Int) -> Unit,
    onToggleToday: (String) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.Today) }
    var deleteHabitId by rememberSaveable { mutableStateOf<String?>(null) }
    val todayList = rememberLazyListState()
    val historyList = rememberLazyListState()
    val showToday = tab == HomeTab.Today
    val month = YearMonth.from(today)
    val dark = LocalDayformDark.current
    val ink = if (dark) Cream else Ink

    Box(Modifier.fillMaxSize().background(if (dark) Ink else Lime), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = ContentWidth).fillMaxSize()
                .statusBarsPadding().navigationBarsPadding(),
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = if (showToday) todayList else historyList,
                contentPadding = PaddingValues(top = 8.dp, bottom = 18.dp),
            ) {
                item {
                    DashboardHeader(
                        showToday = showToday,
                        today = today,
                        completed = habits.count { today.toString() in it.checkedDates },
                        total = habits.size,
                        ink = ink,
                        dark = dark,
                        onOpenSettings = onOpenSettings,
                        onAddHabit = onAddHabit,
                    )
                }
                if (showToday && update != null) {
                    item { UpdateBanner(update, onDownloadUpdate, onDismissUpdate) }
                }
                item {
                    if (showToday) {
                        DayformRule(ink, Modifier.padding(horizontal = 18.dp))
                    } else {
                        CompletionsHeading(month, ink)
                    }
                }
                if (habits.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.no_habits),
                            Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                            color = ink,
                            fontSize = 17.sp,
                        )
                    }
                }
                itemsIndexed(habits, key = { _, habit -> habit.id }) { index, habit ->
                    HabitListItem(
                        habit = habit,
                        today = today,
                        month = month,
                        showToday = showToday,
                        ink = ink,
                        dark = dark,
                        canMoveUp = index > 0,
                        canMoveDown = index < habits.lastIndex,
                        onClick = { onOpenHabit(habit.id) },
                        onToggleToday = { onToggleToday(habit.id) },
                        onMove = { offset -> onMoveHabit(habit.id, offset) },
                        onEdit = { onEditHabit(habit.id) },
                        onDelete = { deleteHabitId = habit.id },
                    )
                }
            }
            DayformSegments(
                choices = HomeTab.entries,
                selected = tab,
                ink = ink,
                selectedFill = if (dark) Lime else Ink,
                selectedInk = if (dark) Ink else Cream,
                onSelect = { tab = it },
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 15.dp),
                minHeight = 46.dp,
            ) { choice, color ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        painterResource(
                            if (choice == HomeTab.Today) R.drawable.ic_habits_grid else R.drawable.ic_history_calendar,
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(23.dp),
                        tint = color,
                    )
                    Text(stringResource(choice.label), color = color, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    habits.firstOrNull { it.id == deleteHabitId }?.let { habit ->
        DeleteHabitDialog(
            habitName = habit.name,
            onDismiss = { deleteHabitId = null },
            onDelete = {
                deleteHabitId = null
                onDeleteHabit(habit.id)
            },
        )
    }
}

@Composable
private fun DashboardHeader(
    showToday: Boolean,
    today: LocalDate,
    completed: Int,
    total: Int,
    ink: Color,
    dark: Boolean,
    onOpenSettings: () -> Unit,
    onAddHabit: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.app_name),
                Modifier.weight(1f),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = ink,
                maxLines = 1,
            )
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Outlined.Settings, stringResource(R.string.settings), Modifier.size(21.dp), tint = ink)
            }
            if (showToday) {
                AddHabitPill(onAddHabit, dark)
            } else {
                Text(today.format(DashboardDate), fontSize = 16.sp, fontWeight = FontWeight.Medium, color = ink)
            }
        }

        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            val pageWidth = maxWidth.value
            val size = (pageWidth * (if (showToday) 0.291f else 0.246f)).coerceIn(52f, 138f)
            val heroHeight = (pageWidth * (if (showToday) 0.59f else 0.55f)).coerceIn(150f, 280f)
            BirdArt(
                body = if (dark) Lime else Cobalt,
                trail = ink,
                modifier = Modifier.align(Alignment.TopEnd)
                    .fillMaxWidth(if (showToday) 0.66f else 0.81f)
                    .height(heroHeight.dp),
                dashboardTrail = true,
            )
            Column(Modifier.padding(start = 18.dp, top = if (showToday) 9.dp else 0.dp)) {
                DisplayText(
                    if (showToday) stringResource(R.string.today) else stringResource(R.string.habits_hero),
                    size.sp,
                    ink,
                    maxLines = if (showToday) 1 else 2,
                    lineHeight = (size * 0.94f).sp,
                    horizontalScale = 0.84f,
                )
                if (showToday) {
                    Text(
                        stringResource(R.string.today_progress, completed, total),
                        Modifier.padding(top = 14.dp),
                        color = ink,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        if (showToday) {
            Spacer(Modifier.height(10.dp))
        } else {
            AddHabitPill(onAddHabit, dark, Modifier.fillMaxWidth().padding(horizontal = 18.dp), fullWidth = true)
        }
    }
}

@Composable
private fun AddHabitPill(onClick: () -> Unit, dark: Boolean, modifier: Modifier = Modifier, fullWidth: Boolean = false) {
    DayformPill(
        onClick,
        fill = if (dark) Lime else Ink,
        ink = if (dark) Ink else Cream,
        modifier = modifier,
        minHeight = if (fullWidth) 44.dp else 34.dp,
    ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(if (fullWidth) 23.dp else 19.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            stringResource(R.string.add_habit),
            fontSize = if (fullWidth) 21.sp else 15.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun CompletionsHeading(month: YearMonth, ink: Color) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.month_completions, month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH))
                .uppercase(Locale.ROOT),
            fontSize = 12.sp,
            letterSpacing = 1.8.sp,
            fontWeight = FontWeight.Bold,
            color = ink,
        )
        DayformRule(ink, Modifier.weight(1f))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitListItem(
    habit: Habit,
    today: LocalDate,
    month: YearMonth,
    showToday: Boolean,
    ink: Color,
    dark: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onToggleToday: () -> Unit,
    onMove: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val menuShape = RoundedCornerShape(20.dp)

    Box(Modifier.padding(horizontal = if (showToday) 18.dp else 12.dp)) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(menuShape)
                    .background(
                        when {
                            !menuOpen -> Color.Transparent
                            dark -> Color(0xFF303326)
                            else -> Color(0xFFBBC943)
                        },
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f).heightIn(min = if (showToday) 90.dp else 75.dp)
                        .combinedClickable(
                            onClick = onClick,
                            onLongClick = { menuOpen = true },
                            onLongClickLabel = stringResource(R.string.more_options),
                        )
                        .padding(horizontal = if (showToday) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (showToday) 12.dp else 9.dp),
                ) {
                    if (!showToday) {
                        Icon(painterResource(R.drawable.ic_drag_handle), null, Modifier.size(17.dp), tint = ink)
                    }
                    HabitGlyph(
                        HabitIcon.fromKey(habit.iconKey),
                        tint = ink,
                        modifier = Modifier.size(if (showToday) 49.dp else 36.dp),
                    )
                    DisplayText(habit.name, if (showToday) 37.sp else 31.sp, ink, Modifier.weight(1f))
                    if (!showToday) {
                        val days = month.lengthOfMonth()
                        val checked = (1..days).count { month.atDay(it).toString() in habit.checkedDates }
                        Text(
                            stringResource(R.string.month_progress, checked, days),
                            color = ink,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    Icon(Icons.Default.KeyboardArrowRight, null, Modifier.size(26.dp), tint = ink)
                }
                if (showToday) {
                    TodayCheckbox(
                        checked = today.toString() in habit.checkedDates,
                        label = stringResource(R.string.check_in_today, habit.name),
                        ink = ink,
                        onClick = onToggleToday,
                    )
                }
            }
            DayformRule(ink, Modifier.padding(horizontal = if (showToday) 0.dp else 6.dp))
        }

        Box(Modifier.align(Alignment.BottomEnd)) {
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier.widthIn(min = 216.dp, max = 270.dp),
                offset = DpOffset(0.dp, (-12).dp),
                shape = menuShape,
                containerColor = Cream,
                tonalElevation = 0.dp,
                shadowElevation = 7.dp,
            ) {
                Column(Modifier.padding(horizontal = 15.dp, vertical = 3.dp)) {
                    DisplayText(habit.name, 30.sp, Ink, Modifier.padding(bottom = 2.dp))
                    HabitMenuItem(R.string.move_up, R.drawable.ic_move_up, canMoveUp) {
                        menuOpen = false
                        onMove(-1)
                    }
                    HabitMenuItem(R.string.move_down, R.drawable.ic_move_down, canMoveDown) {
                        menuOpen = false
                        onMove(1)
                    }
                    HabitMenuItem(R.string.edit_habit, R.drawable.ic_edit_habit) {
                        menuOpen = false
                        onEdit()
                    }
                    HabitMenuItem(R.string.delete_habit, R.drawable.ic_delete_habit) {
                        menuOpen = false
                        onDelete()
                    }
                    Text(
                        stringResource(R.string.widget_order),
                        Modifier.padding(top = 9.dp, bottom = 4.dp),
                        color = Ink,
                        fontStyle = FontStyle.Italic,
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitMenuItem(label: Int, icon: Int, enabled: Boolean = true, onClick: () -> Unit) {
    val color = if (enabled) Ink else Ink.copy(alpha = 0.36f)
    DropdownMenuItem(
        text = { Text(stringResource(label), color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        leadingIcon = { Icon(painterResource(icon), null, Modifier.size(23.dp), tint = color) },
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 2.dp),
        onClick = onClick,
    )
    DayformRule(Ink)
}

@Composable
private fun TodayCheckbox(checked: Boolean, label: String, ink: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(9.dp)
    IconToggleButton(
        checked = checked,
        onCheckedChange = { onClick() },
        modifier = Modifier.padding(end = 3.dp).size(49.dp),
    ) {
        Box(
            Modifier.size(43.dp).then(
                if (checked) Modifier.background(Cobalt, shape) else Modifier.border(2.dp, ink, shape),
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Check,
                contentDescription = label,
                modifier = Modifier.size(30.dp),
                tint = if (checked) Color.White else Color.Transparent,
            )
        }
    }
}

@Composable
private fun UpdateBanner(update: ReleaseUpdate, onDownload: (String) -> Unit, onDismiss: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
        shape = RoundedCornerShape(15.dp),
        border = if (LocalDayformDark.current) BorderStroke(1.dp, Cream) else null,
        color = Ink,
        contentColor = Cream,
    ) {
        Row(
            Modifier.padding(start = 12.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.update_available_version, update.tag),
                Modifier.weight(1f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            DayformPill(
                onClick = { onDownload(update.downloadUrl ?: "$ProjectUrl/releases/latest") },
                fill = Lime,
                ink = Ink,
            ) {
                Text(stringResource(R.string.download), fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { onDismiss(update.tag) }) {
                Icon(Icons.Default.Close, stringResource(R.string.dismiss_update))
            }
        }
    }
}

@Composable
internal fun DeleteHabitDialog(habitName: String, onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_title, habitName), fontFamily = Anton) },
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
