package com.burhan.app.domain.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.time.LocalDate

/** Offline calculation with the Adhan library, Egyptian General Authority of Survey method. */
object PrayerCalculator {
    fun compute(date: LocalDate, latitude: Double, longitude: Double): DayTimes {
        val params = CalculationMethod.EGYPTIAN.parameters
        params.madhab = Madhab.SHAFI // standard Asr (shadow = object length)
        val times = PrayerTimes(
            Coordinates(latitude, longitude),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            params,
        )
        return DayTimes(
            dateKey = date.toString(),
            fajr = times.fajr.time,
            sunrise = times.sunrise.time,
            dhuhr = times.dhuhr.time,
            asr = times.asr.time,
            maghrib = times.maghrib.time,
            isha = times.isha.time,
        )
    }
}
