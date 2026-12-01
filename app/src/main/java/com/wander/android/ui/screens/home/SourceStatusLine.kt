package com.wander.android.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R

/**
 * "No internet · 1,240 songs on this phone", under the greeting, with a button that plays them.
 *
 * Grows in and folds away with the network; a change of reason slides the old words up and out.
 * Silent while every source can answer: there is nothing to report then.
 */
@Composable
internal fun SourceStatusLine(viewModel: SourceStatusViewModel = hiltViewModel()) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    // The last status shown, so the line keeps its words while it folds away.
    var held by remember { mutableStateOf<SourceStatus?>(null) }
    LaunchedEffect(status) { status?.let { held = it } }
    val motion = MaterialTheme.motionScheme

    AnimatedVisibility(
        visible = status != null,
        enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
    ) {
        val current = status ?: held ?: return@AnimatedVisibility
        StatusRow(current, onPlay = viewModel::playOffline)
    }
}

@Composable
private fun StatusRow(current: SourceStatus, onPlay: () -> Unit) {
    val motion = MaterialTheme.motionScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp)
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(current.reason.dotColor(), CircleShape)
        )
        Spacer(Modifier.width(10.dp))
        AnimatedContent(
            targetState = current,
            transitionSpec = {
                (slideInVertically(motion.defaultSpatialSpec()) { it } + fadeIn(motion.defaultEffectsSpec()))
                    .togetherWith(
                        slideOutVertically(motion.defaultSpatialSpec()) { -it } + fadeOut(motion.fastEffectsSpec())
                    )
            },
            contentKey = { it.reason },
            label = "sourceStatusText",
            modifier = Modifier.weight(1f)
        ) { shownStatus ->
            Text(
                text = shownStatus.text(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (current.playable > 0) {
            val description = stringResource(R.string.home_status_play_description)
            TextButton(
                onClick = onPlay,
                modifier = Modifier.semantics { contentDescription = description }
            ) {
                Text(stringResource(R.string.home_status_play))
            }
        }
    }
}

@Composable
private fun SourceStatus.text(): String = pluralStringResource(reason.textRes(), playable, playable)

private fun OfflineReason.textRes(): Int = when (this) {
    OfflineReason.OFFLINE_MODE -> R.plurals.home_status_offline_mode
    OfflineReason.NO_CONNECTION -> R.plurals.home_status_no_connection
}

@Composable
private fun OfflineReason.dotColor() = when (this) {
    OfflineReason.OFFLINE_MODE -> MaterialTheme.colorScheme.tertiary
    OfflineReason.NO_CONNECTION -> MaterialTheme.colorScheme.error
}
