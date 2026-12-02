package com.wander.android.ui.screens.player

import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.TrackMenu
import com.wander.android.ui.components.TrackMenuItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where each action of the player's ⋮ menu lands. */
class PlayerMenuBuilderTest {

    @Test
    fun theRowIsTheQueueAndThePlayersSettings() {
        val menu = menu()

        assertEquals(listOf("queue", "radio", "sleep", "speed"), menu.tiles.labels())
        assertEquals(menu.tiles, menu.quick)
        assertTrue(menu.place.isEmpty())
    }

    @Test
    fun theRadioAndTheTimerShowWhetherTheyAreOn() {
        assertEquals(listOf(null, true, false, null), menu(radio = true).tiles.map { it.on })
        assertEquals(listOf(null, false, true, null), menu(sleep = true).tiles.map { it.on })
    }

    @Test
    fun theRadioKeepsTheMenuOpenWhileTheRestCloseIt() {
        var closed = 0
        var radio = 0
        val menu =
            buildPlayerMenu(track(), PlayerMenuState(false, false), labelledByName(), actions(radio = { radio++ })) {
                closed++
            }

        menu.tiles.single { it.label == "radio" }.onClick()
        assertEquals(1 to 0, radio to closed)
        menu.tiles.first().onClick()
        assertEquals(1, closed)
    }

    @Test
    fun whatThisTrackCannotDoIsLeftOutOfMore() {
        assertEquals(listOf("addToQueue"), menu().more.labels())
        assertEquals(listOf("addToQueue", "playlist", "share"), menu(full = true).more.labels().take(3))
    }

    @Test
    fun eachCreditedArtistIsAChipThenTheAlbum() {
        val links = menu(track = track(artist = "Ana; Ben"), full = true).links

        assertEquals(listOf("Ana", "Ben", "Tides"), links.map { it.label })
        assertEquals(listOf(false, false, true), links.map { it.album })
    }

    private fun menu(
        radio: Boolean = false,
        sleep: Boolean = false,
        full: Boolean = false,
        track: UnifiedTrack = track()
    ): TrackMenu = buildPlayerMenu(track, PlayerMenuState(radio, sleep), labelledByName(), actions(full = full)) {}

    private fun actions(full: Boolean = false, radio: () -> Unit = {}) = PlayerMenuActions(
        onOpenQueue = {},
        onToggleRadio = radio,
        onOpenSleepTimer = {},
        onOpenSpeedPitch = {},
        onAddToQueue = {},
        onAddToPlaylist = {}.takeIf { full },
        onShare = {}.takeIf { full },
        onOpenEqualizer = null,
        onOpenChapters = null,
        onOpenTranscript = null,
        onOpenSourcePicker = null,
        onOpenAudioTrackPicker = null,
        onJamAction = null,
        onOpenArtist = { _: String -> }.takeIf { full },
        onOpenAlbum = {}.takeIf { full }
    )

    private fun labelledByName() = PlayerMenuText(
        queue = "queue",
        radio = "radio",
        sleepTimer = "sleep",
        speed = "speed",
        addToQueue = "addToQueue",
        addToPlaylist = "playlist",
        share = "share",
        equalizer = "equalizer",
        chapters = "chapters",
        transcript = "transcript",
        source = "source",
        audioLanguage = "audioLanguage",
        jam = "jam"
    )

    private fun List<TrackMenuItem>.labels() = map { it.label }

    private fun track(artist: String = "Ana") = UnifiedTrack(
        id = "nav_1",
        source = SourceType.NAVIDROME,
        title = "Title",
        artist = artist,
        album = "Tides",
        albumId = "al-1"
    )
}
