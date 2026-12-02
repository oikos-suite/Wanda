package com.wander.android.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R

/**
 * Under the greeting, only while part of the library is out of reach: a coloured dot and a few
 * words on what the app is cut off from, then a card with how many songs still play and a button
 * that plays them. With every source reachable there is nothing to say, so nothing is shown.
 *
 * The line and card open out under the greeting when the app is cut off and fold away when the
 * network is back. A change between two cut-off states slides the old words up and out as the new
 * ones rise in, while the dot blends to its new colour.
 */
@Composable
internal fun SourceStatusLine(viewModel: SourceStatusViewModel = hiltViewModel()) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    // Held through the fold-away, so the line keeps its words and count while it shrinks.
    var last by remember { mutableStateOf(status) }
    SideEffect { if (status != null) last = status }
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = status != null,
        enter = expandVertically(motion.slowSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
    ) {
        (status ?: last)?.let { shown ->
            Column {
                StatusRow(shown.reach)
                PlayableCard(playable = shown.playable, onPlay = viewModel::playOffline)
            }
        }
    }
}

@Composable
private fun StatusRow(reach: Reach) {
    val motion = MaterialTheme.motionScheme
    val dot by animateColorAsState(reach.dotColor(), motion.slowEffectsSpec(), label = "sourceStatusDot")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(LINE_HEIGHT.dp)
            .padding(horizontal = 20.dp)
    ) {
        Box(Modifier.size(8.dp).background(dot, CircleShape))
        Spacer(Modifier.width(10.dp))
        AnimatedContent(
            targetState = reach,
            transitionSpec = {
                (slideInVertically(motion.defaultSpatialSpec()) { it } + fadeIn(motion.defaultEffectsSpec()))
                    .togetherWith(
                        slideOutVertically(motion.defaultSpatialSpec()) { -it } + fadeOut(motion.fastEffectsSpec())
                    )
            },
            label = "sourceStatusText",
            modifier = Modifier.weight(1f)
        ) { shown ->
            Text(
                text = stringResource(shown.textRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

private fun Reach.textRes(): Int = when (this) {
    Reach.LOCAL_SERVER -> R.string.home_status_local_server
    Reach.NO_CONNECTION -> R.string.home_status_no_connection
    Reach.OFFLINE_MODE -> R.string.home_status_offline_mode
}

@Composable
private fun Reach.dotColor(): Color = when (this) {
    Reach.LOCAL_SERVER, Reach.OFFLINE_MODE -> MaterialTheme.colorScheme.tertiary
    Reach.NO_CONNECTION -> MaterialTheme.colorScheme.error
}

private const val LINE_HEIGHT = 32
