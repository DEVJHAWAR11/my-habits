package com.devjhawar.myhabits.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devjhawar.myhabits.R
import com.devjhawar.myhabits.data.Habit
import com.devjhawar.myhabits.data.bestStreak
import com.devjhawar.myhabits.data.currentStreak
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private enum class Period(val label: Int) { Month(R.string.month), Year(R.string.year) }
private val DayShape = RoundedCornerShape(9.dp)
private val MiniDayShape = RoundedCornerShape(2.dp)

@Composable
internal fun HistoryScreen(
    habit: Habit,
    today: LocalDate,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggle: (LocalDate) -> Unit,
) {
    val currentMonth = YearMonth.from(today)
    var browsingMonth by rememberSaveable(habit.id) { mutableStateOf<String?>(null) }
    var browsingYear by rememberSaveable(habit.id) { mutableIntStateOf(today.year) }
    var period by rememberSaveable(habit.id) { mutableStateOf(Period.Month) }
    var showDeleteDialog by rememberSaveable(habit.id) { mutableStateOf(false) }
    val month = browsingMonth?.let(YearMonth::parse) ?: currentMonth
    val monthScroll = rememberScrollState()
    val yearScroll = rememberScrollState()
    val dark = LocalDayformDark.current
    val ink = if (dark) Cream else Ink
    val paper = if (dark) Ink else Cream
    val openMonth = { period = Period.Month }

    BackHandler(period == Period.Year, onBack = openMonth)

    Column(Modifier.fillMaxSize().background(paper).navigationBarsPadding()) {
        if (period == Period.Month) {
            Column(Modifier.fillMaxSize().verticalScroll(monthScroll)) {
                BlueHero(habit.name, onBack) {
                    DetailActions(onEdit, onDelete = { showDeleteDialog = true })
                }
                HeaderSheet(paper) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp)) {
                        HabitStats(habit, today, ink)
                        DayformRule(ink, Modifier.padding(top = 19.dp, bottom = 17.dp))
                        DayformSegments(
                            Period.entries,
                            selected = period,
                            ink = ink,
                            selectedFill = if (dark) Lime else Ink,
                            selectedInk = if (dark) Ink else Cream,
                            onSelect = {
                                browsingYear = month.year
                                period = it
                            },
                            modifier = Modifier.padding(horizontal = 26.dp),
                            minHeight = 39.dp,
                        ) { choice, color ->
                            Text(stringResource(choice.label), color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }

                        Row(
                            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PeriodArrow(false, R.string.previous_month, ink) {
                                browsingMonth = month.minusMonths(1).toString()
                            }
                            CalendarTitle(month.format(MonthAndYear), ink, Modifier.weight(1f))
                            PeriodArrow(true, R.string.next_month, ink) {
                                browsingMonth = month.plusMonths(1).toString()
                            }
                        }
                        MonthCalendar(month, today, habit.checkedDates, ink, onToggle)
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxWidth().background(Cobalt), contentAlignment = Alignment.TopCenter) {
                Row(
                    Modifier.widthIn(max = ContentWidth).fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BackButton(openMonth)
                    Text(
                        habit.name,
                        Modifier.weight(1f),
                        color = Cream,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    DetailActions(onEdit, onDelete = { showDeleteDialog = true })
                }
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = ContentWidth).fillMaxWidth().verticalScroll(yearScroll)
                        .padding(start = 17.dp, end = 17.dp, top = 10.dp, bottom = 18.dp),
                ) {
                    YearHeading(browsingYear, ink)
                    DayformRule(ink)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.select_month),
                            Modifier.weight(1f),
                            color = ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        PeriodArrow(false, R.string.previous_year, ink) { browsingYear-- }
                        PeriodArrow(true, R.string.next_year, ink) { browsingYear++ }
                    }
                    YearHeatmap(
                        year = browsingYear,
                        selectedMonth = month,
                        today = today,
                        checkedDates = habit.checkedDates,
                        ink = ink,
                        onSelect = {
                            browsingMonth = it.toString()
                            openMonth()
                        },
                    )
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
}

@Composable
private fun DetailActions(onEdit: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Default.MoreVert, stringResource(R.string.more_options), tint = Cream)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.edit_habit)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_edit_habit), null) },
                onClick = {
                    open = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.delete_habit)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_delete_habit), null) },
                onClick = {
                    open = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun HabitStats(habit: Habit, today: LocalDate, ink: Color) {
    val current = remember(habit.checkedDates, today) { habit.currentStreak(today) }
    val best = remember(habit.checkedDates, today) { habit.bestStreak(today) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val numberSize = (maxWidth.value * 0.113f).coerceIn(19f, 43f).sp
        val stats = listOf(
            R.string.current_streak to pluralStringResource(R.plurals.days, current, current),
            R.string.best_streak to pluralStringResource(R.plurals.days, best, best),
            R.string.total_check_ins to habit.checkedDates.size.toString(),
        )
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            stats.forEachIndexed { index, (label, value) ->
                if (index > 0) Spacer(Modifier.fillMaxHeight().width(1.5.dp).background(ink))
                StatTile(Modifier.weight(1f), label, value, numberSize, ink)
            }
        }
    }
}

@Composable
private fun StatTile(modifier: Modifier, label: Int, value: String, numberSize: TextUnit, ink: Color) {
    Column(modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        DisplayText(value, numberSize * (6.5f / value.length).coerceAtMost(1f), ink)
        Text(
            stringResource(label),
            Modifier.padding(top = 3.dp),
            color = ink,
            fontSize = 13.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CalendarTitle(title: String, ink: Color, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        DisplayText(title, (maxWidth.value * 0.127f).coerceIn(19f, 39f).sp, ink)
    }
}

@Composable
private fun PeriodArrow(forward: Boolean, label: Int, ink: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(42.dp)) {
        Icon(
            if (forward) Icons.Default.KeyboardArrowRight else Icons.Default.KeyboardArrowLeft,
            contentDescription = stringResource(label),
            modifier = Modifier.size(30.dp),
            tint = ink,
        )
    }
}

@Composable
private fun MonthCalendar(
    month: YearMonth,
    today: LocalDate,
    checkedDates: Set<String>,
    ink: Color,
    onToggle: (LocalDate) -> Unit,
) {
    val leadingDays = month.atDay(1).dayOfWeek.value % 7
    val weeks = (leadingDays + month.lengthOfMonth() + 6) / 7
    val dark = LocalDayformDark.current
    val unchecked = if (dark) MaterialTheme.colorScheme.surfaceVariant else Beige
    val faint = unchecked.copy(alpha = if (dark) 0.55f else 0.48f)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (label in SundayFirstLabels) {
                Text(
                    label,
                    Modifier.weight(1f).padding(vertical = 5.dp),
                    color = ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }
        repeat(weeks) { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(7) { weekday ->
                    val day = week * 7 + weekday - leadingDays + 1
                    val date = if (day in 1..month.lengthOfMonth()) month.atDay(day) else null
                    val cell = Modifier.weight(1f).aspectRatio(1.22f).clip(DayShape)
                    if (date == null) {
                        Spacer(cell.background(faint))
                    } else {
                        val checked = date.toString() in checkedDates
                        val dateLabel = date.format(FullDate)
                        val checkLabel = stringResource(if (checked) R.string.checked else R.string.unchecked)
                        Box(
                            modifier = cell.background(if (checked) Cobalt else unchecked)
                                .semantics {
                                    contentDescription = dateLabel
                                    stateDescription = checkLabel
                                }
                                .then(
                                    if (date.isAfter(today)) Modifier else Modifier.toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = { onToggle(date) },
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                day.toString(),
                                color = if (checked) Color.White else ink,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearHeading(year: Int, ink: Color) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        val numberSize = (maxWidth.value * 0.243f).coerceIn(56f, 110f)
        BirdArt(
            body = Lime,
            trail = ink,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.51f).height((numberSize * 1.42f).dp),
        )
        Column(Modifier.align(Alignment.CenterStart)) {
            DisplayText(year.toString(), numberSize.sp, ink, lineHeight = (numberSize * 1.03f).sp)
            Text(
                stringResource(R.string.year_overview),
                color = ink,
                fontSize = 23.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun YearHeatmap(
    year: Int,
    selectedMonth: YearMonth,
    today: LocalDate,
    checkedDates: Set<String>,
    ink: Color,
    onSelect: (YearMonth) -> Unit,
) {
    val dark = LocalDayformDark.current
    val unchecked = if (dark) MaterialTheme.colorScheme.surfaceVariant else Beige
    val faint = unchecked.copy(alpha = if (dark) 0.5f else 0.45f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(4) { quarter ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) { index ->
                    val month = YearMonth.of(year, quarter * 3 + index + 1)
                    val selected = month == selectedMonth || (selectedMonth.year != year && month == YearMonth.from(today))
                    val leading = month.atDay(1).dayOfWeek.value % 7
                    val shape = RoundedCornerShape(12.dp)
                    Column(
                        Modifier.weight(1f).clip(shape)
                            .then(if (selected) Modifier.border(1.5.dp, ink, shape) else Modifier)
                            .selectable(selected, role = Role.Button, onClick = { onSelect(month) })
                            .semantics { contentDescription = month.format(MonthAndYear) }
                            .padding(horizontal = 5.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        DisplayText(
                            month.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                            19.sp,
                            ink,
                            Modifier.padding(bottom = 4.dp),
                        )
                        repeat(6) { week ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                repeat(7) { weekday ->
                                    val day = week * 7 + weekday - leading + 1
                                    val date = if (day in 1..month.lengthOfMonth()) month.atDay(day) else null
                                    val color = when {
                                        date == null || date.isAfter(today) -> faint
                                        date.toString() in checkedDates -> Cobalt
                                        else -> unchecked
                                    }
                                    Spacer(Modifier.weight(1f).aspectRatio(1f).background(color, MiniDayShape))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
