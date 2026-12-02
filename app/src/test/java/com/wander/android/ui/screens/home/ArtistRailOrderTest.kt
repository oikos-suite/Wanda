package com.wander.android.ui.screens.home

import com.wander.android.core.database.dao.ListenedCredit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** How the rail folds what was heard into artists and places followed artists among them. */
class ArtistRailOrderTest {

    @Test
    fun aFeatureCountsAsListeningToTheLeadArtist() {
        val artists = listenedArtists(
            listOf(
                credit("Other", weight = 1.5),
                credit("Lead feat. Guest", weight = 1.0),
                credit("Lead", weight = 1.0)
            )
        )

        assertEquals(listOf("Lead", "Other"), artists.map { it.name })
    }

    @Test
    fun thePageIdComesOnlyFromACreditThatIsTheArtistAlone() {
        val alone = listenedArtists(
            listOf(credit("Lead", id = "solo", at = 1), credit("Lead, Guest", id = "duet", at = 2))
        )
        val duetOnly = listenedArtists(listOf(credit("Lead, Guest", id = "duet")))

        assertEquals("solo", alone.single().pageId)
        assertNull(duetOnly.single().pageId)
    }

    @Test
    fun anAmbiguousCreditStaysOneAct() {
        val artists = listenedArtists(listOf(credit("Simon & Garfunkel")))

        assertEquals(listOf("Simon & Garfunkel"), artists.map { it.name })
    }

    @Test
    fun newsFirstThenListeningThenOtherFollowsByName() {
        val listened = listOf(heard("Daily"), heard("Weekly"))
        val followed = listOf(
            follow("Zed"),
            follow("Abba"),
            follow("Weekly", release = 5),
            follow("Newest", release = 9)
        )

        val rail = railOrder(listened, followed, size = 10)

        assertEquals(listOf("Newest", "Weekly", "Daily", "Abba", "Zed"), rail.map { it.name })
    }

    @Test
    fun anArtistHeardAndFollowedIsOneFaceOpenedFromWhereTheSongsPlay() {
        val rail = railOrder(
            listened = listOf(heard("Band", pageId = "navidrome-id")),
            followed = listOf(follow("band", channel = "UC1")),
            size = 10
        )

        val face = rail.single()
        assertEquals("Band", face.name)
        assertEquals("navidrome-id", face.pageId)
        assertEquals("band", face.followId)
    }

    @Test
    fun theRailStopsAtItsSize() {
        val rail = railOrder(listOf(heard("A"), heard("B"), heard("C")), listOf(follow("D")), size = 2)

        assertEquals(listOf("A", "B"), rail.map { it.name })
    }

    private fun credit(artist: String, id: String? = null, weight: Double = 1.0, at: Long = 0) =
        ListenedCredit(artist = artist, artistId = id, lastPlayed = at, weight = weight)

    private fun heard(name: String, pageId: String? = null) = RailArtist(name = name, pageId = pageId)

    private fun follow(name: String, release: Long = 0, channel: String? = null) = RailArtist(
        name = name,
        pageId = channel,
        followId = name.lowercase(),
        release = release,
        fresh = release > 0
    )
}
