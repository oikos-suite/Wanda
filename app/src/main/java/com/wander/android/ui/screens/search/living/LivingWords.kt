package com.wander.android.ui.screens.search.living

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.wander.android.ui.theme.heroTitleSmall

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

/** The best match's words, over the foot of its cover, with the button that plays it. */
@Composable
internal fun BestWords(match: InstantMatch, query: String, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(modifier.background(Veil)) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, bottom = 16.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = litTitle(match.title, query, scheme.primaryFixedDim),
                    style = MaterialTheme.typography.heroTitleSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = creditOf(match),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = CREDIT_ALPHA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledIconButton(
                onClick = onPlay,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledIconButtonColors(scheme.primaryFixedDim, scheme.onPrimaryFixed),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, stringResource(R.string.action_play), Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun creditOf(match: InstantMatch): String = when (match) {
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

/** Dark whatever the theme: the words over it are white, on any cover. */
private val Veil = Brush.verticalGradient(0.25f to Color.Transparent, 0.9f to Color.Black.copy(alpha = 0.8f))
private const val CREDIT_ALPHA = 0.8f
