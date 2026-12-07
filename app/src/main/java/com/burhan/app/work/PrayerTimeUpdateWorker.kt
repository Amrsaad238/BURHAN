package com.burhan.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.burhan.app.data.preferences.PrayerSettingsRepository
import com.burhan.app.domain.dnd.DndManager
import com.burhan.app.domain.prayer.BurhanBridge
import com.burhan.app.domain.prayer.PrayerTimeScheduler
import java.util.concurrent.TimeUnit

class PrayerTimeUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val scheduler = PrayerTimeScheduler(ctx)
        val dndManager = DndManager(ctx)
        val userId = BurhanBridge.currentUserId(ctx)

        if (userId == null) { // مفيش حساب مسجّل → نظّف كل حاجة
            scheduler.cancelAll()
            dndManager.reconcile(sleepWindowActive = false, prayerDndEnabled = false)
            return Result.success()
        }

        return try {
            scheduler.scheduleAll(userId)
            val dnd = PrayerSettingsRepository(ctx).dndConfigOnce(userId)
            val sleepActive = dnd.isSleepWindowActive()
            if (sleepActive && dndManager.isPolicyAccessGranted()) dndManager.enableDnd()
            dndManager.reconcile(sleepActive, dnd.autoDnd)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_NOW = "burhan_prayer_reschedule"
        private const val UNIQUE_PERIODIC = "burhan_prayer_periodic"

        /** يعيد الجدولة فوراً (بعد تغيير إعدادات، تسجيل دخول، منح صلاحية، إلخ). */
        fun enqueueNow(context: Context) {
            val req = OneTimeWorkRequestBuilder<PrayerTimeUpdateWorker>().build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(UNIQUE_NOW, ExistingWorkPolicy.REPLACE, req)
        }

        /** تحديث دوري كل 6 ساعات عشان اليوم الجاي يتجدول دايماً. */
        fun ensurePeriodic(context: Context) {
            val req = PeriodicWorkRequestBuilder<PrayerTimeUpdateWorker>(6, TimeUnit.HOURS).build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(UNIQUE_PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, req)
        }

        fun cancelWork(context: Context) {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(UNIQUE_NOW)
            wm.cancelUniqueWork(UNIQUE_PERIODIC)
        }
    }
}
