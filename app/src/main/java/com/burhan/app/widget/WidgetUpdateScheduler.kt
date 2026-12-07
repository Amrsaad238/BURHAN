package com.burhan.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * - Chain: a one-time job that fires right after each prayer time, redraws the widget and schedules the next one.
 * - Safety net: a 6-hourly periodic job that restarts the chain if the system ever dropped it.
 * WorkManager survives reboots. Timing is "about then" (the system may delay a job a few minutes in Doze);
 * the widget always works out the next prayer from the real clock when it draws, so it is never wrong, only briefly late.
 */
object WidgetUpdateScheduler {
    private const val CHAIN = "prayer_widget_chain"
    private const val SAFETY_NET = "prayer_widget_safety_net"
    private const val AFTER_PRAYER_MS = 5_000L
    private const val MIN_DELAY_MS = 30_000L
    private const val RETRY_DELAY_MS = 15 * 60_000L

    /** Start (or keep) the chain and the safety net. Never resets a chain that is already waiting. */
    fun ensureScheduled(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        workManager.enqueueUniquePeriodicWork(
            SAFETY_NET,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WidgetUpdateWorker>(6, TimeUnit.HOURS).build(),
        )
        workManager.enqueueUniqueWork(
            CHAIN,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build(),
        )
    }

    /** Called when the app starts: only does anything if a widget is actually placed. */
    fun ensureScheduledIfWidgetPresent(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PrayerWidgetReceiver::class.java))
        if (ids.isNotEmpty()) ensureScheduled(context)
    }

    /** Schedules the next redraw for [nextPrayerMillis]; null (unknown) retries in 15 minutes. */
    fun scheduleNext(context: Context, nextPrayerMillis: Long?) {
        val delay = if (nextPrayerMillis == null) {
            RETRY_DELAY_MS
        } else {
            (nextPrayerMillis - System.currentTimeMillis() + AFTER_PRAYER_MS).coerceAtLeast(MIN_DELAY_MS)
        }
        val request = OneTimeWorkRequestBuilder<WidgetUpdateWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(CHAIN, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        workManager.cancelUniqueWork(CHAIN)
        workManager.cancelUniqueWork(SAFETY_NET)
    }
}
