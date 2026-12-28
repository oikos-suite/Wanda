package com.wander.android.ui.screens.playlist

/** What the playlist page keeps behind its last button; a null action is one this playlist does not have. */
internal class PlaylistMoreActions(
    val onPlayNext: () -> Unit,
    val onQueue: () -> Unit,
    val share: PlaylistShareActions,
    val onEditDetails: (() -> Unit)?,
    /** Turns the rows' buttons into grips to drag them by. */
    val onReorder: (() -> Unit)?
)
