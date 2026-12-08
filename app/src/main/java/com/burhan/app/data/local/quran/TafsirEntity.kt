package com.burhan.app.data.local.quran

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tafsir")
data class TafsirEntity(
    @PrimaryKey val ayahId: Int,
    val text: String,
    val source: String
)
