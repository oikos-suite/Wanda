package com.wander.android.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.wander.android.ui.screens.social.JamUiState

/** What the sheet knows about the track and session when it builds its actions. */
internal class TrackActionState(
    val playable: Boolean,
    val hasDropFriends: Boolean,
    val jamState: JamUiState,
    /** Whether the long-pressed row already plays next, queues, likes and adds to a playlist by swiping. */
    val rowSwipes: Boolean = false
)

/** What each action does; a null callback means the caller does not offer that action. */
internal class TrackActionCallbacks(
    val onPlayNext: () -> Unit,
    val onAddToQueue: () -> Unit,
    val onShare: (() -> Unit)?,
    val onAddToPlaylist: (() -> Unit)?,
    val onStartRadio: (() -> Unit)?,
    val onOpenArtist: ((String) -> Unit)?,
    /** Given the track's album id; only offered when the track names one. */
    val onOpenAlbum: ((String) -> Unit)?,
    val onRemove: (() -> Unit)?,
    /** Null when the track cannot be downloaded, or already is or is on its way. */
    val onDownload: (() -> Unit)?,
    /** Null when there is no download to remove. */
    val onRemoveDownload: (() -> Unit)?,
    /** Whether [onRemoveDownload] asks first — and so closes the sheet with its own dialog. */
    val confirmsRemoveDownload: Boolean,
    val onResetProgress: (() -> Unit)?,
    val onMoveUp: (() -> Unit)? = null,
    val onMoveDown: (() -> Unit)? = null,
    val onSelect: (() -> Unit)? = null
)

/** The sheet's own state changes an action can trigger. */
internal class TrackActionSheetFlow(
    val onPickFriend: () -> Unit,
    val onChooseShare: () -> Unit,
    val animatedDismiss: () -> Unit
)

/** One thing a long-press menu offers, wherever it is drawn. */
@Immutable
internal class TrackMenuItem(
    val icon: ImageVector,
    val label: String,
    /** A second line under the label. Only the folded list under "More" has room for one. */
    val detail: String? = null,
    /** Removes something, so it is drawn in the error colour. */
    val danger: Boolean = false,
    /** Drawn as its icon alone, with [label] read out by a screen reader instead of shown. */
    val iconOnly: Boolean = false,
    /** For a setting rather than an errand, whether it is on; null for an errand. */
    val on: Boolean? = null,
    val onClick: () -> Unit
)

/** A way from the menu to the track's artist or album, drawn as a chip under the title. */
@Immutable
internal class TrackMenuLink(
    val label: String,
    /** An album chip shows the cover; an artist chip shows a face. */
    val album: Boolean,
    val onClick: () -> Unit
)

/**
 * A long-press menu — a track's, an album's, a playlist's, the player's — already split into the
 * places it is drawn: [tiles] in the sheet's one row, the first of them the reason the menu was
 * opened; [arc], the few that fan out above a lifted row under the thumb, before the heart and
 * "Everything" ([TrackMenuArc]); [place] for moving or removing the track in the list it sits in;
 * [more] folded away until asked for; [links] under the title.
 */
internal class TrackMenu(
    val tiles: List<TrackMenuItem>,
    val arc: List<TrackMenuItem>,
    val place: List<TrackMenuItem>,
    val more: List<TrackMenuItem>,
    val links: List<TrackMenuLink>
)
