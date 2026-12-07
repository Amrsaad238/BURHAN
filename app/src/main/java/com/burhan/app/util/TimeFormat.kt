package com.burhan.app.util

import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Locale

/** Arabic date/time text with Western digits (same style as the rest of the app). No locale surprises. */
object TimeFormat {
    private val weekdays = listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")

    private val gregorianMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    )

    private val hijriMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )

    data class HijriParts(val day: Int, val month: Int, val year: Int)

    /** 12-hour clock with ص / م, e.g. "04:12 ص". */
    fun clock(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val time = Instant.ofEpochMilli(millis).atZone(zone).toLocalTime()
        val hour12 = if (time.hour % 12 == 0) 12 else time.hour % 12
        val suffix = if (time.hour < 12) "ص" else "م"
        return String.format(Locale.US, "%02d:%02d %s", hour12, time.minute, suffix)
    }

    /** Remaining time as HH:MM:SS (never negative). */
    fun countdown(remainingMillis: Long): String {
        val total = if (remainingMillis > 0) remainingMillis / 1000 else 0L
        return String.format(Locale.US, "%02d:%02d:%02d", total / 3600, (total % 3600) / 60, total % 60)
    }

    fun weekday(date: LocalDate): String = weekdays[date.dayOfWeek.value - 1]

    fun gregorian(date: LocalDate): String =
        "${weekday(date)} ${date.dayOfMonth} ${gregorianMonths[date.monthValue - 1]} ${date.year}"

    fun gregorianMonth(month: YearMonth): String = "${gregorianMonths[month.monthValue - 1]} ${month.year}"

    /** Umm al-Qura Hijri date from the JDK. Null if the date is outside the supported range. */
    fun hijriParts(date: LocalDate): HijriParts? = try {
        val hijri = HijrahDate.from(date)
        HijriParts(
            day = hijri.get(ChronoField.DAY_OF_MONTH),
            month = hijri.get(ChronoField.MONTH_OF_YEAR),
            year = hijri.get(ChronoField.YEAR),
        )
    } catch (e: DateTimeException) {
        null
    }

    fun hijri(date: LocalDate): String {
        val parts = hijriParts(date) ?: return ""
        return "${parts.day} ${hijriMonths[parts.month - 1]} ${parts.year} هـ"
    }

    fun hijriDayMonth(date: LocalDate): String {
        val parts = hijriParts(date) ?: return ""
        return "${parts.day} ${hijriMonths[parts.month - 1]}"
    }

    /** Hijri months that the Gregorian month overlaps, e.g. "جمادى الآخرة – رجب 1448 هـ". */
    fun hijriRange(month: YearMonth): String {
        val first = hijriParts(month.atDay(1)) ?: return ""
        val last = hijriParts(month.atEndOfMonth()) ?: return ""
        val firstName = hijriMonths[first.month - 1]
        val lastName = hijriMonths[last.month - 1]
        return when {
            first.month == last.month && first.year == last.year -> "$firstName ${first.year} هـ"
            first.year == last.year -> "$firstName – $lastName ${first.year} هـ"
            else -> "$firstName ${first.year} – $lastName ${last.year} هـ"
        }
    }
}
