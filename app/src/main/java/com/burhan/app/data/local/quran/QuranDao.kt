package com.burhan.app.data.local.quran

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {
    // --- حالة التحميل ---
    @Query("SELECT metaValue FROM quran_meta WHERE metaKey = :key")
    suspend fun getMeta(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeta(meta: QuranMetaEntity)

    @Query("SELECT COUNT(id) FROM surahs")
    suspend fun getSurahCount(): Int

    @Query("SELECT COUNT(id) FROM ayahs")
    suspend fun getAyahCount(): Int

    // --- القرآن ---
    @Query("SELECT * FROM surahs ORDER BY id ASC")
    fun getAllSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT * FROM surahs WHERE id = :surahId")
    fun getSurah(surahId: Int): Flow<SurahEntity?>

    @Query("SELECT * FROM ayahs WHERE surahId = :surahId ORDER BY ayahNumber ASC")
    fun getAyahsBySurah(surahId: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM tafsir WHERE ayahId = :ayahId")
    suspend fun getTafsir(ayahId: Int): TafsirEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTafsir(tafsir: List<TafsirEntity>)

    @Query("SELECT * FROM ayahs WHERE normalizedText LIKE '%' || :normalizedQuery || '%' LIMIT 50")
    suspend fun searchAyahs(normalizedQuery: String): List<AyahEntity>

    // --- علامات مرجعية ---
    @Query("SELECT * FROM user_bookmarks WHERE userId = :userId ORDER BY timestamp DESC")
    fun getUserBookmarks(userId: String): Flow<List<UserBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: UserBookmarkEntity)

    @Query("DELETE FROM user_bookmarks WHERE id = :bookmarkId")
    suspend fun deleteBookmark(bookmarkId: Long)

    // --- موضع القراءة والقارئ (استعلامات منفصلة) ---
    @Query("SELECT * FROM user_quran_progress WHERE userId = :userId")
    fun getReadingProgress(userId: String): Flow<UserQuranProgressEntity?>

    @Query("SELECT * FROM user_quran_progress WHERE userId = :userId")
    suspend fun getReadingProgressOnce(userId: String): UserQuranProgressEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProgressIfAbsent(progress: UserQuranProgressEntity)

    @Query("UPDATE user_quran_progress SET lastSurahId = :surahId, lastAyahNumber = :ayahNumber, lastUpdated = :time WHERE userId = :userId")
    suspend fun updatePosition(userId: String, surahId: Int, ayahNumber: Int, time: Long)

    @Query("UPDATE user_quran_progress SET reciterId = :reciterId WHERE userId = :userId")
    suspend fun updateReciterOnly(userId: String, reciterId: String)

    // --- خطة الختمة ---
    @Query("SELECT * FROM user_khatma_plans WHERE userId = :userId")
    fun getKhatmaPlan(userId: String): Flow<UserKhatmaPlanEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateKhatmaPlan(plan: UserKhatmaPlanEntity)
}
