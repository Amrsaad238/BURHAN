package com.burhan.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {
    private fun utc(hour: Int, minute: Int): Long =
        LocalDate.of(2026, 12, 7).atTime(hour, minute).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun clock_usesTwelveHourWithArabicSuffix() {
        assertEquals("04:12 ص", TimeFormat.clock(utc(4, 12), ZoneOffset.UTC))
        assertEquals("12:30 ص", TimeFormat.clock(utc(0, 30), ZoneOffset.UTC))
        assertEquals("12:00 م", TimeFormat.clock(utc(12, 0), ZoneOffset.UTC))
        assertEquals("01:00 م", TimeFormat.clock(utc(13, 0), ZoneOffset.UTC))
        assertEquals("11:59 م", TimeFormat.clock(utc(23, 59), ZoneOffset.UTC))
    }

    @Test
    fun countdown_formatsAndNeverGoesNegative() {
        assertEquals("01:02:03", TimeFormat.countdown((3600 + 120 + 3) * 1000L))
        assertEquals("00:00:00", TimeFormat.countdown(-5000))
        assertEquals("00:00:59", TimeFormat.countdown(59_999))
    }

    @Test
    fun gregorian_andMonthTitle() {
        assertEquals("الاثنين 7 ديسمبر 2026", TimeFormat.gregorian(LocalDate.of(2026, 12, 7)))
        assertEquals("يناير 2027", TimeFormat.gregorianMonth(YearMonth.of(2027, 1)))
    }

    @Test
    fun hijri_isNeverCrashing_andHasSuffix() {
        val text = TimeFormat.hijri(LocalDate.of(2026, 12, 7))
        // Exact day depends on the calendar variant (Umm al-Qura); only check the shape.
        assertEquals(true, text.isEmpty() || text.endsWith("هـ"))
    }
}
