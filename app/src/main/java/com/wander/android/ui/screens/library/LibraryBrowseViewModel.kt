package com.wander.android.ui.screens.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.wander.android.core.database.dao.LibraryArtistRow
import com.wander.android.core.database.dao.LibraryGenreRow
import com.wander.android.data.model.LibrarySort
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.LibraryBrowseRepository
import com.wander.android.data.repository.MusicRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * The Library's lists — what each tab shows, in which order, from which sources, through which
 * filters.
 *
 * Apart from [LibraryViewModel], which keeps the sections, the refresh and what a long-press does:
 * both resolve to one instance per Library destination, so the pages and the screen agree.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LibraryBrowseViewModel @Inject constructor(
    musicRepository: MusicRepository,
    private val browse: LibraryBrowseRepository,
    private val libraryPlayback: LibraryPlaybackCoordinator,
    private val prefs: LibraryBrowsePrefs,
    private val savedState: SavedStateHandle
) : ViewModel() {

    /** The orders last picked on each sort button, an order chip's aside; see [sorts]. */
    private val pickedSorts = MutableStateFlow(
        LibraryTab.entries
            .filter { it.sortOptions.isNotEmpty() }
            .associateWith { tab ->
                // A stored order the tab no longer offers falls back rather than sorting by it, and
                // one that is now a chip's leaves the button at the default with that chip on.
                prefs.sortFor(tab, tab.defaultSort)
                    .takeIf { it in tab.sortOptions && tab.chipFor(it) == null }
                    ?: tab.defaultSort
            }
    )

    private val _filters = MutableStateFlow(
        LibraryTab.entries.associateWith { tab ->
            val kept = prefs.filtersFor(tab)
            val stored = prefs.sortFor(tab, tab.defaultSort)
            if (tab.chipFor(stored) != null) kept.afterSorting(tab, stored) else kept
        }
    )

    /** The chips on in each section, remembered section by section. */
    val filters: StateFlow<Map<LibraryTab, Set<LibraryFilter>>> = _filters.asStateFlow()

    fun toggleFilter(tab: LibraryTab, filter: LibraryFilter) =
        setFilters(tab, _filters.value[tab].orEmpty().toggled(filter))

    /** [filter] alone in [tab], for a shortcut that names one way of seeing it ("Liked songs"). */
    fun showOnly(tab: LibraryTab, filter: LibraryFilter) = setFilters(tab, setOf(filter))

    private fun setFilters(tab: LibraryTab, filters: Set<LibraryFilter>) {
        _filters.update { it + (tab to filters) }
        prefs.setFilters(tab, filters)
    }

    /**
     * The order each sortable tab is in: an order chip's while one is on, else the one last picked.
     * A tab missing here has no order to choose.
     */
    val sorts: StateFlow<Map<LibraryTab, LibrarySort>> = combine(pickedSorts, _filters, ::sortsOf)
        .stateIn(viewModelScope, SharingStarted.Eagerly, sortsOf(pickedSorts.value, _filters.value))

    /** Picks [sort] on [tab]'s sort button; an order a chip stands for turns that chip on instead. */
    fun setSort(tab: LibraryTab, sort: LibrarySort) {
        if (sort !in tab.sortOptions) return
        setFilters(tab, _filters.value[tab].orEmpty().afterSorting(tab, sort))
        if (tab.chipFor(sort) != null) return
        pickedSorts.update { it + (tab to sort) }
        prefs.setSort(tab, sort)
    }

    private fun sortOf(tab: LibraryTab): Flow<LibrarySort> =
        sorts.map { it[tab] ?: tab.defaultSort }.distinctUntilChanged()

    private fun filtersOf(tab: LibraryTab): Flow<Set<LibraryFilter>> =
        _filters.map { it[tab].orEmpty() }.distinctUntilChanged()

    private val _views = MutableStateFlow(
        LibraryTab.entries.filter { it.offersViews }.associateWith { prefs.viewFor(it, it.defaultView) }
    )

    /** The chosen layout of each tab that [offersViews]. A tab missing here is always a list. */
    val views: StateFlow<Map<LibraryTab, LibraryView>> = _views.asStateFlow()

    fun setView(tab: LibraryTab, view: LibraryView) {
        if (view !in tab.views) return
        _views.update { it + (tab to view) }
        prefs.setView(tab, view)
    }

    // Configured sources only — not every registered backend, the same accessor Home's own source
    // filter uses. A source no one is signed into (Deezer before login, say) has nothing to filter
    // by and reads as a broken chip that always returns zero tracks.
    val availableSources: List<SourceType> = musicRepository.configuredSources().sorted()

    /** The sources every list is narrowed to; empty for "every source". */
    private val sources = MutableStateFlow<Set<SourceType>>(emptySet())

    /**
     * The one source the filter row shows as chosen, null for "All" — Home's row and its rule, so
     * the two filters look and answer alike. Kept as a set underneath: every list narrows by one.
     */
    val selectedSource: StateFlow<SourceType?> = sources
        .map { it.singleOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** [source] alone, or every source (including one that connects later) for null. */
    fun selectSource(source: SourceType?) {
        sources.value = source?.let(::setOf) ?: emptySet()
    }

    /**
     * The narrowing itself, empty for every source. Playlists are not all in Room — a backend's
     * come from the network — so that page filters what it holds against this, where the other
     * lists are narrowed in SQL.
     */
    val sourceFilter: StateFlow<Set<SourceType>> = sources.asStateFlow()

    val tracks: Flow<PagingData<UnifiedTrack>> = combine(sortOf(LibraryTab.TRACKS), sources, ::Pair)
        .flatMapLatest { (sort, filter) -> browse.pagedTracks(sort, filter) }
        .cachedIn(viewModelScope)

    /**
     * Tracks with Liked or Offline on, read whole rather than paged — the liked and the downloaded
     * are a slice of the library, not all of it. Both on, the liked tracks on the device. Empty
     * while neither is on, when [tracks] is the list.
     */
    val filteredTracks: StateFlow<List<UnifiedTrack>> =
        combine(filtersOf(LibraryTab.TRACKS), sortOf(LibraryTab.TRACKS), sources, ::Triple)
            .flatMapLatest { (filters, sort, filter) ->
                val liked = LibraryFilter.LIKED in filters
                when {
                    liked && LibraryFilter.OFFLINE in filters ->
                        browse.likedTracks(sort, filter).map { tracks -> tracks.filter(UnifiedTrack::isKeptOffline) }
                    liked -> browse.likedTracks(sort, filter)
                    LibraryFilter.OFFLINE in filters -> browse.downloadedTracks(sort, filter)
                    else -> flowOf(emptyList())
                }
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** How many tracks the Tracks section holds unfiltered, for its header and its Play button. */
    val trackCount: StateFlow<Int> = sources
        .flatMapLatest { filter -> browse.trackCount(filter) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Every album, or with Offline on the ones with something downloaded. */
    val albums: StateFlow<List<UnifiedAlbum>> =
        combine(sortOf(LibraryTab.ALBUMS), filtersOf(LibraryTab.ALBUMS), sources, ::Triple)
            .flatMapLatest { (sort, filters, filter) ->
                if (LibraryFilter.OFFLINE in filters) {
                    browse.offlineAlbums(sort, filter)
                } else {
                    browse.albums(sort, filter)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The Recent row, drawn from [albums] so it honours the same source filter. */
    val recentAlbums: StateFlow<List<UnifiedAlbum>> = combine(
        albums,
        musicRepository.getRecentlyAddedAlbumIdsFlow()
    ) { albums, recentIds ->
        val byId = albums.associateBy { it.id }
        recentIds.mapNotNull(byId::get)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val artists: StateFlow<List<LibraryArtistRow>> = combine(sortOf(LibraryTab.ARTISTS), sources, ::Pair)
        .flatMapLatest { (sort, filter) -> browse.artists(sort, filter) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val genres: StateFlow<List<LibraryGenreRow>> = sources
        .flatMapLatest { filter -> browse.genres(filter) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The genre the Genres page has open, or null for the list of genres. */
    val openGenre: StateFlow<String?> = savedState.getStateFlow<String?>(KEY_GENRE, null)

    fun openGenre(genre: String?) { savedState[KEY_GENRE] = genre }

    val genreTracks: StateFlow<List<UnifiedTrack>> = combine(openGenre, sources, ::Pair)
        .flatMapLatest { (genre, filter) -> genre?.let { browse.genreTracks(it, filter) } ?: flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val tracksSort: LibrarySort
        get() = sorts.value[LibraryTab.TRACKS] ?: LibraryTab.TRACKS.defaultSort

    /** Plays [track] with the rest of the Tracks tab, in the order and filter it is shown in. */
    fun playFromLibrary(track: UnifiedTrack) =
        libraryPlayback.playFromLibrary(viewModelScope, track, tracksSort, sources.value)

    fun playAllTracks() = libraryPlayback.playLibrary(viewModelScope, tracksSort, sources.value, shuffled = false)

    fun shuffleAllTracks() = libraryPlayback.playLibrary(viewModelScope, tracksSort, sources.value, shuffled = true)

    private companion object {
        const val KEY_GENRE = "library_open_genre"
    }
}

/** The order each tab is in: an order chip's that is on, else the one [picked] on its button. */
private fun sortsOf(
    picked: Map<LibraryTab, LibrarySort>,
    filters: Map<LibraryTab, Set<LibraryFilter>>
): Map<LibraryTab, LibrarySort> = picked.mapValues { (tab, sort) -> filters[tab].orEmpty().order ?: sort }

/** What the Offline filter keeps of a track list: downloaded, local files and episodes aside. */
internal val UnifiedTrack.isKeptOffline: Boolean
    get() = isDownloaded && source != SourceType.LOCAL && !isEpisode
