package com.devjhawar.myhabits.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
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
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.devjhawar.myhabits.MainActivity
import com.devjhawar.myhabits.R
import com.devjhawar.myhabits.data.Habit
import com.devjhawar.myhabits.data.HabitRepository
import com.devjhawar.myhabits.ui.FullDate
import com.devjhawar.myhabits.ui.HabitColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val HabitIdKey = ActionParameters.Key<String>("habitId")
private val DateKey = ActionParameters.Key<String>("date")
private val WidgetColors = ColorProviders(light = HabitColors, dark = HabitColors)
private val WeekdayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
private val WidgetUpdateScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

internal fun requestWidgetUpdate(context: Context) {
    val appContext = context.applicationContext
    WidgetUpdateScope.launch { HabitWidget().updateAll(appContext) }
}

class HabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = HabitWidget()
}

class HabitWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = HabitRepository.getInstance(context)
        provideContent {
            val habits by repository.habits.collectAsState()
            GlanceTheme(colors = WidgetColors) { HabitWidgetContent(habits) }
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
        if (HabitRepository.getInstance(context).toggleDate(habitId, date)) {
            HabitWidget().updateAll(context)
        }
    }
}

@Composable
private fun HabitWidgetContent(habits: List<Habit>) {
    val context = LocalContext.current
    val widgetSize = LocalSize.current
    val availableRowHeight = widgetSize.height - 56.dp
    val rowCount = (availableRowHeight.value / 18f).toInt().coerceIn(1, 5)
    val rowHeight = (availableRowHeight / rowCount).coerceIn(18.dp, 29.dp)
    val columnWidth = ((widgetSize.width - 16.dp - 64.dp) / 7).coerceIn(16.dp, 30.dp)
    val squareSize = minOf(columnWidth - 4.dp, rowHeight - 3.dp)
    val monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val week = List(7) { index -> monday.plusDays(index.toLong()) }
    val textColor = GlanceTheme.colors.onSurface
    val labelColor = GlanceTheme.colors.onSurfaceVariant

    Column(
        modifier = GlanceModifier.fillMaxSize()
            .appWidgetBackground()
            .background(ImageProvider(R.drawable.widget_background))
            .cornerRadius(16.dp)
            .padding(8.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(22.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.habits_title),
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Image(
                provider = ImageProvider(R.drawable.ic_widget_open),
                contentDescription = null,
                modifier = GlanceModifier.size(18.dp),
            )
        }
        Spacer(GlanceModifier.height(2.dp))
        Row(modifier = GlanceModifier.fillMaxWidth().height(14.dp)) {
            Spacer(GlanceModifier.defaultWeight())
            for (label in WeekdayLabels) {
                Box(
                    modifier = GlanceModifier.width(columnWidth).height(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = TextStyle(color = labelColor, fontSize = 10.sp), maxLines = 1)
                }
            }
        }
        Spacer(GlanceModifier.height(2.dp))
        if (habits.isEmpty()) {
            Text(
                text = context.getString(R.string.no_habits),
                style = TextStyle(color = labelColor, fontSize = 12.sp),
                maxLines = 1,
            )
        }
        for (habit in habits.take(rowCount)) {
            WidgetHabitRow(habit, week, rowHeight, columnWidth, squareSize)
        }
    }
}

@Composable
private fun WidgetHabitRow(habit: Habit, week: List<LocalDate>, rowHeight: Dp, columnWidth: Dp, squareSize: Dp) {
    val context = LocalContext.current

    Row(
        modifier = GlanceModifier.fillMaxWidth().height(rowHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = habit.name,
            modifier = GlanceModifier.defaultWeight().padding(end = 6.dp),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
            maxLines = 1,
        )
        for (date in week) {
            val isoDate = date.toString()
            val checked = isoDate in habit.checkedDates
            val description = context.getString(
                R.string.widget_day_description,
                habit.name,
                date.format(FullDate),
                context.getString(if (checked) R.string.checked else R.string.unchecked),
            )
            Box(
                modifier = GlanceModifier.width(columnWidth).height(rowHeight)
                    .semantics { contentDescription = description }
                    .clickable(
                        actionRunCallback<ToggleHabitDateAction>(
                            actionParametersOf(HabitIdKey to habit.id, DateKey to isoDate),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val background = if (checked) R.drawable.widget_cell_checked else R.drawable.widget_cell_unchecked
                Box(
                    modifier = GlanceModifier.size(squareSize)
                        .background(ImageProvider(background))
                        .cornerRadius(4.dp),
                ) {}
            }
        }
    }
}
