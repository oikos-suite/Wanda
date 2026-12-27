package com.wander.android.ui.screens.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ConnectedToggleGroup
import com.wander.android.ui.components.PageBackButton
import com.wander.android.ui.components.PageInset
import com.wander.android.ui.theme.pageTitle

/**
 * The top of the screen: back and the circle's recap as round buttons, then how many things are new
 * over a large "Activity".
 */
@Composable
internal fun ActivityHero(
    unread: Int,
    onBack: () -> Unit,
    onOpenCircleRecap: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(8.dp)
        ) {
            PageBackButton(onClick = onBack)
            PageBackButton(
                onClick = onOpenCircleRecap,
                icon = Icons.Rounded.Diversity3,
                label = stringResource(R.string.social_circle_recap)
            )
        }
        Column(Modifier.padding(start = PageInset, end = PageInset, top = 20.dp)) {
            if (unread > 0) {
                Text(
                    text = pluralStringResource(R.plurals.activity_new_count, unread, unread),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(stringResource(R.string.common_activity), style = MaterialTheme.typography.pageTitle())
        }
    }
}

/** The four slices of the feed as one connected group. */
@Composable
internal fun ActivityFilters(filter: ActivityFilter, onSelect: (ActivityFilter) -> Unit) {
    ConnectedToggleGroup(
        options = ActivityFilter.entries,
        selected = filter,
        label = { stringResource(it.label) },
        onSelect = onSelect,
        uncheckedContainer = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
    )
}

/** Says which of the four lists is empty, because "nothing here" under a filter is ambiguous. */
@Composable
internal fun ActivityEmptyState(filter: ActivityFilter, releasesUnsupported: Boolean) {
    val message = stringResource(
        when {
            releasesUnsupported && filter == ActivityFilter.RELEASES -> R.string.activity_empty_releases_unsupported
            filter == ActivityFilter.ALL -> R.string.activity_empty_all
            filter == ActivityFilter.CIRCLE -> R.string.activity_empty_circle
            filter == ActivityFilter.SHARED -> R.string.activity_empty_shared
            else -> R.string.activity_empty_releases
        }
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
