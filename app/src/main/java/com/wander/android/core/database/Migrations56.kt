package com.wander.android.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration 55 to 56: the artists followed and their recent releases, with the day each came out.
 *
 * They replace `announced_releases`, which listed catalogue rows already mentioned. A catalogue row
 * says when somebody's phone analysed a song, never when the song came out, so nothing in it carries over.
 */
internal val MIGRATION_55_56 = object : Migration(55, 56) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `followed_artists` (`artistId` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`externalId` TEXT, `followedOn` INTEGER NOT NULL, `deezerId` TEXT, `checkedAt` INTEGER, " +
                "PRIMARY KEY(`artistId`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `artist_releases` (`id` TEXT NOT NULL, `artistId` TEXT NOT NULL, " +
                "`title` TEXT NOT NULL, `kind` TEXT NOT NULL, `releasedOn` INTEGER NOT NULL, `artworkUrl` TEXT, " +
                "`isNew` INTEGER NOT NULL, `announcedAt` INTEGER, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_artist_releases_artistId` ON `artist_releases` (`artistId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_artist_releases_releasedOn` ON `artist_releases` (`releasedOn`)")
        db.execSQL("DROP TABLE IF EXISTS `announced_releases`")
    }
}
