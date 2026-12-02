package com.wander.android.ui.screens.library

import com.wander.android.data.model.LibrarySort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** How the Library's chips combine, exclude one another, and stand for an order. */
class LibraryFilterTest {

    @Test
    fun likedAndOfflineCombine() {
        val on = setOf(LibraryFilter.LIKED).toggled(LibraryFilter.OFFLINE)
        assertEquals(setOf(LibraryFilter.LIKED, LibraryFilter.OFFLINE), on)
    }

    @Test
    fun tappingAChipThatIsOnTurnsItOff() {
        val on = setOf(LibraryFilter.LIKED, LibraryFilter.OFFLINE).toggled(LibraryFilter.LIKED)
        assertEquals(setOf(LibraryFilter.OFFLINE), on)
    }

    @Test
    fun anOrderChipTurnsTheOtherOrderOffButKeepsTheFilters() {
        val on = setOf(LibraryFilter.LIKED, LibraryFilter.MOST_PLAYED).toggled(LibraryFilter.RECENT)
        assertEquals(setOf(LibraryFilter.LIKED, LibraryFilter.RECENT), on)
        assertEquals(LibrarySort.RECENTLY_PLAYED, on.order)
    }

    @Test
    fun episodeStatesExcludeEachOtherButNotOffline() {
        val on = setOf(LibraryFilter.IN_PROGRESS, LibraryFilter.OFFLINE).toggled(LibraryFilter.UNPLAYED)
        assertEquals(setOf(LibraryFilter.UNPLAYED, LibraryFilter.OFFLINE), on)
    }

    @Test
    fun noOrderChipOnLeavesTheOrderToTheSortButton() {
        assertNull(setOf(LibraryFilter.LIKED, LibraryFilter.OFFLINE).order)
    }

    @Test
    fun pickingAnOrderAChipStandsForTurnsThatChipOn() {
        val on = setOf(LibraryFilter.OFFLINE).afterSorting(LibraryTab.TRACKS, LibrarySort.MOST_PLAYED)
        assertEquals(setOf(LibraryFilter.OFFLINE, LibraryFilter.MOST_PLAYED), on)
    }

    @Test
    fun pickingAnotherOrderTurnsTheOrderChipsOff() {
        val on = setOf(LibraryFilter.LIKED, LibraryFilter.RECENT).afterSorting(LibraryTab.TRACKS, LibrarySort.ARTIST)
        assertEquals(setOf(LibraryFilter.LIKED), on)
    }

    @Test
    fun pickingTheOrderOfTheChipAlreadyOnChangesNothing() {
        val before = setOf(LibraryFilter.RECENT)
        assertEquals(before, before.afterSorting(LibraryTab.ALBUMS, LibrarySort.RECENTLY_PLAYED))
    }

    @Test
    fun eachOrderChipMatchesItsSectionsOrder() {
        assertEquals(LibraryFilter.MOST_PLAYED, LibraryTab.ARTISTS.chipFor(LibrarySort.MOST_PLAYED))
        assertNull(LibraryTab.ARTISTS.chipFor(LibrarySort.RECENTLY_PLAYED))
        assertNull(LibraryTab.TRACKS.chipFor(LibrarySort.TITLE))
    }

    /** Every order a chip stands for is one its section's sort button offers too. */
    @Test
    fun orderChipsAreOrdersTheSectionOffers() {
        LibraryTab.entries.forEach { tab ->
            tab.filters.mapNotNull { it.order }.forEach { order ->
                assert(order in tab.sortOptions) { "$tab offers a $order chip but no $order sort" }
            }
        }
    }

    @Test
    fun sharedAndFollowedNeedAServer() {
        assertEquals(emptyList<LibraryFilter>(), LibraryTab.PLAYLISTS.offeredFilters(shared = false, follows = false))
        assertEquals(listOf(LibraryFilter.SHARED), LibraryTab.PLAYLISTS.offeredFilters(shared = true, follows = false))
        assertEquals(
            listOf(LibraryFilter.MOST_PLAYED),
            LibraryTab.ARTISTS.offeredFilters(shared = true, follows = false)
        )
        assertEquals(
            listOf(LibraryFilter.FOLLOWED, LibraryFilter.MOST_PLAYED),
            LibraryTab.ARTISTS.offeredFilters(shared = false, follows = true)
        )
    }
}
