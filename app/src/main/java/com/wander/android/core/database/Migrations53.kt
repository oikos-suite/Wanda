package com.wander.android.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration 52 to 53: forgets every measurement taken from a Deezer stream, so it is taken again.
 *
 * No schema change. Until 53 the analysis read Deezer's CDN directly, past the player's decryption,
 * and Deezer encrypts every third 2 KB chunk of its audio — so what was decoded and measured was the
 * music with bursts of noise through it. Those fingerprints, sound features and shapes are wrong in
 * a way nothing downstream can detect, and they cost duplicate links and recognitions. The analysis
 * now reads through the player's chain (`PlaybackChainSource`); dropping the old rows lets it measure
 * these tracks properly, and resetting their attempts lets it start at once.
 */
internal val MIGRATION_52_53 = object : Migration(52, 53) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val deezer = "SELECT id FROM tracks WHERE source = 'DEEZER'"
        db.execSQL("DELETE FROM track_embeddings WHERE trackId IN ($deezer)")
        db.execSQL("DELETE FROM track_features WHERE trackId IN ($deezer)")
        db.execSQL("DELETE FROM track_reliefs WHERE trackId IN ($deezer)")
        db.execSQL("DELETE FROM recording_links WHERE idA IN ($deezer) OR idB IN ($deezer)")
        db.execSQL("UPDATE tracks SET attempts = 0, lastAttemptAt = NULL WHERE source = 'DEEZER'")
    }
}
