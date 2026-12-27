package com.wander.android.ui.screens.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.UnifiedArtist
import com.wander.android.ui.components.ArtistMonogram
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.PageInset
import com.wander.android.ui.components.PersonShape
import com.wander.android.ui.components.arrives

/** The artists a search matched, one to a row, opened by name and id as in [artistResultsSection]. */
internal fun LazyListScope.artistRows(artists: List<UnifiedArtist>, onOpenArtist: (String, String?) -> Unit) {
    itemsIndexed(
        items = artists,
        key = { _, artist -> artist.id },
        contentType = { _, _ -> "artist" }
    ) { index, artist ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .animateItem()
                .arrives(index)
                .fillMaxWidth()
                .clickable(role = Role.Button) { onOpenArtist(artist.name, artist.id) }
                .padding(horizontal = PageInset, vertical = 8.dp)
        ) {
            val face = Modifier.size(FaceSize)
            if (artist.coverArtUrl.isNullOrBlank()) {
                ArtistMonogram(artist.name, face.clip(PersonShape), MaterialTheme.typography.titleMedium)
            } else {
                Artwork(artist.coverArtUrl, contentDescription = null, FaceSize, face, PersonShape)
            }
            Text(
                text = artist.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private val FaceSize = 52.dp
