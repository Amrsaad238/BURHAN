package com.burhan.app.data.local.quran

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val DEFAULT_TAFSIR_SOURCE = "تفسير ابن كثير"

@Entity(tableName = "quran_meta")
data class QuranMetaEntity(
    @PrimaryKey val metaKey: String,
    val metaValue: String
)

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val revelationType: String,
    val ayahCount: Int
)

@Entity(tableName = "ayahs", indices = [Index(value = ["surahId"]), Index(value = ["normalizedText"])])
data class AyahEntity(
    @PrimaryKey val id: Int,
    val surahId: Int,
    val ayahNumber: Int,
    val text: String,
    val normalizedText: String,
    val juz: Int,
    val hizb: Int,
    val sajda: Boolean
)

@Entity(tableName = "tafsir")
data class TafsirEntity(
    @PrimaryKey val ayahId: Int,
    val text: String,
    val source: String = DEFAULT_TAFSIR_SOURCE
)

@Entity(tableName = "user_quran_progress")
data class UserQuranProgressEntity(
    @PrimaryKey val userId: String,
    val lastSurahId: Int,
    val lastAyahNumber: Int,
    val reciterId: String = "ar.alafasy",
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_bookmarks")
data class UserBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val surahId: Int,
    val ayahNumber: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_khatma_plans")
data class UserKhatmaPlanEntity(
    @PrimaryKey val userId: String,
    val planType: String,
    val pagesPerDay: Int,
    val completedPages: Int,
    val startDate: Long,
    val lastCompletedDate: Long? = null
)
