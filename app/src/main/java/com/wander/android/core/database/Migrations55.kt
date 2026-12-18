package com.wander.android.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration 54 to 55: `track_folds`, the library rows shown as another copy of the same song.
 * Empty at first; `LibraryFold` fills it on the next launch.
 */
internal val MIGRATION_54_55 = object : Migration(54, 55) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `track_folds` (`trackId` TEXT NOT NULL, `keeperId` TEXT NOT NULL, " +
                "PRIMARY KEY(`trackId`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_track_folds_keeperId` ON `track_folds` (`keeperId`)")
    }
}
