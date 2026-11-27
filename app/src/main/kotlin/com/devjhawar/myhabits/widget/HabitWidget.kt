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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.devjhawar.myhabits.data.Habit
import com.devjhawar.myhabits.data.HabitRepository
import com.devjhawar.myhabits.data.currentStreak
import com.devjhawar.myhabits.ui.FullDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private val HabitIdKey = ActionParameters.Key<String>("habitId")
private val DateKey = ActionParameters.Key<String>("date")
private val TextColor = ColorProvider(day = Color(0xFF1F1F1F), night = Color(0xFFF1F1F1))
private val LabelColor = ColorProvider(day = Color(0xFF646464), night = Color(0xFFBABDBA))
private val TodayColor = ColorProvider(day = Color(0xFF2E7D32), night = Color(0xFF9BD39D))
private val WeekdayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
private val WidgetToday = MutableStateFlow(LocalDate.now())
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
        provideContent {
            val habits by repository.habits.collectAsState()
            val today by WidgetToday.collectAsState()
            HabitWidgetContent(habits, today)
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

@Composable
private fun HabitWidgetContent(habits: List<Habit>, today: LocalDate) {
    val context = LocalContext.current
    val size = LocalSize.current
    val short = size.height < 88.dp
    val compact = short || size.width < 215.dp
    val inset = if (compact) 6.dp else 10.dp
    val verticalInset = if (short) 4.dp else inset
    val width = size.width - inset * 2
    val height = size.height - verticalInset * 2
    val nameWidth = if (compact) width * 0.73f else width * 0.32f
    val dayCount = if (compact) 1 else 7
    val columnWidth = (width - nameWidth) / dayCount
    val minimumRowHeight = if (short) 22.dp else 26.dp
    val headerHeight = when {
        size.height < 56.dp -> 19.dp
        short -> 22.dp
        size.width >= 340.dp && size.height >= 150.dp -> 32.dp
        else -> 26.dp
    }
    val labelHeight = when {
        compact -> 0.dp
        size.width >= 340.dp -> 20.dp
        else -> 16.dp
    }
    val available = height - headerHeight - labelHeight
    val capacity = (available.value / minimumRowHeight.value).toInt().coerceAtLeast(1)
    val footerHeight = if (!short && habits.size > capacity && available >= minimumRowHeight + 16.dp) 16.dp else 0.dp
    val bodyHeight = available - footerHeight
    val visibleCount = minOf(habits.size, (bodyHeight.value / minimumRowHeight.value).toInt().coerceAtLeast(1))
    val hidden = habits.size - visibleCount
    val rowHeight = (bodyHeight / visibleCount.coerceAtLeast(1)).coerceAtLeast(1.dp)
    val spacing = if (compact) 3.dp else 5.dp
    val cellSize = (minOf(columnWidth, rowHeight) - spacing).coerceIn(1.dp, 56.dp)
    val weekdaySize = (12f + (cellSize.value - 25f) / 10f).coerceIn(12f, 15f).sp
    val inlineOverflow = hidden > 0 && footerHeight == 0.dp
    val titleSize = if (inlineOverflow && size.width < 130.dp) {
        13.sp
    } else {
        (16f + (cellSize.value - 24f) / 8f).coerceIn(16f, 20f).sp
    }
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val dates = if (compact) listOf(today) else List(7) { monday.plusDays(it.toLong()) }
    val openApp = actionStartActivity<MainActivity>()

    Column(
        modifier = GlanceModifier.fillMaxSize()
            .appWidgetBackground()
            .background(ImageProvider(R.drawable.widget_background))
            .cornerRadius(R.dimen.widget_background_radius)
            .padding(horizontal = inset, vertical = verticalInset),
    ) {
        if (habits.isEmpty()) {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(openApp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    context.getString(R.string.widget_empty),
                    style = TextStyle(color = LabelColor, fontSize = 12.sp, textAlign = TextAlign.Center),
                    maxLines = 2,
                )
            }
            return@Column
        }

        Row(
            modifier = GlanceModifier.fillMaxWidth().height(headerHeight).clickable(openApp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = context.getString(
                    if (inlineOverflow && size.width < 112.dp) R.string.widget_short_title else R.string.habits_title,
                ),
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = TextColor,
                    fontSize = titleSize,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            if (inlineOverflow) {
                Text(
                    context.getString(R.string.widget_more, hidden),
                    style = TextStyle(color = LabelColor, fontSize = 10.sp),
                    maxLines = 1,
                )
            } else if (!compact) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_open),
                    contentDescription = null,
                    modifier = GlanceModifier.size(18.dp),
                )
            } else {
                Box(GlanceModifier.width(columnWidth), contentAlignment = Alignment.Center) {
                    WidgetDayLabel(today, today, weekdaySize)
                }
            }
        }
        if (!compact) {
            Row(GlanceModifier.fillMaxWidth().height(labelHeight)) {
                Spacer(GlanceModifier.width(nameWidth))
                for (date in dates) {
                    Box(
                        GlanceModifier.defaultWeight().fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        WidgetDayLabel(date, today, weekdaySize)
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
                            habit, dates, today, nameWidth, cellSize, compact && inlineOverflow,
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
                    style = TextStyle(color = LabelColor, fontSize = 11.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WidgetDayLabel(date: LocalDate, today: LocalDate, fontSize: TextUnit) {
    Text(
        WeekdayLabels[date.dayOfWeek.value - 1],
        style = TextStyle(
            color = if (date == today) TodayColor else LabelColor,
            fontSize = fontSize,
            fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal,
        ),
        maxLines = 1,
    )
}

@Composable
private fun WidgetHabitRow(
    habit: Habit,
    dates: List<LocalDate>,
    today: LocalDate,
    nameWidth: Dp,
    cellSize: Dp,
    showDayInCell: Boolean,
    modifier: GlanceModifier,
) {
    val context = LocalContext.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = GlanceModifier.width(nameWidth).padding(end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = habit.name,
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(color = TextColor, fontSize = (13f + (cellSize.value - 20f) / 7f).coerceIn(13f, 18f).sp),
                maxLines = 1,
            )
            if (nameWidth >= 105.dp) {
                Text(
                    context.getString(R.string.widget_streak, habit.currentStreak(today)),
                    modifier = GlanceModifier.padding(start = 4.dp),
                    style = TextStyle(color = LabelColor, fontSize = 11.sp),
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
                    if (showDayInCell) {
                        Text(
                            WeekdayLabels[date.dayOfWeek.value - 1],
                            style = TextStyle(
                                color = FixedColorProvider(
                                    if (checked) Color.White else Color(0xFF2E7D32),
                                ),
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
