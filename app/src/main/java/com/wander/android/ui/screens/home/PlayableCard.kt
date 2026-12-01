package com.wander.android.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material3.Button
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R

/**
 * "1,240 songs play without internet", opening out under the status line while the app is cut
 * off, with a button that shuffles them. Folds away again once everything can be reached.
 */
@Composable
internal fun PlayableCard(status: SourceStatus?, onPlay: () -> Unit) {
    // Held through the fold-away, so the card keeps its count while it shrinks.
    var held by remember { mutableStateOf(status) }
    LaunchedEffect(status) { if (status != null) held = status }
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = status != null,
        enter = expandVertically(motion.slowSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
    ) {
        held?.let { CardBody(it.playable, onPlay) }
    }
}

@Composable
private fun CardBody(playable: Int, onPlay: () -> Unit) {
    val colours = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            .clip(RoundedCornerShape(CARD_RADIUS.dp))
            .background(colours.surfaceContainerHigh)
            .padding(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(ICON_SIZE.dp)
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(colours.primary)
        ) {
            Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = colours.onPrimary)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = pluralStringResource(R.plurals.home_status_playable, playable, playable),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.home_status_playable_where),
                style = MaterialTheme.typography.bodySmall,
                color = colours.onSurfaceVariant
            )
        }
        if (playable > 0) {
            val description = stringResource(R.string.home_status_play_description)
            Button(onClick = onPlay, modifier = Modifier.semantics { contentDescription = description }) {
                Text(stringResource(R.string.home_status_play))
            }
        }
    }
}

private const val CARD_RADIUS = 22
private const val ICON_SIZE = 40
