package com.wander.android.ui.screens.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.ui.components.ConnectedToggleGroup
import com.wander.android.ui.components.ImmersiveHero
import com.wander.android.ui.components.RoundBackButton

/** A band, not a page opener — there is a list under this and it is the point of the screen. */
private const val ACTIVITY_ASPECT = 1.56f

/**
 * The top of the screen, on the shape the rest of the app opens on: back and the circle's recap as
 * round buttons over a colour wash, then how many things are new over a large "Activity".
 */
@Composable
internal fun ActivityHero(
    unread: Int,
    onBack: () -> Unit,
    onOpenCircleRecap: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val wash = listOf(scheme.primaryContainer, scheme.surfaceContainerHigh, scheme.surface)
    ImmersiveHero(
        aspect = ACTIVITY_ASPECT,
        backdrop = {
            Spacer(
                modifier = Modifier.fillMaxSize().drawBehind {
                    val centre = Offset(size.width * 0.3f, size.height * 0.2f)
                    drawRect(Brush.radialGradient(wash, center = centre, radius = size.width))
                }
            )
        },
        overlay = {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                RoundBackButton(onClick = onBack)
                RoundBackButton(
                    onClick = onOpenCircleRecap,
                    icon = Icons.Rounded.Diversity3,
                    label = stringResource(R.string.social_circle_recap)
                )
            }
        },
        caption = {
            if (unread > 0) {
                Text(
                    text = pluralStringResource(R.plurals.activity_new_count, unread, unread),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = scheme.primary
                )
            }
            Text(
                text = stringResource(R.string.common_activity),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold
            )
        }
    )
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
