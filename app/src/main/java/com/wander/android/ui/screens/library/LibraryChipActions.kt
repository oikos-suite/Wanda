package com.wander.android.ui.screens.library

import com.wander.android.data.model.LibrarySort
import com.wander.android.data.model.SourceType

/** What the chips under the sections change. */
internal class LibraryChipActions(
    val onToggle: (LibraryTab, LibraryFilter) -> Unit,
    val onSource: (SourceType?) -> Unit,
    val onSort: (LibraryTab, LibrarySort) -> Unit,
    /** Null where no connected source can hold a new playlist. */
    val onNewPlaylist: (() -> Unit)?
)
