package com.burhan.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

// Never use fallbackToDestructiveMigration: user data must not be deleted silently.
@Database(entities = [UserEntity::class], version = 1, exportSchema = false)
abstract class BurhanDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
}
