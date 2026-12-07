package com.burhan.app.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.burhan.app.work.PrayerTimeUpdateWorker

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            ACTION_EXACT_ALARM_PERMISSION_CHANGED -> {
                val app = context.applicationContext
                PrayerTimeUpdateWorker.enqueueNow(app)
                PrayerTimeUpdateWorker.ensurePeriodic(app)
            }
        }
    }

    private companion object {
        // بيتبعت لما المستخدم يمنح/يسحب صلاحية Exact Alarm (التنبيهات بتتمسح عند السحب)
        const val ACTION_EXACT_ALARM_PERMISSION_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    }
}
