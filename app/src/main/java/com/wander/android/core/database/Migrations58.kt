package com.wander.android.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration 57 to 58: which tracks have been compared for duplicates. It starts empty, so every
 * track is compared once more after the update, and then only when it changes.
 */
internal val MIGRATION_57_58 = object : Migration(57, 58) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `duplicate_checks` (`trackId` TEXT NOT NULL, " +
                "`computedAt` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, PRIMARY KEY(`trackId`))"
        )
    }
}
