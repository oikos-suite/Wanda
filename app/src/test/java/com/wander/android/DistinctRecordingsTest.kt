package com.wander.android

import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.RecordingLinkSet
import com.wander.android.data.repository.SplitSet
import com.wander.android.data.repository.TrackDeduplicator
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [TrackDeduplicator.distinctRecordings] takes shortcuts to normalise as few titles as it can. They
 * must never change its answer, so it is held here to the definition spelled out the slow way.
 */
class DistinctRecordingsTest {

    private val titles = listOf(
        "Alright", "Alright (Live)", "ALRIGHT - Remastered 2011", "Alright (feat. X)", "Été", "Ete", ""
    )
    private val artists = listOf("Radiohead", "radiohead & Friends", "Beyoncé", "Beyonce, Jay-Z")
    private val lengths = listOf(0L, 180_000L, 182_999L, 183_000L, 183_001L, 186_000L)

    private fun shelf(random: Random) = List(40) { i ->
        UnifiedTrack(
            id = "t:$i",
            source = SourceType.entries.random(random),
            title = titles.random(random),
            artist = artists.random(random),
            durationMs = lengths.random(random)
        )
    }

    private fun pairs(random: Random) = List(6) { "t:${random.nextInt(40)}" to "t:${random.nextInt(40)}" }
        .filter { (a, b) -> a != b }

    private fun sameByDefinition(a: UnifiedTrack, b: UnifiedTrack, splits: SplitSet, links: RecordingLinkSet) = when {
        splits.isApart(a.id, b.id) -> false
        links.isLinked(a.id, b.id) -> true
        a.durationMs <= 0L || b.durationMs <= 0L -> false
        a.durationMs - b.durationMs !in -3_000L..3_000L -> false
        else -> TrackDeduplicator.keyOf(a) == TrackDeduplicator.keyOf(b)
    }

    @Test
    fun `keeps exactly the tracks the definition keeps, in order`() {
        var folded = 0
        repeat(100) { seed ->
            val random = Random(seed)
            val tracks = shelf(random)
            val splits = SplitSet.of(pairs(random))
            val links = RecordingLinkSet.of(pairs(random))

            val expected = mutableListOf<UnifiedTrack>()
            for (track in tracks) {
                if (expected.none { sameByDefinition(it, track, splits, links) }) expected += track
            }

            assertEquals("seed $seed", expected, TrackDeduplicator.distinctRecordings(tracks, splits, links))
            folded += tracks.size - expected.size
        }
        assertTrue("nothing was ever folded, so nothing was tested", folded > 100)
    }
}
