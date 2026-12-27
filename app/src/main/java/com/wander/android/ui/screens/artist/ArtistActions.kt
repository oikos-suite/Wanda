package com.wander.android.ui.screens.artist

/** What an artist's page does with the whole of them; the rest is behind [onMore]. */
internal class ArtistActions(
    val onPlay: () -> Unit,
    val onRadio: () -> Unit,
    /**
     * Whether this account follows the artist, or null while that is still unknown.
     *
     * Null rather than false: drawing "Follow" and flipping it to "Following" a moment later reads
     * as the tap having failed, so the control waits until there is an answer to show.
     */
    val isFollowing: Boolean?,
    val onToggleFollow: () -> Unit,
    val onMore: () -> Unit
)
