package com.wander.android.ui.screens.album

/** What a record's or a playlist's page does with the whole of it; the rest is behind [onMore]. */
internal class CollectionActions(
    val onPlay: () -> Unit,
    val onShuffle: () -> Unit,
    /** Keeps every track on the phone. Null when there is nothing left to download. */
    val onDownload: (() -> Unit)?,
    val downloadLabel: Int,
    val onMore: () -> Unit
)
