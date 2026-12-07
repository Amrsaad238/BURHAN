package com.burhan.app.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** v1 (users) -> v2 (adds the prayer-times cache). Users and their data are untouched. */
val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `prayer_day_cache` (" +
                "`cacheKey` TEXT NOT NULL, " +
                "`dateKey` TEXT NOT NULL, " +
                "`fajr` INTEGER NOT NULL, " +
                "`sunrise` INTEGER NOT NULL, " +
                "`dhuhr` INTEGER NOT NULL, " +
                "`asr` INTEGER NOT NULL, " +
                "`maghrib` INTEGER NOT NULL, " +
                "`isha` INTEGER NOT NULL, " +
                "`computedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`cacheKey`))",
        )
    }
}
