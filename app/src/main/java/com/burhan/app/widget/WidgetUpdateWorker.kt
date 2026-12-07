package com.burhan.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException

/**
 * Redraws the widget and schedules itself for the moment the next prayer arrives, so the widget changes
 * to the following prayer right after each one passes. Also runs as a 6-hourly safety net.
 */
class WidgetUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        var nextAt: Long? = null
        try {
            nextAt = WidgetDataLoader.load(applicationContext)?.nextTimeMillis
            PrayerWidget().updateAll(applicationContext)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Fall through: nextAt stays as it was, and the chain retries later instead of dying.
        }
        WidgetUpdateScheduler.scheduleNext(applicationContext, nextAt)
        return Result.success()
    }
}
