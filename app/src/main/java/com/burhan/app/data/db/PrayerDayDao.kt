package com.burhan.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PrayerDayDao {
    @Query("SELECT * FROM prayer_day_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun find(key: String): PrayerDayEntity?

    @Query("SELECT * FROM prayer_day_cache WHERE cacheKey IN (:keys)")
    suspend fun findAll(keys: List<String>): List<PrayerDayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PrayerDayEntity>)

    @Query("DELETE FROM prayer_day_cache WHERE dateKey < :minDateKey")
    suspend fun deleteOlderThan(minDateKey: String)
}
