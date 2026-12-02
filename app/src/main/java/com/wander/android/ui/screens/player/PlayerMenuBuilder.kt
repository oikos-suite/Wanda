package com.wander.android.ui.screens.player

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.ArtistCredits
import com.wander.android.ui.components.MAX_ARTIST_ACTIONS
import com.wander.android.ui.components.TrackMenu
import com.wander.android.ui.components.TrackMenuItem
import com.wander.android.ui.components.TrackMenuLink

/** Where the player's menu leads; a null entry is one this track or this player cannot offer. */
internal class PlayerMenuActions(
    val onOpenQueue: () -> Unit,
    val onToggleRadio: () -> Unit,
    val onOpenSleepTimer: () -> Unit,
    val onOpenSpeedPitch: () -> Unit,
    val onAddToQueue: () -> Unit,
    val onAddToPlaylist: (() -> Unit)?,
    val onShare: (() -> Unit)?,
    val onOpenEqualizer: (() -> Unit)?,
    val onOpenChapters: (() -> Unit)?,
    val onOpenTranscript: (() -> Unit)?,
    val onOpenSourcePicker: (() -> Unit)?,
    val onOpenAudioTrackPicker: (() -> Unit)?,
    val onJamAction: (() -> Unit)?,
    val onOpenArtist: ((String) -> Unit)?,
    val onOpenAlbum: (() -> Unit)?
)

/** What the player's settings stand at as its menu opens. */
internal class PlayerMenuState(val isRadioMode: Boolean, val isSleepTimerOn: Boolean)

/** Every label the player's menu shows, resolved once in composition. */
internal class PlayerMenuText(
    /** "Queue (12)": the queue's tile says how much is in it. */
    val queue: String,
    val radio: String,
    val sleepTimer: String,
    val speed: String,
    val addToQueue: String,
    val addToPlaylist: String,
    val share: String,
    val equalizer: String,
    val chapters: String,
    val transcript: String,
    val source: String,
    val audioLanguage: String,
    val jam: String
)

/**
 * The player's ⋮ menu, laid out like a track's long-press menu: the queue, then the radio, the
 * sleep timer and the speed as the row of tiles — the radio and the timer are settings, so their
 * tiles show whether they are on and the radio's keeps the menu open — and everything else under
 * "More". The artist and album are chips under the title, the heart sits beside it.
 *
 * No "Play next": this track is the one playing, so it would only queue a copy of itself straight
 * behind itself.
 */
internal fun buildPlayerMenu(
    track: UnifiedTrack,
    state: PlayerMenuState,
    text: PlayerMenuText,
    actions: PlayerMenuActions,
    dismiss: () -> Unit
): TrackMenu {
    fun closing(action: () -> Unit): () -> Unit = {
        action()
        dismiss()
    }
    val tiles = listOf(
        TrackMenuItem(Icons.AutoMirrored.Rounded.QueueMusic, text.queue, onClick = closing(actions.onOpenQueue)),
        TrackMenuItem(Icons.Rounded.Radio, text.radio, on = state.isRadioMode, onClick = actions.onToggleRadio),
        TrackMenuItem(
            Icons.Rounded.Bedtime,
            text.sleepTimer,
            on = state.isSleepTimerOn,
            onClick = closing(actions.onOpenSleepTimer)
        ),
        TrackMenuItem(Icons.Rounded.Speed, text.speed, onClick = closing(actions.onOpenSpeedPitch))
    )
    val more = listOfNotNull(
        TrackMenuItem(Icons.AutoMirrored.Rounded.QueueMusic, text.addToQueue, onClick = closing(actions.onAddToQueue)),
        actions.onAddToPlaylist?.let {
            TrackMenuItem(Icons.Rounded.LibraryAdd, text.addToPlaylist, onClick = closing(it))
        },
        actions.onShare?.let { TrackMenuItem(Icons.Rounded.Share, text.share, onClick = closing(it)) },
        actions.onOpenEqualizer?.let { TrackMenuItem(Icons.Rounded.Equalizer, text.equalizer, onClick = closing(it)) },
        actions.onOpenChapters?.let { TrackMenuItem(Icons.Rounded.Bookmark, text.chapters, onClick = closing(it)) },
        actions.onOpenTranscript?.let {
            TrackMenuItem(Icons.AutoMirrored.Rounded.Notes, text.transcript, onClick = closing(it))
        },
        actions.onOpenSourcePicker?.let { TrackMenuItem(Icons.Rounded.SwapHoriz, text.source, onClick = closing(it)) },
        actions.onOpenAudioTrackPicker?.let {
            TrackMenuItem(Icons.Rounded.Translate, text.audioLanguage, onClick = closing(it))
        },
        actions.onJamAction?.let { TrackMenuItem(Icons.Rounded.Groups, text.jam, onClick = closing(it)) }
    )
    val links = playerLinks(track, actions, dismiss)
    return TrackMenu(tiles = tiles, quick = tiles, place = emptyList(), more = more, links = links)
}

/** One chip per credited artist — "A, B & C" is nobody's page — then the album's. */
private fun playerLinks(track: UnifiedTrack, actions: PlayerMenuActions, dismiss: () -> Unit) = buildList {
    actions.onOpenArtist?.let { open ->
        ArtistCredits.choices(track.artist).take(MAX_ARTIST_ACTIONS).forEach { name ->
            add(TrackMenuLink(name, album = false) { open(name); dismiss() })
        }
    }
    val album = track.album?.takeIf { it.isNotBlank() }
    val openAlbum = actions.onOpenAlbum
    if (album != null && openAlbum != null) {
        add(TrackMenuLink(album, album = true) { openAlbum(); dismiss() })
    }
}
