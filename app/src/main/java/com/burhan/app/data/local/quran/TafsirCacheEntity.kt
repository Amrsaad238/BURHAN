package com.burhan.app.data.local.quran

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tafsir_cache")
data class TafsirCacheEntity(
    @PrimaryKey val ayahId: Int,
    val tafsirText: String,
    val source: String,
    val lastUpdated: Long = System.currentTimeMillis()
)
