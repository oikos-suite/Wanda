package com.wander.android.ui.screens.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.ui.components.ConnectedToggleGroup

/**
 * The one row of chips under the sections: where the list comes from first, as a chip that opens a
 * menu, then the section's own filters. Changing section fades one set of chips into the next.
 * Absent when a section has nothing to choose, so its list moves up into the room.
 */
@Composable
internal fun LibraryFilterRow(
    state: LibraryFilterRowState?,
    onToggle: (LibraryTab, LibraryFilter) -> Unit,
    onSource: (SourceType?) -> Unit
) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = state,
        contentKey = { it?.tab },
        transitionSpec = {
            fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) using
                SizeTransform(clip = false) { _, _ -> motion.defaultSpatialSpec() }
        },
        label = "libraryFilters"
    ) { shown ->
        val bySource = shown != null && shown.tab.bySource && shown.sources.size > 1
        if (shown == null || (!bySource && shown.offered.isEmpty())) return@AnimatedContent
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp)
        ) {
            if (bySource) LibrarySourceChip(shown.sources, shown.source, onSource)
            // Artists: the library or those followed, as one connected pair. Followed is a list of
            // its own that no order applies to, so the order chips stand only beside the library.
            val pair = shown.tab == LibraryTab.ARTISTS && LibraryFilter.FOLLOWED in shown.offered
            val followed = LibraryFilter.FOLLOWED in shown.on
            if (pair) FollowedPair(followed) { onToggle(shown.tab, LibraryFilter.FOLLOWED) }
            shown.offered.filterNot { pair && (it == LibraryFilter.FOLLOWED || followed) }.forEach { filter ->
                LibraryFilterChip(filter, selected = filter in shown.on) { onToggle(shown.tab, filter) }
            }
        }
    }
}

@Composable
private fun FollowedPair(followed: Boolean, onToggle: () -> Unit) {
    ConnectedToggleGroup(
        options = listOf(false, true),
        selected = followed,
        label = { stringResource(if (it) R.string.library_filter_followed else R.string.library_filter_all_artists) },
        onSelect = { if (it != followed) onToggle() },
        uncheckedContainer = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.width(PairWidth).height(40.dp)
    )
}

/**
 * One filter: outlined while off; on, it fills, rounds off into a pill and its icon swells a little,
 * on the theme's fast spring. Liked's heart takes the colour a liked heart has everywhere else.
 */
@Composable
private fun LibraryFilterChip(filter: LibraryFilter, selected: Boolean, onClick: () -> Unit) {
    val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val corner by animateDpAsState(
        targetValue = if (selected) PillCorner else RestCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "filterChipCorner"
    )
    val swell by animateFloatAsState(if (selected) ICON_SWELL else 1f, spring, label = "filterChipIcon")
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(stringResource(filter.label), maxLines = 1, softWrap = false) },
        leadingIcon = {
            Icon(
                imageVector = filter.icon,
                contentDescription = null,
                tint = if (selected && filter == LibraryFilter.LIKED) scheme.primary else LocalContentColor.current,
                modifier = Modifier
                    .size(FilterChipDefaults.IconSize)
                    .graphicsLayer {
                        scaleX = swell
                        scaleY = swell
                    }
            )
        },
        shape = RoundedCornerShape(corner),
        colors = FilterChipDefaults.filterChipColors(
            iconColor = scheme.onSurfaceVariant,
            selectedContainerColor = scheme.secondaryContainer,
            selectedLabelColor = scheme.onSecondaryContainer,
            selectedLeadingIconColor = scheme.onSecondaryContainer
        )
    )
}

private val LibraryFilter.icon: ImageVector
    get() = when (this) {
        LibraryFilter.LIKED -> Icons.Rounded.Favorite
        LibraryFilter.OFFLINE -> Icons.Rounded.DownloadDone
        LibraryFilter.MOST_PLAYED -> Icons.AutoMirrored.Rounded.TrendingUp
        LibraryFilter.RECENT -> Icons.Rounded.History
        LibraryFilter.FOLLOWED -> Icons.Rounded.HowToReg
        LibraryFilter.SHARED -> Icons.Rounded.Group
        LibraryFilter.IN_PROGRESS -> Icons.Rounded.Timelapse
        LibraryFilter.UNPLAYED -> Icons.Rounded.FiberManualRecord
    }

private val PairWidth = 220.dp
private val RestCorner = 8.dp
private val PillCorner = 16.dp
private const val ICON_SWELL = 1.12f
