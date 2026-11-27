package com.devjhawar.myhabits.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.await
import androidx.work.workDataOf
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

private const val WORK_NAME = "habit-widget-midnight-refresh"
private const val REVISION = "revision"
private val ScheduleLock = Any()

internal fun ensureWidgetMidnightRefresh(context: Context, reset: Boolean = false) {
    synchronized(ScheduleLock) {
        if (habitWidgetIds(context).isEmpty()) return
        val preferences = context.getSharedPreferences(WORK_NAME, Context.MODE_PRIVATE)
        val revision = preferences.getLong(REVISION, 0)
        if (reset) {
            preferences.edit().putLong(REVISION, revision + 1).apply()
            enqueueMidnightRefresh(context, revision + 1, ExistingWorkPolicy.REPLACE)
        } else {
            enqueueMidnightRefresh(context, revision, ExistingWorkPolicy.KEEP)
        }
    }
}

internal fun cancelWidgetMidnightRefresh(context: Context) {
    synchronized(ScheduleLock) {
        if (habitWidgetIds(context).isNotEmpty()) return
        val preferences = context.getSharedPreferences(WORK_NAME, Context.MODE_PRIVATE)
        preferences.edit().putLong(REVISION, preferences.getLong(REVISION, 0) + 1).apply()
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}

private fun enqueueMidnightRefresh(context: Context, revision: Long, policy: ExistingWorkPolicy): Operation {
    val now = ZonedDateTime.now()
    val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
    val request = OneTimeWorkRequestBuilder<WidgetMidnightWorker>()
        .setInitialDelay(Duration.between(now, midnight).toMillis() + 1, TimeUnit.MILLISECONDS)
        .setInputData(workDataOf(REVISION to revision))
        .build()
    return WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
}

class WidgetMidnightWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        return try {
            refreshWidgets(context)
            val next = synchronized(ScheduleLock) {
                val revision = context.getSharedPreferences(WORK_NAME, Context.MODE_PRIVATE).getLong(REVISION, 0)
                if (inputData.getLong(REVISION, -1) == revision && habitWidgetIds(context).isNotEmpty()) {
                    enqueueMidnightRefresh(context, revision, ExistingWorkPolicy.APPEND_OR_REPLACE)
                } else {
                    null
                }
            }
            next?.await()
            Result.success()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
