package com.wander.android.ui.screens.home

/** What the top of Home does with the music on it. */
internal class HomeHeroActions(
    val onResume: () -> Unit,
    val onShuffle: () -> Unit,
    val onOpenAlbum: (String) -> Unit
)
