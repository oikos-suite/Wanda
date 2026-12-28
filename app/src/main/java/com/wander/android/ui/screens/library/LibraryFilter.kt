package com.wander.android.ui.screens.library

import androidx.annotation.StringRes
import com.wander.android.R
import com.wander.android.data.model.LibrarySort
import com.wander.android.data.model.SourceType

/**
 * A chip on the Library's filter row, after the source. Most narrow the section's list and
 * combine: Liked and Offline together are the liked tracks on the device. A chip with a [group]
 * excludes the others of that group, so turning one on turns them off.
 *
 * An [order] chip reorders rather than narrows — Most played, Recent — and is the section's sort
 * while it is on: the sort button names it, and picking another order there turns it off.
 * Followed shares their group: it is a list of its own, kept by the server, that no order applies to.
 */
enum class LibraryFilter(
    @StringRes val label: Int,
    val group: FilterGroup? = null,
    val order: LibrarySort? = null
) {
    LIKED(R.string.library_filter_liked),
    OFFLINE(R.string.library_filter_offline),
    MOST_PLAYED(R.string.library_filter_most_played, FilterGroup.ORDER, LibrarySort.MOST_PLAYED),
    RECENT(R.string.library_filter_recent, FilterGroup.ORDER, LibrarySort.RECENTLY_PLAYED),
    FOLLOWED(R.string.library_filter_followed, FilterGroup.ORDER),
    SHARED(R.string.library_playlists_shared),
    IN_PROGRESS(R.string.library_filter_in_progress, FilterGroup.EPISODE),
    UNPLAYED(R.string.library_filter_unplayed, FilterGroup.EPISODE)
}

/** Chips of which at most one is on at a time. */
enum class FilterGroup { ORDER, EPISODE }

/**
 * The chips [this] section offers, in the row's order. Only those its lists can answer: albums
 * and playlists keep no liked state, and a playlist's tracks are not known here to be on the device.
 */
internal val LibraryTab.filters: List<LibraryFilter>
    get() = when (this) {
        LibraryTab.TRACKS -> listOf(
            LibraryFilter.LIKED,
            LibraryFilter.OFFLINE,
            LibraryFilter.MOST_PLAYED,
            LibraryFilter.RECENT
        )
        LibraryTab.ALBUMS -> listOf(LibraryFilter.OFFLINE, LibraryFilter.MOST_PLAYED, LibraryFilter.RECENT)
        LibraryTab.ARTISTS -> listOf(LibraryFilter.FOLLOWED, LibraryFilter.MOST_PLAYED)
        LibraryTab.GENRES -> emptyList()
        LibraryTab.PLAYLISTS -> listOf(LibraryFilter.SHARED)
        LibraryTab.PODCASTS -> listOf(LibraryFilter.IN_PROGRESS, LibraryFilter.UNPLAYED, LibraryFilter.OFFLINE)
    }

/** Whether [this] section's lists come from the music sources, so the source chip narrows them. */
internal val LibraryTab.bySource: Boolean
    get() = this != LibraryTab.PODCASTS

/** [this] with [filter] turned over: off if it was on, else on with the rest of its group off. */
internal fun Set<LibraryFilter>.toggled(filter: LibraryFilter): Set<LibraryFilter> = when {
    filter in this -> this - filter
    filter.group == null -> this + filter
    else -> filterNotTo(mutableSetOf()) { it.group == filter.group } + filter
}

/** The order an [LibraryFilter.order] chip that is on puts the list in, if one is on. */
internal val Set<LibraryFilter>.order: LibrarySort?
    get() = firstNotNullOfOrNull { it.order }

/**
 * [this] after [sort] is picked from [tab]'s sort button: its chip on when it has one, else every
 * order chip off, since the list is no longer in their order.
 */
internal fun Set<LibraryFilter>.afterSorting(tab: LibraryTab, sort: LibrarySort): Set<LibraryFilter> {
    val chip = tab.chipFor(sort)
    return when {
        chip == null -> filterNotTo(mutableSetOf()) { it.order != null }
        chip in this -> this
        else -> toggled(chip)
    }
}

/** The chip on [this] section's row that puts its list in [sort], if one does. */
internal fun LibraryTab.chipFor(sort: LibrarySort): LibraryFilter? = filters.firstOrNull { it.order == sort }

/** The chips [this] section offers here: Shared and Followed only with a server to ask. */
internal fun LibraryTab.offeredFilters(shared: Boolean, follows: Boolean): List<LibraryFilter> =
    filters.filter { (it != LibraryFilter.SHARED || shared) && (it != LibraryFilter.FOLLOWED || follows) }

/** What the filter row offers and stands at in one section, read once by the screen. */
internal class LibraryFilterRowState(
    val tab: LibraryTab,
    /** The chips [tab] can offer here: Shared and Followed need a paired server. */
    val offered: List<LibraryFilter>,
    val on: Set<LibraryFilter>,
    val sources: List<SourceType>,
    val source: SourceType?,
    /** Null where the list shown has no order to choose, such as the artists followed. */
    val sort: LibrarySort?
)
