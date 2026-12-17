package com.wander.android.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration 53 to 54: `pending_playlist_edits`, the edits to a backend's playlist made while it was
 * out of reach (or refused them for a moment), kept until it takes them.
 */
internal val MIGRATION_53_54 = object : Migration(53, 54) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `pending_playlist_edits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`playlistId` TEXT NOT NULL, `kind` TEXT NOT NULL, `trackIds` TEXT, `fromIndex` INTEGER, " +
                "`toIndex` INTEGER, `name` TEXT, `comment` TEXT, `attempts` INTEGER NOT NULL, " +
                "`queuedAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_pending_playlist_edits_playlistId` " +
                "ON `pending_playlist_edits` (`playlistId`)"
        )
    }
}
