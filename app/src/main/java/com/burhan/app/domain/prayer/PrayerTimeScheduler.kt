package com.burhan.app.domain.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.burhan.app.data.preferences.DndConfig
import com.burhan.app.data.preferences.PrayerSettingsRepository
import com.burhan.app.receivers.PrayerAlarmReceiver
import java.time.LocalDate
import java.util.Calendar

class PrayerTimeScheduler(context: Context) {

    private val ctx = context.applicationContext
    private val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) am.canScheduleExactAlarms() else true

    /** يجدول النهارده وبكره من الصفر (أذان، قبل الصلاة، إقامة، ساعات النوم). */
    suspend fun scheduleAll(userId: String) {
        cancelPrayerAndSleep()
        val repo = PrayerSettingsRepository(ctx)
        val dnd = repo.dndConfigOnce(userId)

        val today = LocalDate.now()
        for (day in 0 until DAYS_AHEAD) {
            BurhanBridge.prayerTimes(ctx, userId, today.plusDays(day.toLong())).forEach { slot ->
                val cfg = repo.prayerConfigOnce(userId, slot.prayer)
                val adhanAt = slot.timeMillis
                val iqamahAt = adhanAt + cfg.iqamahDurationMinutes * 60_000L

                if (cfg.preAdhanMinutes > 0) {
                    schedule(day, slot.prayer, TYPE_PRE, adhanAt - cfg.preAdhanMinutes * 60_000L, userId)
                }
                if (cfg.adhanEnabled || cfg.notifyAtPrayer) {
                    schedule(day, slot.prayer, TYPE_ADHAN, adhanAt, userId)
                }
                if (cfg.notifyAtIqamah || dnd.autoDnd) {
                    schedule(day, slot.prayer, TYPE_IQAMAH, iqamahAt, userId)
                }
            }
        }
        scheduleSleepAlarms(userId, dnd)
    }

    fun scheduleSleepAlarms(userId: String, dnd: DndConfig) {
        cancelCode(RC_SLEEP_ON)
        cancelCode(RC_SLEEP_OFF)
        if (!dnd.sleepDnd) return
        val on = nextOccurrence(dnd.sleepStartMinutes)
        val off = nextOccurrence(dnd.sleepEndMinutes)
        setAlarm(on, pendingFor(RC_SLEEP_ON, TYPE_SLEEP_ON, null, userId, on))
        setAlarm(off, pendingFor(RC_SLEEP_OFF, TYPE_SLEEP_OFF, null, userId, off))
    }

    fun scheduleDndOff(userId: String, triggerAt: Long) {
        cancelCode(RC_DND_OFF)
        setAlarm(triggerAt, pendingFor(RC_DND_OFF, TYPE_DND_OFF, null, userId, triggerAt))
    }

    /** يلغي كل التنبيهات (تسجيل الخروج). */
    fun cancelAll() {
        cancelPrayerAndSleep()
        cancelCode(RC_DND_OFF)
    }

    // ---------- داخلي ----------
    private fun cancelPrayerAndSleep() {
        for (day in 0 until DAYS_AHEAD) {
            for (prayer in Prayer.values()) {
                for (typeIdx in 0..2) cancelCode(requestCode(day, prayer, typeIdx))
            }
        }
        cancelCode(RC_SLEEP_ON)
        cancelCode(RC_SLEEP_OFF)
    }

    private fun schedule(day: Int, prayer: Prayer, type: String, triggerAt: Long, userId: String) {
        if (triggerAt <= System.currentTimeMillis()) return
        val code = requestCode(day, prayer, typeIndex(type))
        setAlarm(triggerAt, pendingFor(code, type, prayer, userId, triggerAt))
    }

    private fun pendingFor(code: Int, type: String, prayer: Prayer?, userId: String, triggerAt: Long): PendingIntent {
        val intent = Intent(ctx, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, type)
            prayer?.let { putExtra(EXTRA_PRAYER, it.key) }
            putExtra(EXTRA_USER, userId)
            putExtra(EXTRA_TRIGGER, triggerAt)
        }
        return PendingIntent.getBroadcast(
            ctx, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun setAlarm(triggerAt: Long, pi: PendingIntent) {
        try {
            if (canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                // Fallback: المستخدم رفض Exact Alarm، التنبيه بيشتغل بدقة تقريبية (ممكن يتأخر دقائق)
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    private fun cancelCode(code: Int) {
        val existing = PendingIntent.getBroadcast(
            ctx, code, Intent(ctx, PrayerAlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            am.cancel(existing)
            existing.cancel()
        }
    }

    private fun nextOccurrence(minutesOfDay: Int): Long {
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
            set(Calendar.MINUTE, minutesOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (c.timeInMillis <= System.currentTimeMillis() + 1000) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    companion object {
        const val TYPE_PRE = "pre_adhan"
        const val TYPE_ADHAN = "adhan"
        const val TYPE_IQAMAH = "iqamah"
        const val TYPE_DND_OFF = "dnd_off"
        const val TYPE_SLEEP_ON = "sleep_on"
        const val TYPE_SLEEP_OFF = "sleep_off"

        const val EXTRA_TYPE = "type"
        const val EXTRA_PRAYER = "prayer_key"
        const val EXTRA_USER = "user_id"
        const val EXTRA_TRIGGER = "trigger_at"

        private const val DAYS_AHEAD = 2
        private const val RC_DND_OFF = 9100
        private const val RC_SLEEP_ON = 9101
        private const val RC_SLEEP_OFF = 9102

        /** ثابت ومختلف لكل (يوم، صلاة، نوع) — من غير hashCode. */
        fun requestCode(day: Int, prayer: Prayer, typeIdx: Int): Int =
            1000 + day * 100 + prayer.ordinal * 10 + typeIdx

        fun typeIndex(type: String): Int = when (type) {
            TYPE_PRE -> 0
            TYPE_ADHAN -> 1
            else -> 2
        }
    }
}
