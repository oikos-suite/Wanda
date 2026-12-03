package com.wander.android.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Migration 50 to 51: `track_reliefs`, each track's loudness along its length. */
internal val MIGRATION_50_51 = object : Migration(50, 51) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `track_reliefs` (`trackId` TEXT NOT NULL, `levels` BLOB NOT NULL, " +
                "`coveredMs` INTEGER NOT NULL, `version` INTEGER NOT NULL, PRIMARY KEY(`trackId`))"
        )
    }
}
