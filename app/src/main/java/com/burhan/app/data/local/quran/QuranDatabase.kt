package com.burhan.app.data.local.quran

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        QuranMetaEntity::class, SurahEntity::class, AyahEntity::class,
        TafsirCacheEntity::class,
        UserQuranProgressEntity::class, UserBookmarkEntity::class,
        UserKhatmaPlanEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
    abstract fun tafsirCacheDao(): TafsirCacheDao

    companion object {
        @Volatile
        private var INSTANCE: QuranDatabase? = null

        fun getInstance(context: Context): QuranDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuranDatabase::class.java,
                    "quran_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
