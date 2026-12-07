package com.burhan.app.data.prayer

import com.burhan.app.data.db.PrayerDayDao
import com.burhan.app.data.db.PrayerDayEntity
import com.burhan.app.domain.prayer.DayTimes
import com.burhan.app.domain.prayer.PrayerCalculator
import com.burhan.app.domain.prayer.PrayerLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

/**
 * Prayer times: read from Room first; on a miss calculate offline with Adhan, write the result to Room, return it.
 * If the database is unavailable for any reason, the app still works by calculating directly.
 */
class PrayerRepository(private val dao: PrayerDayDao) {

    suspend fun getDay(date: LocalDate, location: PrayerLocation): DayTimes {
        val key = cacheKey(date, location)
        safeDb { dao.find(key) }?.let { return it.toDomain() }

        val computed = withContext(Dispatchers.Default) { calculate(date, location) }
        safeDb {
            dao.upsertAll(listOf(computed.toEntity(key)))
            dao.deleteOlderThan(LocalDate.now().minusDays(KEEP_DAYS).toString())
        }
        return computed
    }

    suspend fun getMonth(month: YearMonth, location: PrayerLocation): List<DayTimes> {
        val dates = (1..month.lengthOfMonth()).map { month.atDay(it) }
        val keys = dates.map { cacheKey(it, location) }
        val cached = safeDb { dao.findAll(keys) }.orEmpty().associateBy { it.cacheKey }

        val result = ArrayList<DayTimes>(dates.size)
        val fresh = ArrayList<PrayerDayEntity>()
        withContext(Dispatchers.Default) {
            dates.forEachIndexed { index, date ->
                val hit = cached[keys[index]]
                if (hit != null) {
                    result += hit.toDomain()
                } else {
                    val computed = calculate(date, location)
                    result += computed
                    fresh += computed.toEntity(keys[index])
                }
            }
        }
        if (fresh.isNotEmpty()) safeDb { dao.upsertAll(fresh) }
        return result
    }

    private fun calculate(date: LocalDate, location: PrayerLocation): DayTimes =
        PrayerCalculator.compute(date, location.roundedLatitude, location.roundedLongitude)

    private fun cacheKey(date: LocalDate, location: PrayerLocation): String =
        "$ALGORITHM|$date|${location.cacheId}"

    private suspend inline fun <T> safeDb(block: () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun PrayerDayEntity.toDomain() = DayTimes(dateKey, fajr, sunrise, dhuhr, asr, maghrib, isha)

    private fun DayTimes.toEntity(key: String) = PrayerDayEntity(
        cacheKey = key,
        dateKey = dateKey,
        fajr = fajr,
        sunrise = sunrise,
        dhuhr = dhuhr,
        asr = asr,
        maghrib = maghrib,
        isha = isha,
        computedAt = System.currentTimeMillis(),
    )

    private companion object {
        /** Bump if the calculation method/parameters ever change, so old cached rows are never reused. */
        const val ALGORITHM = "egy-shafi-v1"
        const val KEEP_DAYS = 60L
    }
}
