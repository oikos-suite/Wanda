package com.wander.android.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration 50 to 51: `history.importUid`, the identity of a play imported from Last.fm or
 * ListenBrainz. Null on every existing row, which SQLite's unique index allows any number of.
 */
internal val MIGRATION_50_51 = object : Migration(50, 51) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `history` ADD COLUMN `importUid` TEXT")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_history_importUid` ON `history` (`importUid`)")
    }
}
