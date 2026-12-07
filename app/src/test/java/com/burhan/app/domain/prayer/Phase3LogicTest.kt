package com.burhan.app.domain.prayer

import com.burhan.app.data.preferences.DndConfig
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3LogicTest {

    private fun millisAt(hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun prayerKeys_roundTrip() {
        Prayer.values().forEach { assertEquals(it, Prayer.fromKey(it.key)) }
        assertNull(Prayer.fromKey("sunrise"))
        assertNull(Prayer.fromKey(null))
    }

    @Test
    fun prayerNames_arabicAndEnglish() {
        assertEquals(Prayer.FAJR, Prayer.fromName("الفجر"))
        assertEquals(Prayer.DHUHR, Prayer.fromName("Dhuhr"))
        assertEquals(Prayer.ISHA, Prayer.fromName("العشاء"))
        assertNull(Prayer.fromName("الشروق"))
    }

    @Test
    fun defaultIqamah_fajrIsLonger() {
        assertEquals(20, Prayer.FAJR.defaultIqamahMinutes)
        assertEquals(15, Prayer.DHUHR.defaultIqamahMinutes)
    }

    @Test
    fun requestCodes_areUniqueAndStable() {
        val codes = HashSet<Int>()
        for (day in 0..1) for (p in Prayer.values()) for (t in 0..2) {
            assertTrue(codes.add(PrayerTimeScheduler.requestCode(day, p, t)))
        }
        assertEquals(30, codes.size)
        assertEquals(
            PrayerTimeScheduler.requestCode(1, Prayer.ASR, 2),
            PrayerTimeScheduler.requestCode(1, Prayer.ASR, 2),
        )
    }

    @Test
    fun sleepWindow_acrossMidnight() {
        val cfg = DndConfig(sleepDnd = true, sleepStartMinutes = 22 * 60, sleepEndMinutes = 6 * 60)
        assertTrue(cfg.isSleepWindowActive(millisAt(23, 0)))
        assertTrue(cfg.isSleepWindowActive(millisAt(5, 59)))
        assertFalse(cfg.isSleepWindowActive(millisAt(6, 0)))
        assertFalse(cfg.isSleepWindowActive(millisAt(12, 0)))
    }

    @Test
    fun sleepWindow_disabledOrEmpty() {
        assertFalse(DndConfig(sleepDnd = false).isSleepWindowActive(millisAt(23, 0)))
        assertFalse(DndConfig(sleepDnd = true, sleepStartMinutes = 600, sleepEndMinutes = 600).isSleepWindowActive(millisAt(10, 0)))
    }
}
