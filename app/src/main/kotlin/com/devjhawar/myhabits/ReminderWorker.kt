package com.devjhawar.myhabits

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.await
import androidx.work.workDataOf
import com.devjhawar.myhabits.data.AppPreferences
import com.devjhawar.myhabits.data.HabitRepository
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val ReminderWork = "daily_habit_reminder"
private const val ChannelId = "habit_reminders"
private const val NotificationId = 1
private const val ScheduleKey = "schedule"
private const val DateKey = "date"
private val ReminderLock = Any()

internal fun configureReminder(context: Context, enabled: Boolean? = null, time: LocalTime? = null) {
    synchronized(ReminderLock) {
        val preferences = AppPreferences(context)
        if (enabled != null) preferences.reminderEnabled = enabled
        if (time != null) preferences.reminderTime = time
        if (preferences.reminderEnabled) {
            createReminderChannel(context)
            val schedule = UUID.randomUUID().toString()
            preferences.reminderSchedule = schedule
            enqueueReminder(context, schedule, preferences.reminderTime, ExistingWorkPolicy.REPLACE)
        } else if (preferences.reminderSchedule != null) {
            preferences.reminderSchedule = null
            WorkManager.getInstance(context).cancelUniqueWork(ReminderWork)
            context.getSystemService(NotificationManager::class.java)?.cancel(NotificationId)
        }
    }
}

internal fun ensureReminderScheduled(context: Context) {
    synchronized(ReminderLock) {
        val preferences = AppPreferences(context)
        if (!preferences.reminderEnabled) return
        val schedule = preferences.reminderSchedule
        if (schedule == null) {
            configureReminder(context)
        } else {
            enqueueReminder(context, schedule, preferences.reminderTime, ExistingWorkPolicy.KEEP)
        }
    }
}

class ReminderClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            ensureReminderScheduled(context)
        } else {
            configureReminder(context)
        }
    }
}

class ReminderWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val context = applicationContext
        val schedule = inputData.getString(ScheduleKey) ?: return@withContext Result.failure()
        val nextReminder = synchronized(ReminderLock) {
            val preferences = AppPreferences(context)
            if (!preferences.reminderEnabled || preferences.reminderSchedule != schedule) {
                return@withContext Result.success()
            }
            val today = ZonedDateTime.now().toLocalDate().toString()
            if (today == inputData.getString(DateKey) && today != preferences.lastReminderDate) {
                val pending = HabitRepository.getInstance(context).habits.value
                    .filter { today !in it.checkedDates }
                    .map { it.name }
                if (pending.isNotEmpty() && postReminder(context, pending)) {
                    preferences.lastReminderDate = today
                }
            }
            enqueueReminder(context, schedule, preferences.reminderTime, ExistingWorkPolicy.APPEND_OR_REPLACE)
        }
        try {
            nextReminder.await()
            Result.success()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

private fun enqueueReminder(context: Context, schedule: String, time: LocalTime, policy: ExistingWorkPolicy): Operation {
    val now = ZonedDateTime.now()
    val today = now.toLocalDate()
    val todayAtTime = today.atTime(time).atZone(now.zone)
    val next = if (todayAtTime.isAfter(now)) todayAtTime else today.plusDays(1).atTime(time).atZone(now.zone)
    val request = OneTimeWorkRequestBuilder<ReminderWorker>()
        .setInitialDelay(Duration.between(now, next).toMillis() + 1, TimeUnit.MILLISECONDS)
        .setInputData(workDataOf(ScheduleKey to schedule, DateKey to next.toLocalDate().toString()))
        .build()
    return WorkManager.getInstance(context).enqueueUniqueWork(ReminderWork, policy, request)
}

private fun createReminderChannel(context: Context) {
    val channel = NotificationChannel(
        ChannelId,
        context.getString(R.string.daily_reminder),
        NotificationManager.IMPORTANCE_DEFAULT,
    )
    context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
}

internal fun canPostNotifications(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private fun postReminder(context: Context, pending: List<String>): Boolean {
    val manager = context.getSystemService(NotificationManager::class.java) ?: return false
    if (!canPostNotifications(context) || !manager.areNotificationsEnabled()) return false
    createReminderChannel(context)
    val openApp = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    val click = PendingIntent.getActivity(context, 0, openApp, PendingIntent.FLAG_IMMUTABLE)
    val title = context.resources.getQuantityString(R.plurals.reminder_notification_title, pending.size, pending.size)
    val names = pending.joinToString(" · ")
    val notification = Notification.Builder(context, ChannelId)
        .setSmallIcon(R.drawable.ic_reminder)
        .setColor(context.getColor(R.color.dayform_cobalt))
        .setContentTitle(title)
        .setContentText(names)
        .setStyle(Notification.BigTextStyle().bigText(names))
        .setContentIntent(click)
        .setAutoCancel(true)
        .build()
    return try {
        manager.notify(NotificationId, notification)
        true
    } catch (_: SecurityException) {
        false
    }
}
