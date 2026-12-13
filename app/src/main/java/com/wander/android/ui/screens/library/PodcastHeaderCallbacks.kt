package com.wander.android.ui.screens.library

/** What the subscriptions header can do; Refresh and the OPML pair live behind its "More". */
internal class PodcastHeaderCallbacks(
    val onBack: () -> Unit,
    val onSearch: () -> Unit,
    val onAdd: () -> Unit,
    val onRefresh: () -> Unit,
    val onImport: () -> Unit,
    val onExport: () -> Unit
)
