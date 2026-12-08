package com.wander.android.ui.components

import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.sources.agro.Jam
import com.wander.android.data.sources.agro.JamMode
import com.wander.android.ui.screens.social.JamUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where each action of the long-press track menu lands, for the situations the menu is opened in. */
class TrackMenuBuilderTest {

    @Test
    fun aPlayableTrackLeadsWithPlayNextAndKeepsRadioInTheRow() {
        val menu = menu(playable = true)

        assertEquals(listOf("playNext", "queue", "playlist", "radio"), menu.tiles.labels())
        assertEquals("download", menu.more.first().label)
        assertFalse("radio" in menu.more.labels())
        assertEquals(listOf("playNext", "queue", "playlist"), menu.arc.labels())
    }

    @Test
    fun overARowThatSwipesTheArcKeepsOnlyPlayingNextOfTheSwipedActions() {
        val menu = menu(playable = true, swipes = true)

        // Queueing, liking and the playlist are a swipe away on that row; playing next stays in reach.
        assertEquals(listOf("radio", "Ana", "Tides", "playNext"), menu.arc.labels())
        // The sheet behind "Everything" still has every one of them.
        assertEquals(listOf("playNext", "queue", "playlist", "radio"), menu.tiles.labels())
    }

    @Test
    fun overARowThatSwipesInAJamProposingLeadsTheArc() {
        val menu = menu(playable = true, jam = JamMode.OPEN, swipes = true)

        assertEquals(listOf("jamAdd", "Ana", "Tides", "playNext"), menu.arc.labels())
    }

    @Test
    fun inAJamProposingComesFirstAndRadioStepsDown() {
        val menu = menu(playable = true, jam = JamMode.DEMOCRACY)

        assertEquals(listOf("jamSuggest", "playNext", "queue", "playlist"), menu.tiles.labels())
        assertEquals(listOf("download", "radio"), menu.more.labels().take(2))
        // The arc keeps room for the heart: the queue gives way to the jam.
        assertEquals(listOf("jamSuggest", "playNext", "playlist"), menu.arc.labels())
    }

    @Test
    fun anOpenJamAddsRatherThanSuggests() {
        assertEquals("jamAdd", menu(playable = true, jam = JamMode.OPEN).tiles.first().label)
    }

    @Test
    fun offlineTheQueueTilesGiveWayToDownloading() {
        val menu = menu(playable = false)

        assertEquals(listOf("playlist", "download"), menu.tiles.labels())
        assertEquals(listOf("playlist", "download"), menu.arc.labels())
        assertFalse("download" in menu.more.labels())
        // The artist's page needs the source; the album's does not.
        assertEquals(listOf(true), menu.links.map { it.album })
    }

    @Test
    fun theRowNeverHoldsMoreThanFourTiles() {
        for (playable in listOf(true, false)) {
            for (jam in listOf(null, JamMode.OPEN, JamMode.DEMOCRACY)) {
                assertTrue(menu(playable = playable, jam = jam).tiles.size <= MAX_TILES)
            }
        }
    }

    @Test
    fun movingIsIconsBesideALabelledRemove() {
        val place = menu(playable = true).place

        assertEquals(listOf("moveUp", "moveDown", "remove"), place.labels())
        assertEquals(listOf(true, true, false), place.map { it.iconOnly })
        assertEquals(listOf(false, false, true), place.map { it.danger })
    }

    @Test
    fun aSharedCreditOffersEachArtistThenTheAlbum() {
        val links = menu(playable = true, track = track(artist = "Ana; Ben", album = "")).links

        assertEquals(listOf("Ana", "Ben", "album"), links.map { it.label })
    }

    @Test
    fun sharingSaysWhereItCanGo() {
        assertEquals("shareLinkOrFriend", menu(playable = true, friends = true).share().detail)
        assertEquals("shareLink", menu(playable = true, friends = false).share().detail)
        assertEquals("shareFriend", menu(playable = true, friends = true, link = false).share().detail)
        assertFalse("share" in menu(playable = true, friends = false, link = false).more.labels())
    }

    private fun menu(
        playable: Boolean,
        jam: JamMode? = null,
        friends: Boolean = false,
        link: Boolean = true,
        swipes: Boolean = false,
        track: UnifiedTrack = track()
    ): TrackMenu = buildTrackMenu(
        track = track,
        state = TrackActionState(
            playable = playable,
            hasDropFriends = friends,
            jamState = JamUiState(jam = jam?.let { jamIn(it) }),
            rowSwipes = swipes
        ),
        text = labelledByName(),
        callbacks = TrackActionCallbacks(
            onPlayNext = {},
            onAddToQueue = {},
            onShare = {}.takeIf { link },
            onAddToPlaylist = {},
            onStartRadio = {},
            onOpenArtist = {},
            onOpenAlbum = {},
            onRemove = {},
            onDownload = {},
            onRemoveDownload = null,
            confirmsRemoveDownload = false,
            onResetProgress = null,
            onMoveUp = {},
            onMoveDown = {},
            onSelect = {}
        ),
        suggestToJam = {},
        sheet = TrackActionSheetFlow(onPickFriend = {}, onChooseShare = {}, animatedDismiss = {})
    )

    private fun TrackMenu.share() = more.single { it.label == "share" }

    private fun List<TrackMenuItem>.labels() = map { it.label }

    private fun track(artist: String = "Ana", album: String = "Tides") = UnifiedTrack(
        id = "nav_1",
        source = SourceType.NAVIDROME,
        title = "Title",
        artist = artist,
        album = album,
        albumId = "al-1"
    )

    private fun jamIn(mode: JamMode) = Jam(
        id = "jam",
        code = "code",
        host = "host",
        mode = mode,
        isHost = false,
        members = emptyList(),
        queue = emptyList(),
        proposals = emptyList(),
        nowPlaying = null,
        approvalsNeeded = 1,
        openToFriends = false
    )

    /** Every label is its own field name, so a test reads which action landed where. */
    private fun labelledByName() = TrackMenuText(
        playNext = "playNext",
        queue = "queue",
        playlist = "playlist",
        radio = "radio",
        radioDetail = "radioDetail",
        download = "download",
        downloadDetail = "downloadDetail",
        removeDownload = "removeDownload",
        removeDownloadDetail = "removeDownloadDetail",
        share = "share",
        shareLinkOrFriend = "shareLinkOrFriend",
        shareLink = "shareLink",
        shareFriend = "shareFriend",
        select = "select",
        selectDetail = "selectDetail",
        resetProgress = "resetProgress",
        resetProgressDetail = "resetProgressDetail",
        moveUp = "moveUp",
        moveDown = "moveDown",
        remove = "remove",
        jamSuggest = "jamSuggest",
        jamAdd = "jamAdd",
        album = "album"
    )

    private companion object {
        const val MAX_TILES = 4
    }
}
