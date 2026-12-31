package com.wander.android.core.database

import androidx.sqlite.db.SupportSQLiteDatabase
import com.wander.android.core.audio.fingerprint.AudioEmbedder
import com.wander.android.core.database.entity.TrackEmbeddingEntity
import com.wander.android.data.repository.DuplicateLinker
import com.wander.android.data.repository.EmbeddingScorer
import com.wander.android.data.repository.RecordingIdentityRepository
import com.wander.android.data.repository.RecordingLinkRepository
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The duplicate pass compares every fingerprinted track, and then stops until something changes. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class DuplicateLinkerRoomTest {
    private val db = foldDatabase()
    private val linker = DuplicateLinker(
        RecordingIdentityRepository(db.trackEmbeddingDao(), db.trackDao()),
        RecordingLinkRepository(db.recordingLinkDao()),
        db.duplicateCheckDao()
    )

    @After
    fun close() = db.close()

    @Test
    fun aLibraryAlreadyComparedIsNotComparedAgain() = runBlocking {
        fingerprint("navidrome:1", sound = 1)
        fingerprint("deezer:1", sound = 1)
        fingerprint("navidrome:2", sound = 2)

        assertEquals(2, linker.linkUnchecked(limit = 2))
        assertEquals(1, linker.linkUnchecked(limit = 2))
        assertEquals(0, linker.linkUnchecked(limit = 2))
        assertEquals(listOf("deezer:1" to "navidrome:1"), links())
    }

    @Test
    fun aTrackThatArrivesLaterIsTheOnlyOneComparedAndFindsItsCopy() = runBlocking {
        fingerprint("navidrome:1", sound = 1)
        fingerprint("navidrome:2", sound = 2)
        linker.linkUnchecked()

        fingerprint("deezer:1", sound = 1)
        assertEquals(1, linker.linkUnchecked())
        assertEquals(listOf("deezer:1" to "navidrome:1"), links())
    }

    @Test
    fun aTrackTheAnalysisLinkedItselfIsNotComparedAgain() = runBlocking {
        fingerprint("navidrome:1", sound = 1)
        linker.linkUnchecked()

        fingerprint("deezer:1", sound = 1)
        linker.link("deezer:1")
        assertEquals(listOf("deezer:1" to "navidrome:1"), links())
        assertEquals(0, linker.linkUnchecked())
    }

    @Test
    fun aFreshFingerprintOrDurationIsComparedAgainAndDropsALinkItNoLongerSupports() = runBlocking {
        fingerprint("navidrome:1", sound = 1)
        fingerprint("deezer:1", sound = 1)
        linker.linkUnchecked()

        fingerprint("deezer:1", sound = 3, computedAt = 2)
        assertEquals(1, linker.linkUnchecked())
        assertEquals(emptyList<Pair<String, String>>(), links())

        db.openHelper.writableDatabase.execSQL("UPDATE tracks SET durationMs = 61000 WHERE id = 'navidrome:1'")
        assertEquals(1, linker.linkUnchecked())
        assertEquals(0, linker.linkUnchecked())
    }

    @Test
    fun onlyRowsWithoutACentroidAreAskedFor() = runBlocking {
        fingerprint("navidrome:1", sound = 1)
        fingerprint("navidrome:2", sound = 2, centroid = false)
        val dao = db.trackEmbeddingDao()
        assertEquals(
            listOf("navidrome:2"),
            dao.idsWithoutCentroid(AudioEmbedder.MODEL_NAME, AudioEmbedder.EMBEDDER_VERSION, limit = 10)
        )
    }

    /** The migration must build exactly the table Room expects, or upgraded installs fail to open. */
    @Test
    fun theMigrationBuildsTheTableRoomExpects() {
        val sqlite = db.openHelper.writableDatabase
        val expected = schema(sqlite)
        sqlite.execSQL("DROP TABLE duplicate_checks")
        MIGRATION_57_58.migrate(sqlite)
        assertEquals(expected, schema(sqlite))
    }

    private suspend fun links() = db.recordingLinkDao().getAllOnce().map { it.idA to it.idB }

    /** A minute-long track whose fingerprint is the one [sound] always gives. */
    private suspend fun fingerprint(id: String, sound: Int, computedAt: Long = 1, centroid: Boolean = true) {
        db.trackDao().insertNewTracks(listOf(foldRow(id, "Song $id", durationMs = 60_000)))
        val random = Random(sound)
        val segments = Array(SEGMENTS) { unit(FloatArray(AudioEmbedder.EMBED_DIM) { random.nextFloat() - 0.5f }) }
        db.trackEmbeddingDao().upsert(
            TrackEmbeddingEntity(
                trackId = id,
                vector = AudioEmbedder.pack(segments),
                centroid = AudioEmbedder.pack(EmbeddingScorer.summaryOf(AudioEmbedder.flatten(segments)))
                    .takeIf { centroid },
                dim = AudioEmbedder.EMBED_DIM,
                model = AudioEmbedder.MODEL_NAME,
                version = AudioEmbedder.EMBEDDER_VERSION,
                computedAt = computedAt
            )
        )
    }

    private fun unit(v: FloatArray): FloatArray {
        val norm = sqrt(v.fold(0f) { sum, x -> sum + x * x })
        return FloatArray(v.size) { v[it] / norm }
    }

    private fun schema(sqlite: SupportSQLiteDatabase): List<String> =
        sqlite.query("PRAGMA table_info(`duplicate_checks`)").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add("${cursor.getString(1)} ${cursor.getString(2)} ${cursor.getInt(3)} ${cursor.getInt(5)}")
                }
            }
        }

    private companion object {
        const val SEGMENTS = 119
    }
}
