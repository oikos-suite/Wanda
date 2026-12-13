package com.wander.android.ui.screens.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.sources.agro.AgroProfile
import com.wander.android.data.sources.agro.AgroTasteMatch
import com.wander.android.data.sources.agro.FriendState
import com.wander.android.ui.components.GroupedItemGap
import com.wander.android.ui.components.groupedItemShape

/**
 * How much the two of you overlap, and the artists you share.
 *
 * Where the answer is missing the section says why: an empty score and a score someone chose not to
 * share look identical, and only one of them is worth explaining.
 */
internal fun LazyListScope.tasteMatchSection(profile: AgroProfile, match: AgroTasteMatch?) {
    item(key = "taste") {
        Column {
            SectionTitle(stringResource(R.string.social_taste_match), top = 32.dp)
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                when {
                    match != null -> {
                        Text(
                            text = stringResource(R.string.social_percent_in_common, match.score.toString()),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        LinearWavyProgressIndicator(
                            progress = { match.score / 100f },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        )
                    }
                    profile.friendState != FriendState.ACCEPTED -> Explanation(
                        stringResource(R.string.common_will_see_once_friends)
                    )
                    !profile.showStats -> Explanation(
                        stringResource(R.string.social_keeps_stats_private, profile.name)
                    )
                    else -> Explanation(stringResource(R.string.social_not_enough_listening_between_yet))
                }
            }
        }
    }

    if (match != null && match.sharedArtists.isNotEmpty()) {
        item(key = "shared_header") {
            Text(
                text = stringResource(R.string.social_artists_both_play),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 10.dp)
            )
        }
        itemsIndexed(match.sharedArtists, key = { _, entry -> "shared_" + entry.name }) { index, entry ->
            SharedArtistRow(entry.name, index, match.sharedArtists.size)
        }
    }
}

@Composable
private fun Explanation(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * One artist you both play, as a row of a group like the menu's links: the artist's mark in a
 * tinted circle, then the name. Only a name comes back from the server, so the row leads nowhere
 * and does not pretend to.
 */
@Composable
private fun SharedArtistRow(name: String, index: Int, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = if (index == 0) 0.dp else GroupedItemGap)
            .clip(groupedItemShape(index, count))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .heightIn(min = SharedRowHeight)
            .padding(start = 10.dp, end = 16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
        ) {
            Icon(
                Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 14.dp)
        )
    }
}

private val SharedRowHeight = 56.dp
