package com.burhan.app.domain.dnd

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import com.burhan.app.domain.prayer.PrayerTimeScheduler

/**
 * بيفعّل الهدوء بس لو الوضع الحالي "عادي"، ويفتكر إحنا اللي شغّلناه ولا المستخدم.
 * يرجّع الوضع الأصلي بعد الصلاة، ومبيلمسش هدوء المستخدم نفسه.
 */
class DndManager(context: Context) {

    private val appContext = context.applicationContext
    private val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isPolicyAccessGranted(): Boolean = nm.isNotificationPolicyAccessGranted

    fun openPolicyAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }

    fun isOwned(): Boolean = prefs.getBoolean(KEY_OWNED, false)

    fun dndUntil(): Long = prefs.getLong(KEY_UNTIL, 0L)

    /** @return true لو الهدوء شغّال بسببنا (جديد أو كان شغال بسببنا). */
    fun enableDnd(): Boolean {
        if (!isPolicyAccessGranted()) {
            Log.w(TAG, "Policy access not granted")
            return false
        }
        if (isOwned()) return true
        val current = nm.currentInterruptionFilter
        val isNormal = current == NotificationManager.INTERRUPTION_FILTER_ALL ||
            current == NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        if (!isNormal) return false // المستخدم عنده هدوء شغال أصلاً، منلمسوش
        prefs.edit()
            .putBoolean(KEY_OWNED, true)
            .putInt(KEY_PREV, NotificationManager.INTERRUPTION_FILTER_ALL)
            .commit()
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        return true
    }

    fun disableDnd() {
        if (!isOwned()) return
        if (isPolicyAccessGranted()) {
            val prev = prefs.getInt(KEY_PREV, NotificationManager.INTERRUPTION_FILTER_ALL)
            nm.setInterruptionFilter(prev)
        }
        prefs.edit().putBoolean(KEY_OWNED, false).putLong(KEY_UNTIL, 0L).commit()
    }

    /** يفعّل الهدوء دلوقتي ويجدول منبّه دقيق يرجّعه بعد [durationMinutes]. */
    fun enableDndForDuration(userId: String, durationMinutes: Int): Boolean {
        if (!enableDnd()) return false
        val until = System.currentTimeMillis() + durationMinutes * 60_000L
        prefs.edit().putLong(KEY_UNTIL, until).commit()
        PrayerTimeScheduler(appContext).scheduleDndOff(userId, until)
        return true
    }

    /**
     * يقرر يقفل الهدوء ولا لأ:
     * - لسه فيه مدة صلاة شغالة → يسيبه.
     * - داخل ساعات النوم → يسيبه.
     * - غير كده → يرجّع الوضع الأصلي.
     */
    fun reconcile(
        sleepWindowActive: Boolean,
        prayerDndEnabled: Boolean,
        now: Long = System.currentTimeMillis()
    ) {
        if (!isOwned()) return
        val until = dndUntil()
        val prayerActive = prayerDndEnabled && until > now
        if (until != 0L && !prayerActive) prefs.edit().putLong(KEY_UNTIL, 0L).commit()
        if (prayerActive || sleepWindowActive) return
        disableDnd()
    }

    private companion object {
        const val TAG = "DndManager"
        const val PREFS = "burhan_dnd_state"
        const val KEY_OWNED = "owned"
        const val KEY_PREV = "prev_filter"
        const val KEY_UNTIL = "until"
    }
}
