package com.burhan.app.domain.prayer

import android.content.Context
import com.burhan.app.domain.dnd.DndManager
import com.burhan.app.work.PrayerTimeUpdateWorker

object PrayerSystem {

    /** بتتنادى من BurhanApp لما يظهر حساب مسجّل (دخول أو فتح التطبيق). */
    fun onLogin(context: Context) {
        PrayerTimeUpdateWorker.ensurePeriodic(context)
        PrayerTimeUpdateWorker.enqueueNow(context)
    }

    /** بتتنادى لما الحساب يخرج: بتلغي كل التنبيهات وبترجّع الهدوء لو إحنا شغّلناه. */
    fun onLogout(context: Context) {
        val app = context.applicationContext
        PrayerTimeUpdateWorker.cancelWork(app)
        PrayerTimeScheduler(app).cancelAll()
        AdhanPlayerService.stop(app)
        DndManager(app).reconcile(sleepWindowActive = false, prayerDndEnabled = false)
    }
}
