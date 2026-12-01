package com.wander.android.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R

/**
 * Under the greeting: a coloured dot and a few words on what the app can reach, and when it is cut
 * off, a card with how many songs still play and a button that plays them.
 *
 * A change of state slides the old words up and out as the new ones rise in, while the dot blends
 * to its new colour; the card opens out under the line and folds away when the network is back.
 */
@Composable
internal fun SourceStatusLine(viewModel: SourceStatusViewModel = hiltViewModel()) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val current = status ?: return
    Column {
        StatusRow(current.reach)
        PlayableCard(status = current.takeIf { it.reach != Reach.EVERYTHING }, onPlay = viewModel::playOffline)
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
    Reach.EVERYTHING -> R.string.home_status_everything
    Reach.LOCAL_SERVER -> R.string.home_status_local_server
    Reach.NO_CONNECTION -> R.string.home_status_no_connection
    Reach.OFFLINE_MODE -> R.string.home_status_offline_mode
}

@Composable
private fun Reach.dotColor(): Color = when (this) {
    Reach.EVERYTHING -> MaterialTheme.colorScheme.primary
    Reach.LOCAL_SERVER, Reach.OFFLINE_MODE -> MaterialTheme.colorScheme.tertiary
    Reach.NO_CONNECTION -> MaterialTheme.colorScheme.error
}

private const val LINE_HEIGHT = 32
