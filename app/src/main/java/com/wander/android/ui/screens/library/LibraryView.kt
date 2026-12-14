package com.wander.android.ui.screens.library

/** How a Library list lays its items out: rows, a grid of covers, or the sound map of its tracks. */
enum class LibraryView { LIST, GRID, MAP }

/**
 * The layouts [this] tab can switch between, in the toggle's order; empty for a tab that is
 * always a list. Albums and artists have a grid of covers; tracks have the sound map, where each
 * song sits by its tempo and its energy.
 */
internal val LibraryTab.views: List<LibraryView>
    get() = when (this) {
        LibraryTab.ALBUMS, LibraryTab.ARTISTS -> listOf(LibraryView.LIST, LibraryView.GRID)
        LibraryTab.TRACKS -> listOf(LibraryView.LIST, LibraryView.MAP)
        else -> emptyList()
    }

/** Whether [this] tab offers a switch at all. */
internal val LibraryTab.offersViews: Boolean
    get() = views.isNotEmpty()

/** Where a tab starts before anyone switches it: covers for albums and artists, rows otherwise. */
internal val LibraryTab.defaultView: LibraryView
    get() = if (LibraryView.GRID in views) LibraryView.GRID else LibraryView.LIST
