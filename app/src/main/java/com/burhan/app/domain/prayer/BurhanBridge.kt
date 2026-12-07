package com.burhan.app.domain.prayer

import android.content.Context
import com.burhan.app.BurhanApp
import kotlinx.coroutines.flow.first
import java.time.LocalDate

data class PrayerSlot(val prayer: Prayer, val timeMillis: Long)

/** نقطة الربط الوحيدة مع المرحلة 1 و2 (SessionStore + PrayerRepository الحقيقيين). */
object BurhanBridge {

    private fun container(context: Context) =
        (context.applicationContext as BurhanApp).container

    suspend fun currentUserId(context: Context): String? =
        container(context).sessionStore.currentUserId.first()

    suspend fun prayerTimes(context: Context, userId: String, date: LocalDate): List<PrayerSlot> {
        val c = container(context)
        val location = c.settingsFor(userId).prayerPrefs.first().toLocation()
        val day = c.prayerRepository.getDay(date, location)
        return listOf(
            PrayerSlot(Prayer.FAJR, day.fajr),
            PrayerSlot(Prayer.DHUHR, day.dhuhr),
            PrayerSlot(Prayer.ASR, day.asr),
            PrayerSlot(Prayer.MAGHRIB, day.maghrib),
            PrayerSlot(Prayer.ISHA, day.isha),
        ).sortedBy { it.timeMillis }
    }
}
