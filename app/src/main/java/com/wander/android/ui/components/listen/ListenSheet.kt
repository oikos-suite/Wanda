package com.wander.android.ui.components.listen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.repository.IndexReadiness
import com.wander.android.data.repository.Recognition
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.WandaSheet

/**
 * "What is this?" — the microphone, matched against the user's own library.
 *
 * A sheet rather than a screen. Listening takes seconds and ends in one fact; a destination would
 * make the user navigate back out of an answer they have already read.
 *
 * What it will never do is guess. If the record is not in the library there is no answer to give,
 * and the sheet says so plainly along with how much of the library it can currently see — which is
 * the difference between a feature that looks broken and one whose limits are legible.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListenSheet(
    onDismiss: () -> Unit,
    onOpenTrack: () -> Unit,
    viewModel: ListenViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val readiness by viewModel.readiness.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState()

    // Starts on open and stops on close — including a swipe-away, which is why this is a
    // DisposableEffect and not a click handler. Leaving the microphone running behind a dismissed
    // sheet is the one failure mode a feature like this must not have.
    DisposableEffect(Unit) {
        viewModel.start()
        onDispose { viewModel.stop() }
    }

    WandaSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 40.dp)
        ) {
            val motion = MaterialTheme.motionScheme
            AnimatedContent(
                targetState = state,
                transitionSpec = {
                    val arrival = fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), SWAP_SCALE)
                    val exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), SWAP_SCALE)
                    arrival togetherWith exit
                },
                label = "listenState",
                contentAlignment = Alignment.Center
            ) { current ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    when (current) {
                        ListenState.Idle, ListenState.Listening ->
                            Listening(readiness, audioLevel)
                        ListenState.Identifying -> Identifying(readiness)
                        is ListenState.Matched -> Matched(
                            recognition = current.recognition,
                            onPlay = {
                                viewModel.playMatch()
                                onOpenTrack()
                            }
                        )
                        ListenState.NoMatch -> NoMatch(readiness, onRetry = viewModel::start)
                        ListenState.Failed -> Failed(onRetry = viewModel::start)
                    }
                }
            }
        }
    }
}

@Composable
private fun Listening(readiness: IndexReadiness, audioLevel: Float = 0f) {
    PulsingMic(audioLevel = audioLevel)

    Text(stringResource(R.string.common_listening_2), style = MaterialTheme.typography.headlineSmall)
    Text(
        text = when (readiness) {
            is IndexReadiness.Ready ->
                pluralStringResource(R.plurals.listen_matching, readiness.trackCount, readiness.trackCount)
            IndexReadiness.Empty -> stringResource(R.string.listen_index_filling)
            IndexReadiness.ModelMissing -> stringResource(R.string.listen_model_missing)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

/**
 * The microphone has closed; the search is running.
 *
 * No wave. It is an audio-reactive animation and there is no audio any more — left running it
 * shows the one thing that is certainly not happening, which is what made the old sheet look
 * frozen. A plain indeterminate spinner says the honest thing instead: something is going on,
 * and its pace is not a measurement of anything.
 */
@Composable
private fun Identifying(readiness: IndexReadiness) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(140.dp)
    ) {
        LoadingIndicator(modifier = Modifier.size(56.dp))
    }

    Text(stringResource(R.string.common_identifying), style = MaterialTheme.typography.headlineSmall)
    Text(
        text = when (readiness) {
            is IndexReadiness.Ready ->
                pluralStringResource(R.plurals.listen_searching, readiness.trackCount, readiness.trackCount)
            IndexReadiness.Empty -> stringResource(R.string.listen_index_filling)
            IndexReadiness.ModelMissing -> stringResource(R.string.listen_model_missing)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun Matched(recognition: Recognition, onPlay: () -> Unit) {
    Artwork(
        url = recognition.track.artworkUrl,
        contentDescription = recognition.track.title,
        sizeDp = 140.dp,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.size(140.dp)
    )
    Text(
        text = recognition.track.title,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    Text(
        text = recognition.track.artist,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
    Button(
        onClick = onPlay,
        enabled = recognition.track.source != SourceType.UNRESOLVED,
        shapes = ButtonDefaults.shapes()
    ) {
        // Says where it will start, because it is not the beginning — picking the song up where
        // the room has reached is the point, and a plain "Play" would look like a bug.
        Text(stringResource(R.string.common_play_from, formatPosition(recognition.positionSeconds)))
    }
}

@Composable
private fun NoMatch(readiness: IndexReadiness, onRetry: () -> Unit) {
    Text(stringResource(R.string.common_no_match), style = MaterialTheme.typography.headlineSmall)
    Text(
        text = when (readiness) {
            is IndexReadiness.Ready ->
                pluralStringResource(R.plurals.listen_no_match, readiness.trackCount, readiness.trackCount)
            IndexReadiness.Empty -> stringResource(R.string.listen_index_filling)
            IndexReadiness.ModelMissing -> stringResource(R.string.listen_model_missing)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    TextButton(onClick = onRetry, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.common_listen_again)) }
}

@Composable
private fun Failed(onRetry: () -> Unit) {
    Icon(
        imageVector = Icons.Rounded.MicOff,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(56.dp)
    )
    Text(stringResource(R.string.common_could_not_listen), style = MaterialTheme.typography.headlineSmall)
    Text(
        text = stringResource(R.string.common_another_app_may_using_microphone),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    TextButton(onClick = onRetry, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.common_try_again)) }
}

private fun formatPosition(seconds: Int): String =
    "%d:%02d".format(seconds / 60, seconds % 60)

/** The scale one state grows from and the last shrinks to. */
private const val SWAP_SCALE = 0.92f
