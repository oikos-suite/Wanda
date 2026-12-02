package com.wander.android.ui.screens.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.shortNameRes
import com.wander.android.ui.components.SlidingPillTrack
import com.wander.android.ui.components.SourceChipMark

/** One choice on the Library's filter track: every source, one source, or friends' playlists. */
private sealed interface FilterOption {
    data object All : FilterOption
    data class Source(val type: SourceType) : FilterOption
    data object Shared : FilterOption
}

/**
 * Where the Library's lists come from, as one sliding-pill track under the section track: "All",
 * then each connected source, and on Playlists one more stop for the playlists friends shared.
 *
 * Shared is a place playlists come from like a source is, so it sits on the same track rather than
 * on a switch of its own. One choice for every section, the way Home's filter answers too.
 * Absent on the sections it does not narrow, and when there is nothing to choose between.
 */
@Composable
internal fun LibraryFilterTrack(
    tab: LibraryTab?,
    browse: LibraryBrowseViewModel,
    sharedAvailable: Boolean
) {
    val source by browse.selectedSource.collectAsStateWithLifecycle()
    val scope by browse.playlistScope.collectAsStateWithLifecycle()
    val onPlaylists = tab == LibraryTab.PLAYLISTS
    val options = buildList {
        add(FilterOption.All)
        browse.availableSources.forEach { add(FilterOption.Source(it)) }
        if (onPlaylists && sharedAvailable) add(FilterOption.Shared)
    }
    val chosen = when {
        onPlaylists && scope == PlaylistScope.SHARED -> FilterOption.Shared
        else -> source?.let(FilterOption::Source) ?: FilterOption.All
    }
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = tab != null && tab !in UnfilteredTabs && options.size > 2,
        enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp)
        ) {
            SlidingPillTrack(
                count = options.size,
                selected = options.indexOf(chosen),
                onSelect = { index ->
                    when (val picked = options[index]) {
                        FilterOption.Shared -> browse.setPlaylistScope(PlaylistScope.SHARED)
                        FilterOption.All -> pick(browse, null)
                        // Choosing the chosen source again goes back to every source.
                        is FilterOption.Source -> pick(browse, picked.type.takeIf { picked != chosen })
                    }
                }
            ) { index, isChosen -> FilterLabel(options[index], isChosen) }
        }
    }
}

private fun pick(browse: LibraryBrowseViewModel, source: SourceType?) {
    browse.setPlaylistScope(PlaylistScope.YOURS)
    browse.selectSource(source)
}

@Composable
private fun FilterLabel(option: FilterOption, chosen: Boolean) {
    when (option) {
        FilterOption.All -> SourceChipMark(null, chosen)
        is FilterOption.Source -> SourceChipMark(option.type, chosen)
        FilterOption.Shared -> Icon(
            Icons.Rounded.Group,
            contentDescription = null,
            modifier = Modifier.padding(end = 6.dp).size(20.dp)
        )
    }
    Text(
        text = stringResource(
            when (option) {
                FilterOption.All -> R.string.common_all
                is FilterOption.Source -> option.type.shortNameRes
                FilterOption.Shared -> R.string.library_playlists_shared
            }
        ),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        softWrap = false
    )
}

/** Sections whose lists do not come from the music sources, so the track has nothing to narrow. */
private val UnfilteredTabs = setOf(LibraryTab.PODCASTS, LibraryTab.FOLLOWED)
