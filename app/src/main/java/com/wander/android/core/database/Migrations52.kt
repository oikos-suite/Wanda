package com.wander.android.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration 51 to 52: `history.importUid`, the identity of a play imported from Last.fm or
 * ListenBrainz. Null on every existing row, which SQLite's unique index allows any number of.
 */
internal val MIGRATION_51_52 = object : Migration(51, 52) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `history` ADD COLUMN `importUid` TEXT")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_history_importUid` ON `history` (`importUid`)")
    }
}
