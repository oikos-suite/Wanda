package com.wander.android.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration 56 to 57: cached lyrics keep the time of each word, and whether their source was asked
 * for it. Every row already there has yet to be asked about, which happens when its song next plays.
 */
internal val MIGRATION_56_57 = object : Migration(56, 57) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `track_lyrics` ADD COLUMN `timedLines` TEXT")
        db.execSQL("ALTER TABLE `track_lyrics` ADD COLUMN `wordsAsked` INTEGER NOT NULL DEFAULT 0")
    }
}
