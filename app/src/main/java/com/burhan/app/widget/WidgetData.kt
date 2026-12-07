package com.burhan.app.widget

import android.content.Context
import com.burhan.app.BurhanApp
import com.burhan.app.domain.prayer.NextPrayerFinder
import com.burhan.app.domain.prayer.PrayerLocation
import com.burhan.app.domain.prayer.PrayerType
import com.burhan.app.domain.prayer.PrayerLocationResolver
import com.burhan.app.domain.prayer.PrayerCities
import com.burhan.app.util.TimeFormat
import kotlinx.coroutines.flow.first
import java.time.LocalDate

data class WidgetData(
    val nextLabel: String,
    val nextTime: String,
    val nextTimeMillis: Long,
    val isTomorrow: Boolean,
    val placeName: String,
    val today: List<Pair<String, String>>, // short label -> "hh:mm"
)

object WidgetDataLoader {
    /**
     * Reads the signed-in account's saved place (or 6 أكتوبر when nobody is signed in), takes the times from
     * Room/Adhan and works out the next prayer *now*. Uses only the last known device location: a widget
     * never asks for location permission or runs location code in the background.
     */
    suspend fun load(context: Context): WidgetData? {
        val container = (context.applicationContext as BurhanApp).container
        val userId = container.sessionStore.currentUserId.first()
        val location: PrayerLocation = if (userId != null) {
            container.settingsFor(userId).prayerPrefs.first().toLocation()
        } else {
            PrayerLocationResolver.resolve(PrayerCities.DEFAULT_ID, false, null, null)
        }

        val now = System.currentTimeMillis()
        val date = LocalDate.now()
        val today = container.prayerRepository.getDay(date, location)
        val tomorrow = container.prayerRepository.getDay(date.plusDays(1), location)
        val next = NextPrayerFinder.find(today, tomorrow, now) ?: return null

        val appContext = context.applicationContext
        val rows = PrayerType.entries
            .filter { it.isPrayer }
            .map { appContext.getString(it.labelRes) to TimeFormat.clock(today.timeOf(it)).substringBefore(' ') }

        return WidgetData(
            nextLabel = appContext.getString(next.type.labelRes),
            nextTime = TimeFormat.clock(next.timeMillis),
            nextTimeMillis = next.timeMillis,
            isTomorrow = next.isTomorrow,
            placeName = if (location.isDevice) appContext.getString(com.burhan.app.R.string.location_current) else location.name,
            today = rows,
        )
    }
}
