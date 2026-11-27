package com.devjhawar.myhabits.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider as FixedColorProvider
import com.devjhawar.myhabits.MainActivity
import com.devjhawar.myhabits.R
import com.devjhawar.myhabits.data.AppPreferences
import com.devjhawar.myhabits.data.Habit
import com.devjhawar.myhabits.data.HabitRepository
import com.devjhawar.myhabits.data.ThemeChoice
import com.devjhawar.myhabits.data.currentStreak
import com.devjhawar.myhabits.ui.Cobalt
import com.devjhawar.myhabits.ui.Cream
import com.devjhawar.myhabits.ui.Ink
import com.devjhawar.myhabits.ui.FullDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private val HabitIdKey = ActionParameters.Key<String>("habitId")
private val DateKey = ActionParameters.Key<String>("date")
private val WeekDate = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val WeekdayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
private val WidgetToday = MutableStateFlow(LocalDate.now())
private val WidgetTheme = MutableStateFlow(ThemeChoice.System)
private val WidgetUpdateScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

internal fun requestWidgetUpdate(context: Context) {
    val appContext = context.applicationContext
    WidgetUpdateScope.launch {
        try {
            refreshWidgets(appContext)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.w("HabitWidget", "Could not refresh widgets", exception)
        }
    }
}

internal suspend fun refreshWidgets(context: Context) {
    WidgetToday.value = LocalDate.now()
    WidgetTheme.value = AppPreferences(context).theme
    HabitWidget().updateAll(context)
}

internal fun habitWidgetIds(context: Context): IntArray =
    AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, HabitWidgetReceiver::class.java))

class HabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = HabitWidget()

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetToday.value = LocalDate.now()
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        ensureWidgetMidnightRefresh(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelWidgetMidnightRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val clockChanged = intent.action == Intent.ACTION_TIME_CHANGED || intent.action == Intent.ACTION_TIMEZONE_CHANGED
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val ids = habitWidgetIds(context)
                if (ids.isEmpty()) return
                WidgetToday.value = LocalDate.now()
                ensureWidgetMidnightRefresh(context, reset = clockChanged)
                super.onUpdate(context, AppWidgetManager.getInstance(context), ids)
            }
        }
    }
}

class HabitWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = HabitRepository.getInstance(context)
        WidgetToday.value = LocalDate.now()
        WidgetTheme.value = AppPreferences(context).theme
        provideContent {
            val habits by repository.habits.collectAsState()
            val today by WidgetToday.collectAsState()
            val theme by WidgetTheme.collectAsState()
            HabitWidgetContent(habits, today, theme)
        }
    }
}

class ToggleHabitDateAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val habitId = parameters[HabitIdKey] ?: return
        val dateString = parameters[DateKey] ?: return
        val date = try {
            LocalDate.parse(dateString)
        } catch (_: DateTimeParseException) {
            return
        }
        if (HabitRepository.getInstance(context).toggleDate(habitId, date)) refreshWidgets(context)
    }
}

private fun widgetColor(theme: ThemeChoice, day: Color, night: Color): androidx.glance.unit.ColorProvider =
    when (theme) {
        ThemeChoice.System -> ColorProvider(day = day, night = night)
        ThemeChoice.Light -> FixedColorProvider(day)
        ThemeChoice.Dark -> FixedColorProvider(night)
    }

private fun weekRange(monday: LocalDate): String {
    val sunday = monday.plusDays(6)
    val start = monday.format(WeekDate)
    val end = if (monday.month == sunday.month) sunday.dayOfMonth.toString() else sunday.format(WeekDate)
    return "$start–$end"
}

@Composable
private fun HabitWidgetContent(habits: List<Habit>, today: LocalDate, theme: ThemeChoice) {
    val context = LocalContext.current
    val size = LocalSize.current
    val short = size.height < 90.dp
    val compact = short || size.width < 215.dp
    val showWeekRange = size.height >= 107.dp
    val inset = if (compact) 6.dp else 11.dp
    val verticalInset = if (short) 4.dp else inset
    val width = size.width - inset * 2
    val height = size.height - verticalInset * 2
    val nameWidth = if (compact) width * 0.73f else width * 0.23f
    val dayCount = if (compact) 1 else 7
    val columnWidth = (width - nameWidth) / dayCount
    val minimumRowHeight = if (short) 20.dp else 24.dp
    val titleHeight = when {
        short -> 22.dp
        size.width >= 330.dp -> 34.dp
        else -> 27.dp
    }
    val rangeHeight = if (showWeekRange) 17.dp else 0.dp
    val labelHeight = if (compact) 0.dp else if (size.width >= 330.dp) 20.dp else 16.dp
    val available = (height - titleHeight - rangeHeight - labelHeight).coerceAtLeast(1.dp)
    val capacity = (available.value / minimumRowHeight.value).toInt().coerceAtLeast(1)
    val footerHeight = if (!short && habits.size > capacity && available >= minimumRowHeight + 16.dp) 16.dp else 0.dp
    val bodyHeight = available - footerHeight
    val visibleCount = minOf(habits.size, (bodyHeight.value / minimumRowHeight.value).toInt().coerceAtLeast(1))
    val hidden = habits.size - visibleCount
    val rowHeight = bodyHeight / visibleCount.coerceAtLeast(1)
    val spacing = if (compact) 3.dp else 5.dp
    val cellSize = (minOf(columnWidth, rowHeight) - spacing).coerceAtLeast(1.dp)
    val weekdaySize = (11f + (cellSize.value - 20f) / 7f).coerceIn(10f, 16f).sp
    val inlineOverflow = hidden > 0 && footerHeight == 0.dp
    val tightHeader = inlineOverflow && size.width < 145.dp
    val titleSize = when {
        tightHeader -> 13.sp
        compact -> 16.sp
        else -> (20f + (cellSize.value - 22f) / 3f).coerceIn(19f, 28f).sp
    }
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val dates = if (compact) listOf(today) else List(7) { monday.plusDays(it.toLong()) }
    val textColor = widgetColor(theme, Ink, Cream)
    val card = when (theme) {
        ThemeChoice.System -> R.drawable.widget_background
        ThemeChoice.Light -> R.drawable.widget_background_light
        ThemeChoice.Dark -> R.drawable.widget_background_dark
    }
    val openApp = actionStartActivity<MainActivity>()

    Column(
        modifier = GlanceModifier.fillMaxSize()
            .appWidgetBackground()
            .background(ImageProvider(card))
            .cornerRadius(R.dimen.widget_background_radius)
            .padding(horizontal = inset, vertical = verticalInset),
    ) {
        Column(
            modifier = GlanceModifier.fillMaxWidth().height(titleHeight + rangeHeight).clickable(openApp),
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(titleHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = context.getString(R.string.app_name),
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(color = textColor, fontSize = titleSize, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                if (inlineOverflow) {
                    Text(
                        context.getString(R.string.widget_more, hidden),
                        modifier = GlanceModifier.padding(end = if (tightHeader) 0.dp else 5.dp),
                        style = TextStyle(color = textColor, fontSize = 10.sp),
                        maxLines = 1,
                    )
                }
                if (!tightHeader) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_open),
                        contentDescription = context.getString(R.string.widget_open),
                        modifier = GlanceModifier.size(if (short) 14.dp else 19.dp),
                        colorFilter = ColorFilter.tint(textColor),
                    )
                }
            }
            if (showWeekRange) {
                Text(
                    weekRange(monday),
                    style = TextStyle(color = textColor, fontSize = if (size.width >= 330.dp) 14.sp else 12.sp),
                    maxLines = 1,
                )
            }
        }
        if (habits.isEmpty()) {
            Box(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight().clickable(openApp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    context.getString(R.string.widget_empty),
                    style = TextStyle(color = textColor, fontSize = 12.sp, textAlign = TextAlign.Center),
                    maxLines = 2,
                )
            }
            return@Column
        }
        if (!compact) {
            Row(GlanceModifier.fillMaxWidth().height(labelHeight)) {
                Spacer(GlanceModifier.width(nameWidth))
                for (date in dates) {
                    Box(
                        GlanceModifier.defaultWeight().fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            WeekdayLabels[date.dayOfWeek.value - 1],
                            style = TextStyle(
                                color = textColor,
                                fontSize = weekdaySize,
                                fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        Column(GlanceModifier.fillMaxWidth().defaultWeight()) {
            // Glance Rows and Columns can each contain at most ten children.
            val groups = habits.take(visibleCount).chunked(10)
            groups.forEachIndexed { index, group ->
                val groupHeight = if (index == groups.lastIndex) {
                    GlanceModifier.defaultWeight()
                } else {
                    GlanceModifier.height(rowHeight * group.size)
                }
                Column(groupHeight.fillMaxWidth()) {
                    for (habit in group) {
                        WidgetHabitRow(
                            habit = habit,
                            dates = dates,
                            today = today,
                            nameWidth = nameWidth,
                            cellSize = cellSize,
                            compact = compact,
                            textColor = textColor,
                            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                        )
                    }
                }
            }
        }
        if (footerHeight > 0.dp) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(footerHeight).clickable(openApp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    context.getString(R.string.widget_more, hidden),
                    style = TextStyle(color = textColor, fontSize = 11.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WidgetHabitRow(
    habit: Habit,
    dates: List<LocalDate>,
    today: LocalDate,
    nameWidth: Dp,
    cellSize: Dp,
    compact: Boolean,
    textColor: androidx.glance.unit.ColorProvider,
    modifier: GlanceModifier,
) {
    val context = LocalContext.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = GlanceModifier.width(nameWidth).padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = habit.name,
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = textColor,
                    fontSize = (13f + (cellSize.value - 20f) / 4f).coerceIn(12f, 27f).sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            if (nameWidth >= 105.dp) {
                Text(
                    context.getString(R.string.widget_streak, habit.currentStreak(today)),
                    modifier = GlanceModifier.padding(start = 4.dp),
                    style = TextStyle(color = textColor, fontSize = 11.sp),
                    maxLines = 1,
                )
            }
        }
        for (date in dates) {
            val isoDate = date.toString()
            val checked = isoDate in habit.checkedDates
            val description = context.getString(
                R.string.widget_day_description,
                habit.name,
                date.format(FullDate),
                context.getString(if (checked) R.string.checked else R.string.unchecked),
            )
            val background = when {
                checked -> R.drawable.widget_cell_checked
                date == today -> R.drawable.widget_cell_today
                else -> R.drawable.widget_cell_unchecked
            }
            Box(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                    .semantics { contentDescription = description }
                    .clickable(
                        actionRunCallback<ToggleHabitDateAction>(
                            actionParametersOf(HabitIdKey to habit.id, DateKey to isoDate),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    GlanceModifier.size(cellSize).background(ImageProvider(background)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (checked) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_check),
                            contentDescription = null,
                            modifier = GlanceModifier.size(cellSize * 0.84f),
                        )
                    } else if (compact && cellSize >= 18.dp) {
                        Text(
                            WeekdayLabels[date.dayOfWeek.value - 1],
                            style = TextStyle(
                                color = FixedColorProvider(Cobalt),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
