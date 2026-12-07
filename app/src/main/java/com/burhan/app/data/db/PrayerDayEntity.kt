package com.burhan.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One calculated day for one place. [cacheKey] = "<algorithm version>|<yyyy-MM-dd>|<lat,lon rounded>".
 * Shared by all accounts on the device (prayer times do not depend on the account).
 */
@Entity(tableName = "prayer_day_cache")
data class PrayerDayEntity(
    @PrimaryKey val cacheKey: String,
    val dateKey: String,
    val fajr: Long,
    val sunrise: Long,
    val dhuhr: Long,
    val asr: Long,
    val maghrib: Long,
    val isha: Long,
    val computedAt: Long,
)
