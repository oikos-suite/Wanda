package com.wander.android.ui.screens.home.deck

import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.FreshAlbum
import com.wander.android.data.repository.freshAlbumOf
import com.wander.android.ui.screens.home.HomeSection
import com.wander.android.ui.screens.home.HomeSectionStyle
import com.wander.android.ui.screens.home.HomeUiState
import com.wander.android.ui.screens.home.SectionLiked
import com.wander.android.ui.screens.home.SectionOnRepeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Which cards the stack holds, in which order, and which album counts as new. */
class HomeCardsTest {
    private val song = UnifiedTrack(id = "a", source = SourceType.NAVIDROME, title = "A", artist = "B")
    private val replay = HomeCard.Replay(2026, List(12) { it })
    private val album = HomeCard.NewAlbum(
        FreshAlbum("1", "Album", "B", null, SourceType.NAVIDROME, addedAt = 0L, tracks = listOf(song))
    )

    private fun shelf(id: String) = HomeSection(id, id, HomeSectionStyle.TRACK_CAROUSEL, listOf(song))

    private fun keys(found: List<HomeCard>, state: HomeUiState) = homeCards(found, state).map { it.key }

    @Test
    fun `the lead shelf comes first`() {
        val home = HomeUiState(isLoading = false, allSections = listOf(shelf(SectionOnRepeat), shelf(SectionLiked)))
        assertEquals(listOf("picks", "album", "replay"), keys(listOf(album, replay), home))
    }

    /** Moved down in the customizer, it is a shelf like the others again. */
    @Test
    fun `a lead shelf that no longer leads stays a shelf`() {
        val home = HomeUiState(isLoading = false, allSections = listOf(shelf(SectionLiked), shelf(SectionOnRepeat)))
        assertEquals(listOf("replay"), keys(listOf(replay), home))
    }

    @Test
    fun `the source filter reaches the new album`() {
        val local = song.copy(source = SourceType.LOCAL)
        val home = HomeUiState(
            isLoading = false,
            allSections = listOf(shelf(SectionOnRepeat).copy(tracks = listOf(song, local))),
            selectedSource = SourceType.LOCAL
        )
        assertEquals(listOf("picks", "replay"), keys(listOf(album, replay), home))
    }

    private fun row(album: Int, track: Int, added: Long) = TrackEntity.fromUnifiedTrack(
        song.copy(id = "$album-$track", album = "Album $album", albumId = "$album", trackNumber = track)
    ).copy(addedTimestamp = added)

    @Test
    fun `the newest album is new, its songs in order`() {
        val fresh = freshAlbumOf(listOf(row(2, 2, DAY * 9), row(2, 1, DAY * 9), row(1, 1, DAY)), since = DAY * 5)
        assertEquals("Album 2", fresh?.title)
        assertEquals(listOf(1, 2), fresh?.tracks?.map { it.trackNumber })
    }

    @Test
    fun `an old album is not news`() {
        assertNull(freshAlbumOf(listOf(row(1, 1, DAY)), since = DAY * 5))
    }

    /** Connecting a server stamps its whole library with the same minute. */
    @Test
    fun `a library coming in all at once has no new album`() {
        assertNull(freshAlbumOf(List(40) { row(it, 1, DAY * 9 - it) }, since = DAY * 5))
    }

    private companion object {
        const val DAY = 24 * 60 * 60 * 1_000L
    }
}
