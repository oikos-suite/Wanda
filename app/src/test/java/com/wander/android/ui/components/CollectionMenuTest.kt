package com.wander.android.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where each action of an album's or a playlist's long-press menu lands. */
class CollectionMenuTest {

    @Test
    fun playingAndQueueingAreTheRowAndTheBubble() {
        val menu = menu(CollectionActions(onPlay = {}, onPlayNext = {}, onAddToQueue = {}, onAddToPlaylist = {}))

        assertEquals(listOf("play", "playNext", "queue", "playlist"), menu.tiles.labels())
        assertEquals(menu.tiles, menu.quick)
        assertTrue(menu.place.isEmpty())
    }

    @Test
    fun whatTheScreenCannotDoIsLeftOut() {
        val menu = menu(CollectionActions(onPlay = {}, onPlayNext = {}, onAddToQueue = {}))

        assertEquals(listOf("play", "playNext", "queue"), menu.tiles.labels())
        assertTrue(menu.more.isEmpty())
        assertTrue(menu.links.isEmpty())
    }

    @Test
    fun theRestFoldsUnderMoreWithDeletingLastAndInTheErrorColour() {
        val menu = menu(
            CollectionActions(onPlay = {
            }, onPlayNext = {}, onAddToQueue = {}, onDownload = {}, onShare = {}, onDelete = {})
        )

        assertEquals(listOf("download", "share", "delete"), menu.more.labels())
        assertEquals(listOf(false, false, true), menu.more.map { it.danger })
    }

    @Test
    fun everyActionButDeletingClosesTheMenu() {
        var closed = 0
        var deleting = false
        val menu = buildCollectionMenu(
            CollectionActions(onPlay = {}, onPlayNext = {}, onAddToQueue = {}, onDelete = { deleting = true }),
            labelledByName(),
            artist = null
        ) { closed++ }

        menu.tiles.first().onClick()
        menu.more.single().onClick()

        assertEquals(1, closed)
        assertTrue(deleting)
    }

    @Test
    fun theArtistIsAChipOnlyWhenThereIsAPageAndAName() {
        val withPage = CollectionActions(onPlay = {}, onPlayNext = {}, onAddToQueue = {}, onOpenArtist = {})

        assertEquals(listOf("Ana"), menu(withPage, artist = "Ana").links.map { it.label })
        assertTrue(menu(withPage, artist = " ").links.isEmpty())
        assertTrue(
            menu(
                CollectionActions(onPlay = {
                }, onPlayNext = {}, onAddToQueue = {}),
                artist = "Ana"
            ).links.isEmpty()
        )
    }

    private fun menu(actions: CollectionActions, artist: String? = null) =
        buildCollectionMenu(actions, labelledByName(), artist) {}

    private fun labelledByName() = CollectionMenuText(
        play = "play",
        playNext = "playNext",
        queue = "queue",
        playlist = "playlist",
        download = "download",
        downloadDetail = "downloadDetail",
        share = "share",
        shareDetail = "shareDetail",
        delete = "delete",
        deleteDetail = "deleteDetail"
    )

    private fun List<TrackMenuItem>.labels() = map { it.label }
}
