package com.wander.android.ui.screens.search.living

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.search.matchedLetters
import com.wander.android.data.model.InstantMatch
import com.wander.android.ui.theme.sectionTitle

/** A row's title and artist, the letters typed so far lit in the title. */
@Composable
internal fun RowWords(match: InstantMatch, query: String, selected: Boolean?, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = litTitle(match.title, query, scheme.primary),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = creditOf(match),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected == true) Icon(Icons.Rounded.CheckCircle, null, tint = scheme.primary)
    }
}

/** The best match's words, larger than a row's, with the button that plays it. */
@Composable
internal fun BestWords(match: InstantMatch, query: String, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = litTitle(match.title, query, scheme.primary),
                style = MaterialTheme.typography.sectionTitle,
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = creditOf(match),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        FilledIconButton(onClick = onPlay, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(56.dp)) {
            Icon(Icons.Rounded.PlayArrow, stringResource(R.string.action_play), Modifier.size(28.dp))
        }
    }
}

@Composable
private fun creditOf(match: InstantMatch): String = when (match) {
    is InstantMatch.Artist -> pluralStringResource(R.plurals.search_instant_artist, match.songs, match.songs)
    is InstantMatch.Record -> stringResource(R.string.search_instant_album, match.artist)
    is InstantMatch.Song -> match.artist
}

@Composable
private fun litTitle(title: String, query: String, light: Color): AnnotatedString = remember(title, query, light) {
    buildAnnotatedString {
        append(title)
        matchedLetters(title, query).forEach { letters ->
            addStyle(SpanStyle(color = light, fontWeight = FontWeight.Bold), letters.first, letters.last + 1)
        }
    }
}
