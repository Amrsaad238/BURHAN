package com.burhan.app.data.local.quran

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TafsirCacheDao {
    @Query("SELECT * FROM tafsir_cache WHERE ayahId = :ayahId")
    suspend fun getTafsir(ayahId: Int): TafsirCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTafsirCache(tafsir: TafsirCacheEntity)

    @Query("DELETE FROM tafsir_cache")
    suspend fun clearAll()
}
