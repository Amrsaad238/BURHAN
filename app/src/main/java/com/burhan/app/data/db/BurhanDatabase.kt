package com.burhan.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

// Never use fallbackToDestructiveMigration: user data must not be deleted silently.
// v2 adds PrayerDayEntity (see MIGRATION_1_2).
@Database(entities = [UserEntity::class, PrayerDayEntity::class], version = 2, exportSchema = false)
abstract class BurhanDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun prayerDayDao(): PrayerDayDao
}
