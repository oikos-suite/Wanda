package com.wander.android.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.ArtistCredits
import com.wander.android.data.sources.agro.JamMode

/**
 * Lays out what [TrackActionsSheet] offers for a track.
 *
 * One row of tiles holds what a long press is most often for, four at most: in a jam, proposing
 * the track comes first and radio steps down into "More", since starting a radio mid-jam is rarely
 * the point; offline, the queue tiles are gone (the track would not play) and downloading takes
 * their place, because offline is exactly when a missing download is noticed. Liking, the artist
 * and the album live in the header instead, so they no longer cost a button each.
 */
internal fun buildTrackMenu(
    track: UnifiedTrack,
    state: TrackActionState,
    text: TrackMenuText,
    callbacks: TrackActionCallbacks,
    /** Hands the track to the jam this device is in; only offered while it is in one. */
    suggestToJam: () -> Unit,
    sheet: TrackActionSheetFlow
): TrackMenu {
    val dismiss = sheet.animatedDismiss
    val inJam = state.jamState.jam != null
    val jam = jamTile(state, text, suggestToJam, dismiss)
    val leading = leading(jam, state.playable, text, callbacks, dismiss)
    val links = trackLinks(track, state.playable, text, callbacks, dismiss)
    return TrackMenu(
        tiles = leading.tiles,
        arc = if (state.rowSwipes) {
            val download = callbacks.onDownload?.let {
                TrackMenuItem(Icons.Rounded.Download, text.download) { it(); dismiss() }
            }
            swipedRowArc(leading, links, download)
        } else {
            leading.quick
        },
        place = placeActions(text, callbacks, dismiss),
        more = displacedActions(state.playable, inJam, text, callbacks, dismiss) +
            otherActions(state, text, callbacks, sheet),
        links = links
    )
}

/**
 * The arc over a row that already swipes: playing next, queueing, liking and the playlist are a
 * swipe away there, so the arc gives their room to the jam, a radio, the artist, the album and
 * downloading — four at most, before "Everything".
 */
private fun swipedRowArc(
    leading: Leading,
    links: List<TrackMenuLink>,
    download: TrackMenuItem?
): List<TrackMenuItem> = listOfNotNull(
    leading.jam,
    leading.radio,
    links.firstOrNull { !it.album }?.let { TrackMenuItem(Icons.Rounded.Person, it.label, onClick = it.onClick) },
    links.firstOrNull { it.album }?.let { TrackMenuItem(Icons.Rounded.Album, it.label, onClick = it.onClick) },
    download
).take(MAX_SWIPED_ARC)

/** How many shapes the arc over a swiping row holds before "Everything". */
private const val MAX_SWIPED_ARC = 4

/** What a long press is most often for, each null where it is not offered. */
private class Leading(
    val jam: TrackMenuItem?,
    val next: TrackMenuItem?,
    val queue: TrackMenuItem?,
    val playlist: TrackMenuItem?,
    /** As a tile only offline, which is exactly when a missing download is noticed. */
    val download: TrackMenuItem?,
    /** As a tile only outside a jam: starting a radio mid-jam is rarely the point. */
    val radio: TrackMenuItem?
) {
    /** The sheet's row: four at most, since radio joins it only when no jam does. */
    val tiles get() = listOfNotNull(jam, next, queue, playlist, download, radio)

    /** The arc's shapes before the heart and "Everything": in a jam, the queue makes way for it. */
    val quick get() = listOfNotNull(jam, next, queue.takeIf { jam == null }, playlist, download)
}

private fun jamTile(
    state: TrackActionState,
    text: TrackMenuText,
    suggestToJam: () -> Unit,
    dismiss: () -> Unit
): TrackMenuItem? {
    val jam = state.jamState.jam ?: return null
    val label = if (jam.mode == JamMode.DEMOCRACY) text.jamSuggest else text.jamAdd
    return TrackMenuItem(Icons.Rounded.Groups, label) { suggestToJam(); dismiss() }
}

private fun leading(
    jam: TrackMenuItem?,
    playable: Boolean,
    text: TrackMenuText,
    callbacks: TrackActionCallbacks,
    dismiss: () -> Unit
) = Leading(
    jam = jam,
    next = TrackMenuItem(Icons.AutoMirrored.Rounded.PlaylistAdd, text.playNext) {
        callbacks.onPlayNext(); dismiss()
    }.takeIf { playable },
    queue = TrackMenuItem(Icons.AutoMirrored.Rounded.QueueMusic, text.queue) {
        callbacks.onAddToQueue(); dismiss()
    }.takeIf { playable },
    // Not gated on playability: the write is worth attempting whether or not the track would play.
    playlist = callbacks.onAddToPlaylist?.let {
        TrackMenuItem(Icons.Rounded.LibraryAdd, text.playlist) { it(); dismiss() }
    },
    // The request waits for the network rather than failing for want of it.
    download = callbacks.onDownload?.takeIf { !playable }?.let {
        TrackMenuItem(Icons.Rounded.Download, text.download) { it(); dismiss() }
    },
    radio = callbacks.onStartRadio?.takeIf { playable && jam == null }?.let {
        TrackMenuItem(Icons.Rounded.Radio, text.radio) { it(); dismiss() }
    }
)

/** What has no tile only because the row gave its place to something else. */
private fun displacedActions(
    playable: Boolean,
    inJam: Boolean,
    text: TrackMenuText,
    callbacks: TrackActionCallbacks,
    dismiss: () -> Unit
): List<TrackMenuItem> = buildList {
    if (playable) {
        callbacks.onDownload?.let {
            add(TrackMenuItem(Icons.Rounded.Download, text.download, text.downloadDetail) { it(); dismiss() })
        }
    }
    if (playable && inJam) {
        callbacks.onStartRadio?.let {
            add(TrackMenuItem(Icons.Rounded.Radio, text.radio, text.radioDetail) { it(); dismiss() })
        }
    }
}

private fun otherActions(
    state: TrackActionState,
    text: TrackMenuText,
    callbacks: TrackActionCallbacks,
    sheet: TrackActionSheetFlow
): List<TrackMenuItem> = buildList {
    val dismiss = sheet.animatedDismiss
    shareAction(state, text, callbacks, sheet)?.let(::add)
    callbacks.onSelect?.let {
        add(TrackMenuItem(Icons.Rounded.CheckCircle, text.select, text.selectDetail) { it(); dismiss() })
    }
    // These ask first, and the confirmation closes the sheet; see `TrackActionsSheet`.
    callbacks.onResetProgress?.let {
        add(TrackMenuItem(Icons.Rounded.RestartAlt, text.resetProgress, text.resetProgressDetail, onClick = it))
    }
    callbacks.onRemoveDownload?.let { remove ->
        add(
            TrackMenuItem(Icons.Rounded.Delete, text.removeDownload, text.removeDownloadDetail, danger = true) {
                remove()
                if (!callbacks.confirmsRemoveDownload) dismiss()
            }
        )
    }
}

private fun shareAction(
    state: TrackActionState,
    text: TrackMenuText,
    callbacks: TrackActionCallbacks,
    sheet: TrackActionSheetFlow
): TrackMenuItem? {
    val link = callbacks.onShare != null
    if (!link && !state.hasDropFriends) return null
    val detail = when {
        link && state.hasDropFriends -> text.shareLinkOrFriend
        link -> text.shareLink
        else -> text.shareFriend
    }
    return TrackMenuItem(Icons.Rounded.Share, text.share, detail) {
        if (link) sheet.onChooseShare() else sheet.onPickFriend()
    }
}

/**
 * Up and down stay beside the drag grip for anyone who cannot drag, as icons: the label is read
 * out, and the row keeps its room for what removing is called.
 */
private fun placeActions(text: TrackMenuText, callbacks: TrackActionCallbacks, dismiss: () -> Unit) = buildList {
    callbacks.onMoveUp?.let {
        add(TrackMenuItem(Icons.Rounded.ArrowUpward, text.moveUp, iconOnly = true) { it(); dismiss() })
    }
    callbacks.onMoveDown?.let {
        add(TrackMenuItem(Icons.Rounded.ArrowDownward, text.moveDown, iconOnly = true) { it(); dismiss() })
    }
    callbacks.onRemove?.let { add(TrackMenuItem(Icons.Rounded.Delete, text.remove, danger = true) { it(); dismiss() }) }
}

/**
 * One chip per artist when the credit lists several — opening a page for "A, B & C" found nobody.
 * Where the split may have broken one act's name apart, the whole credit stays first.
 */
private fun trackLinks(
    track: UnifiedTrack,
    playable: Boolean,
    text: TrackMenuText,
    callbacks: TrackActionCallbacks,
    dismiss: () -> Unit
): List<TrackMenuLink> = buildList {
    val openArtist = callbacks.onOpenArtist
    // An artist's page is fetched from the source, so like the queue it waits for a playable track.
    if (playable && openArtist != null) {
        ArtistCredits.choices(track.artist).take(MAX_ARTIST_ACTIONS).forEach { name ->
            add(TrackMenuLink(name, album = false) { openArtist(name); dismiss() })
        }
    }
    // Not gated on playability: the album page is there to look at whether or not the track
    // would play right now.
    val albumId = track.albumId?.takeIf { it.isNotBlank() }
    val openAlbum = callbacks.onOpenAlbum
    if (albumId != null && openAlbum != null) {
        val title = track.album?.takeIf { it.isNotBlank() } ?: text.album
        add(TrackMenuLink(title, album = true) { openAlbum(albumId); dismiss() })
    }
}

/** Past this many a menu stops being a menu and becomes a list of names. */
internal const val MAX_ARTIST_ACTIONS = 4
