package com.burhan.app.domain.prayer

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerLogicTest {

    private val today = DayTimes("2026-12-07", fajr = 100, sunrise = 200, dhuhr = 300, asr = 400, maghrib = 500, isha = 600)
    private val tomorrow = DayTimes("2026-12-08", fajr = 1100, sunrise = 1200, dhuhr = 1300, asr = 1400, maghrib = 1500, isha = 1600)

    @Test
    fun nextPrayer_beforeFajr_isFajrToday() {
        val next = NextPrayerFinder.find(today, tomorrow, 50)
        assertEquals(PrayerType.FAJR, next?.type)
        assertFalse(next!!.isTomorrow)
    }

    @Test
    fun nextPrayer_skipsSunrise() {
        val next = NextPrayerFinder.find(today, tomorrow, 150)
        assertEquals(PrayerType.DHUHR, next?.type)
        assertEquals(300L, next?.timeMillis)
    }

    @Test
    fun nextPrayer_afterIsha_isTomorrowFajr() {
        val next = NextPrayerFinder.find(today, tomorrow, 650)
        assertEquals(PrayerType.FAJR, next?.type)
        assertTrue(next!!.isTomorrow)
        assertEquals(1100L, next.timeMillis)
    }

    @Test
    fun nextPrayer_staleData_isNull() {
        assertNull(NextPrayerFinder.find(today, tomorrow, 5000))
    }

    @Test
    fun cities_haveUniqueIds_andValidDefault() {
        val ids = PrayerCities.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals("6 أكتوبر", PrayerCities.default.name)
        assertEquals(PrayerCities.default, PrayerCities.byId("unknown-id"))
        PrayerCities.all.forEach {
            assertTrue(it.latitude in 22.0..32.0)
            assertTrue(it.longitude in 24.0..37.0)
        }
    }

    @Test
    fun resolver_usesDeviceOnlyWhenAutoOnAndFixExists() {
        val device = PrayerLocationResolver.resolve("cairo", true, 30.1, 31.3)
        assertTrue(device.isDevice)
        val noFix = PrayerLocationResolver.resolve("cairo", true, null, null)
        assertFalse(noFix.isDevice)
        assertEquals("القاهرة", noFix.name)
        val off = PrayerLocationResolver.resolve("aswan", false, 30.1, 31.3)
        assertFalse(off.isDevice)
        assertEquals("أسوان", off.name)
    }

    @Test
    fun cacheId_isRoundedToTwoDecimals() {
        val october = PrayerCities.toLocation(PrayerCities.default)
        assertEquals("29.93,30.92", october.cacheId)
        assertEquals(october.cacheId, PrayerLocation("", 29.9301, 30.9199, true).cacheId)
    }

    @Test
    fun calculator_giveOrderedTimes_forOctober6() {
        val city = PrayerCities.default
        val day = PrayerCalculator.compute(LocalDate.of(2026, 12, 7), city.latitude, city.longitude)
        assertEquals("2026-12-07", day.dateKey)
        assertTrue(day.fajr < day.sunrise)
        assertTrue(day.sunrise < day.dhuhr)
        assertTrue(day.dhuhr < day.asr)
        assertTrue(day.asr < day.maghrib)
        assertTrue(day.maghrib < day.isha)
        // Solar noon in Giza in December is around 09:50 UTC (11:50 local winter time).
        val dhuhrUtcHour = Instant.ofEpochMilli(day.dhuhr).atZone(ZoneOffset.UTC).hour
        assertNotNull(dhuhrUtcHour)
        assertTrue(dhuhrUtcHour in 9..10)
    }
}
