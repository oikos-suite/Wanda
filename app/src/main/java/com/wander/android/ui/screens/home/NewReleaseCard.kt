package com.wander.android.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.Artwork

/**
 * The newest unopened release among the followed artists, opening out under the rail.
 *
 * It grows from slightly small and above, on the theme's springs, at the moment its artist's halo
 * goes round, and folds away once the artist is opened. Tapping it opens the artist.
 */
@Composable
internal fun NewReleaseCard(artist: RailArtist?, onOpen: (RailArtist) -> Unit) {
    // Held through the fold-away, so the card does not empty itself while it shrinks.
    var shown by remember { mutableStateOf(artist) }
    LaunchedEffect(artist) { if (artist != null) shown = artist }
    val spatial = MaterialTheme.motionScheme.slowSpatialSpec<IntSize>()
    val scale = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    AnimatedVisibility(
        visible = artist != null,
        enter = expandVertically(spatial) + scaleIn(scale, initialScale = ENTER_SCALE) + fadeIn(fade),
        exit = shrinkVertically(spatial) + scaleOut(scale, targetScale = ENTER_SCALE) + fadeOut(fade)
    ) {
        shown?.let { ReleaseCardBody(it, onOpen) }
    }
}

@Composable
private fun ReleaseCardBody(artist: RailArtist, onOpen: (RailArtist) -> Unit) {
    val colours = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .clip(RoundedCornerShape(CARD_RADIUS.dp))
            .background(colours.surfaceContainerHigh)
            .clickable(role = Role.Button) { onOpen(artist) }
    ) {
        ReleaseArt(artist.portrait)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = artist.releaseTitle ?: artist.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = colours.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(OPEN_SIZE.dp)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(colours.primary)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colours.onPrimary)
            }
        }
    }
}

/** The artist's picture across the card's width, with the "New release" tag in its corner. */
@Composable
private fun ReleaseArt(portrait: String?) {
    Box(Modifier.fillMaxWidth().height(ART_HEIGHT.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        Artwork(
            url = portrait,
            contentDescription = null,
            sizeDp = ART_DECODE.dp,
            shape = RectangleShape,
            modifier = Modifier.matchParentSize()
        )
        Text(
            text = stringResource(R.string.home_rail_new_release),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .padding(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private const val ENTER_SCALE = 0.92f
private const val CARD_RADIUS = 26
private const val ART_HEIGHT = 118

/** The card is a phone's width less its margins; a cover decoded this wide stays sharp on it. */
private const val ART_DECODE = 360
private const val OPEN_SIZE = 44
