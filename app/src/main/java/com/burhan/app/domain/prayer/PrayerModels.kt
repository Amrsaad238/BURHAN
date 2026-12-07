package com.burhan.app.domain.prayer

import androidx.annotation.StringRes
import com.burhan.app.R
import java.util.Locale

enum class PrayerType(@StringRes val labelRes: Int, val isPrayer: Boolean) {
    FAJR(R.string.prayer_fajr, true),
    SUNRISE(R.string.prayer_sunrise, false),
    DHUHR(R.string.prayer_dhuhr, true),
    ASR(R.string.prayer_asr, true),
    MAGHRIB(R.string.prayer_maghrib, true),
    ISHA(R.string.prayer_isha, true),
}

/** All six times of one calendar day, as epoch milliseconds. [dateKey] is ISO yyyy-MM-dd. */
data class DayTimes(
    val dateKey: String,
    val fajr: Long,
    val sunrise: Long,
    val dhuhr: Long,
    val asr: Long,
    val maghrib: Long,
    val isha: Long,
) {
    fun timeOf(type: PrayerType): Long = when (type) {
        PrayerType.FAJR -> fajr
        PrayerType.SUNRISE -> sunrise
        PrayerType.DHUHR -> dhuhr
        PrayerType.ASR -> asr
        PrayerType.MAGHRIB -> maghrib
        PrayerType.ISHA -> isha
    }
}

/**
 * Where the times are calculated for. [name] is the city name (empty when [isDevice], the UI then shows
 * "your current location"). Coordinates are rounded to 2 decimals (~1 km) for calculation and caching,
 * so the same place always maps to the same cache row.
 */
data class PrayerLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val isDevice: Boolean = false,
) {
    val roundedLatitude: Double get() = round2(latitude)
    val roundedLongitude: Double get() = round2(longitude)
    val cacheId: String get() = String.format(Locale.US, "%.2f,%.2f", roundedLatitude, roundedLongitude)

    private fun round2(value: Double): Double = Math.round(value * 100.0) / 100.0
}

data class NextPrayer(val type: PrayerType, val timeMillis: Long, val isTomorrow: Boolean)

object NextPrayerFinder {
    /**
     * Next of the five prayers (sunrise is not a prayer) after [nowMillis]. After Isha it is tomorrow's Fajr.
     * Returns null only if the data is already stale (both days are in the past); callers refresh and retry.
     */
    fun find(today: DayTimes, tomorrow: DayTimes?, nowMillis: Long): NextPrayer? {
        for (type in PrayerType.entries) {
            if (!type.isPrayer) continue
            val time = today.timeOf(type)
            if (time > nowMillis) return NextPrayer(type, time, isTomorrow = false)
        }
        if (tomorrow != null && tomorrow.fajr > nowMillis) {
            return NextPrayer(PrayerType.FAJR, tomorrow.fajr, isTomorrow = true)
        }
        return null
    }
}
