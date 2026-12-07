package com.burhan.app.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.burhan.app.data.preferences.PrayerConfig
import com.burhan.app.data.preferences.PrayerSettingsRepository
import com.burhan.app.domain.dnd.DndManager
import com.burhan.app.domain.prayer.AdhanPlayerService
import com.burhan.app.domain.prayer.BurhanBridge
import com.burhan.app.domain.prayer.Prayer
import com.burhan.app.domain.prayer.PrayerTimeScheduler
import com.burhan.app.notifications.PrayerNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(PrayerTimeScheduler.EXTRA_TYPE) ?: return
        val userId = intent.getStringExtra(PrayerTimeScheduler.EXTRA_USER) ?: return
        val prayer = Prayer.fromKey(intent.getStringExtra(PrayerTimeScheduler.EXTRA_PRAYER))
        val triggerAt = intent.getLongExtra(PrayerTimeScheduler.EXTRA_TRIGGER, 0L)
        val app = context.applicationContext

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                handle(app, type, userId, prayer, triggerAt)
            } catch (e: Exception) {
                Log.e(TAG, "Alarm handling failed: $type", e)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(ctx: Context, type: String, userId: String, prayer: Prayer?, triggerAt: Long) {
        // تنبيه قديم لحساب تاني أو بعد تسجيل الخروج → يتتجاهل
        val currentUser = BurhanBridge.currentUserId(ctx)
        if (currentUser == null || currentUser != userId) return

        val now = System.currentTimeMillis()
        val isPrayerType = type == PrayerTimeScheduler.TYPE_PRE ||
            type == PrayerTimeScheduler.TYPE_ADHAN ||
            type == PrayerTimeScheduler.TYPE_IQAMAH
        if (isPrayerType) {
            if (prayer == null) return
            if (triggerAt > 0 && now - triggerAt > MAX_LATE_MS) return // اتأخر أوي، مفيش معنى لأذان متأخر
        }

        val repo = PrayerSettingsRepository(ctx)
        val notifications = PrayerNotificationManager(ctx)
        val dndManager = DndManager(ctx)
        val scheduler = PrayerTimeScheduler(ctx)

        when (type) {
            PrayerTimeScheduler.TYPE_PRE -> {
                val p = prayer ?: return
                val cfg = repo.prayerConfigOnce(userId, p)
                if (cfg.preAdhanMinutes > 0) notifications.showPreAdhan(p, cfg.preAdhanMinutes)
            }

            PrayerTimeScheduler.TYPE_ADHAN -> {
                val p = prayer ?: return
                val cfg = repo.prayerConfigOnce(userId, p)
                if (cfg.adhanEnabled) {
                    val played = cfg.adhanSound == PrayerConfig.SOUND_FULL &&
                        AdhanPlayerService.start(ctx, p)
                    // مفيش ملف صوتي / اختار إشعار فقط / الخدمة فشلت → إشعار + اهتزاز + نص الأذان
                    if (!played) notifications.showAdhanAlert(p)
                } else if (cfg.notifyAtPrayer) {
                    notifications.showPrayerTime(p)
                }
            }

            PrayerTimeScheduler.TYPE_IQAMAH -> {
                val p = prayer ?: return
                val cfg = repo.prayerConfigOnce(userId, p)
                if (cfg.notifyAtIqamah) notifications.showIqamah(p)
                val dnd = repo.dndConfigOnce(userId)
                if (dnd.autoDnd && dndManager.isPolicyAccessGranted()) {
                    dndManager.enableDndForDuration(userId, dnd.dndDurationMinutes)
                }
            }

            PrayerTimeScheduler.TYPE_DND_OFF -> {
                val dnd = repo.dndConfigOnce(userId)
                dndManager.reconcile(dnd.isSleepWindowActive(now), dnd.autoDnd, now)
            }

            PrayerTimeScheduler.TYPE_SLEEP_ON -> {
                val dnd = repo.dndConfigOnce(userId)
                if (dnd.sleepDnd && dndManager.isPolicyAccessGranted()) dndManager.enableDnd()
                scheduler.scheduleSleepAlarms(userId, dnd) // يجهّز تكرار بكره
            }

            PrayerTimeScheduler.TYPE_SLEEP_OFF -> {
                val dnd = repo.dndConfigOnce(userId)
                dndManager.reconcile(dnd.isSleepWindowActive(now), dnd.autoDnd, now)
                scheduler.scheduleSleepAlarms(userId, dnd)
            }
        }
    }

    private companion object {
        const val TAG = "PrayerAlarmReceiver"
        const val MAX_LATE_MS = 10 * 60_000L
    }
}
