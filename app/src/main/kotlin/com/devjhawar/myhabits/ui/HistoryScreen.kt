package com.devjhawar.myhabits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devjhawar.myhabits.R
import com.devjhawar.myhabits.data.Habit
import com.devjhawar.myhabits.data.bestStreak
import com.devjhawar.myhabits.data.currentStreak
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val DayShape = RoundedCornerShape(8.dp)
private val HeatmapCellShape = RoundedCornerShape(2.dp)
private val HeatmapLabelWidth = 14.dp

@Composable
internal fun HistoryScreen(
    habit: Habit,
    today: LocalDate,
    onBack: () -> Unit,
    onEdit: (String, String) -> Unit,
    onDelete: () -> Unit,
    onToggle: (LocalDate) -> Unit,
) {
    val currentMonth = YearMonth.from(today)
    var browsingMonth by rememberSaveable(habit.id) { mutableStateOf<String?>(null) }
    var browsingYear by rememberSaveable(habit.id) { mutableIntStateOf(today.year) }
    var showDeleteDialog by rememberSaveable(habit.id) { mutableStateOf(false) }
    var showEditDialog by rememberSaveable(habit.id) { mutableStateOf(false) }
    val month = browsingMonth?.let(YearMonth::parse) ?: currentMonth

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            HistoryTopBar(
                habit.name,
                onBack,
                onEdit = { showEditDialog = true },
                onDelete = { showDeleteDialog = true },
            )
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HabitStats(habit, today)
                HabitPanel {
                    PeriodHeader(
                        title = month.format(MonthAndYear),
                        previousLabel = stringResource(R.string.previous_month),
                        nextLabel = stringResource(R.string.next_month),
                        onPrevious = { browsingMonth = month.minusMonths(1).toString() },
                        onNext = { browsingMonth = month.plusMonths(1).toString() },
                    )
                    MonthCalendar(month, today, habit.checkedDates, onToggle)
                }
                HabitPanel {
                    PeriodHeader(
                        title = stringResource(R.string.year_overview, browsingYear),
                        previousLabel = stringResource(R.string.previous_year),
                        nextLabel = stringResource(R.string.next_year),
                        onPrevious = { browsingYear-- },
                        onNext = { browsingYear++ },
                    )
                    YearHeatmap(browsingYear, habit.checkedDates)
                }
            }
        }
    }

    if (showDeleteDialog) {
        DeleteHabitDialog(
            habitName = habit.name,
            onDismiss = { showDeleteDialog = false },
            onDelete = {
                showDeleteDialog = false
                onDelete()
            },
        )
    }
    if (showEditDialog) {
        HabitEditorDialog(
            habit = habit,
            onDismiss = { showEditDialog = false },
            onSave = { name, iconKey ->
                onEdit(name, iconKey)
                showEditDialog = false
            },
        )
    }
}

@Composable
private fun HabitStats(habit: Habit, today: LocalDate) {
    val current = remember(habit.checkedDates, today) { habit.currentStreak(today) }
    val best = remember(habit.checkedDates, today) { habit.bestStreak(today) }
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatTile(Modifier.weight(1f).fillMaxHeight(), R.string.current_streak, current)
        StatTile(Modifier.weight(1f).fillMaxHeight(), R.string.best_streak, best)
        StatTile(Modifier.weight(1f).fillMaxHeight(), R.string.total_check_ins, habit.checkedDates.size)
    }
}

@Composable
private fun StatTile(modifier: Modifier, label: Int, value: Int) {
    Surface(modifier, shape = HabitCardShape, border = HabitCardBorder) {
        Column(
            Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(value.toString(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HistoryTopBar(name: String, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
        }
        Text(
            text = name,
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit_habit))
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more_options))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete_habit), color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun PeriodHeader(
    title: String,
    previousLabel: String,
    nextLabel: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) { Icon(Icons.Default.KeyboardArrowLeft, previousLabel) }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = onNext) { Icon(Icons.Default.KeyboardArrowRight, nextLabel) }
    }
}

@Composable
private fun MonthCalendar(
    month: YearMonth,
    today: LocalDate,
    checkedDates: Set<String>,
    onToggle: (LocalDate) -> Unit,
) {
    val leadingDays = month.atDay(1).dayOfWeek.value % 7
    val lastDay = month.lengthOfMonth()
    val weeks = (leadingDays + lastDay + 6) / 7

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (label in SundayFirstLabels) {
                Text(
                    text = label,
                    modifier = Modifier.weight(1f).padding(bottom = 4.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        repeat(weeks) { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(7) { weekday ->
                    val day = week * 7 + weekday - leadingDays + 1
                    val date = if (day in 1..lastDay) month.atDay(day) else null
                    CalendarCell(
                        date = date,
                        checked = date != null && date.toString() in checkedDates,
                        canToggle = date != null && !date.isAfter(today),
                        onToggle = onToggle,
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarCell(
    date: LocalDate?,
    checked: Boolean,
    canToggle: Boolean,
    onToggle: (LocalDate) -> Unit,
    modifier: Modifier,
) {
    val background = when {
        date == null -> MaterialTheme.colorScheme.surfaceContainerLowest
        checked -> CheckedGreen
        else -> UncheckedGray
    }
    val cell = modifier.clip(DayShape).background(background)
    if (date == null) {
        Box(cell)
        return
    }

    val dateLabel = date.format(FullDate)
    val checkLabel = stringResource(if (checked) R.string.checked else R.string.unchecked)
    val action = if (canToggle) {
        Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle(date) })
    } else {
        Modifier
    }

    Box(
        modifier = cell.semantics {
            contentDescription = dateLabel
            stateDescription = checkLabel
        }.then(action),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
            color = if (checked) Color.White else HabitColors.onSurface,
        )
    }
}

private class HeatmapHalf(year: Int, month: Int) {
    val firstDate: LocalDate = LocalDate.of(year, month, 1)
    val endExclusive: LocalDate = firstDate.plusMonths(6)
    val firstSunday: LocalDate = firstDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    val weeks: Int = ChronoUnit.WEEKS.between(firstSunday, endExclusive.minusDays(1)).toInt() + 1
}

@Composable
private fun YearHeatmap(year: Int, checkedDates: Set<String>) {
    val firstHalf = remember(year) { HeatmapHalf(year, 1) }
    val secondHalf = remember(year) { HeatmapHalf(year, 7) }

    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp)) {
        val weeks = maxOf(firstHalf.weeks, secondHalf.weeks)
        val gap = if (maxWidth < 300.dp) 1.5.dp else 2.dp
        val cellSize = with(LocalDensity.current) {
            val width = maxWidth.roundToPx() - HeatmapLabelWidth.roundToPx() - gap.roundToPx() * (weeks - 1)
            (width / weeks).coerceAtLeast(1).toDp().coerceAtMost(16.dp)
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            HeatmapGrid(firstHalf, checkedDates, cellSize, gap)
            HeatmapGrid(secondHalf, checkedDates, cellSize, gap)
        }
    }
}

@Composable
private fun HeatmapGrid(half: HeatmapHalf, checkedDates: Set<String>, cellSize: Dp, gap: Dp) {
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val fillerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val pitch = with(LocalDensity.current) { (cellSize.roundToPx() + gap.roundToPx()).toDp() }

    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        Box(Modifier.fillMaxWidth().padding(bottom = 3.dp)) {
            repeat(6) { monthIndex ->
                val monthStart = half.firstDate.plusMonths(monthIndex.toLong())
                val week = ChronoUnit.WEEKS.between(half.firstSunday, monthStart).toInt()
                Text(
                    text = monthStart.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                    modifier = Modifier.offset(x = HeatmapLabelWidth + pitch * week),
                    color = labelColor,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    maxLines = 1,
                )
            }
        }
        SundayFirstLabels.forEachIndexed { weekday, label ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(HeatmapLabelWidth).height(cellSize), contentAlignment = Alignment.CenterStart) {
                    Text(
                        text = label,
                        modifier = Modifier.wrapContentHeight(unbounded = true),
                        color = labelColor,
                        fontSize = 8.sp,
                        lineHeight = 8.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    repeat(half.weeks) { week ->
                        val date = half.firstSunday.plusDays(week * 7L + weekday)
                        val color = when {
                            date.isBefore(half.firstDate) || !date.isBefore(half.endExclusive) -> fillerColor
                            date.toString() in checkedDates -> CheckedGreen
                            else -> UncheckedGray
                        }
                        Spacer(Modifier.size(cellSize).background(color, HeatmapCellShape))
                    }
                }
            }
        }
    }
}
