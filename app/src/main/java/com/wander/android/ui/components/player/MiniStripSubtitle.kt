package com.wander.android.ui.components.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import com.wander.android.R
import com.wander.android.ui.components.QueueAnswer
import com.wander.android.ui.components.QueueKind
import com.wander.android.ui.components.QueuedTrack
import com.wander.android.ui.components.scrollingTitle
import kotlinx.coroutines.delay

/**
 * The strip's second line: the artist, or for a moment after a menu queued a track, where it went
 * ("Next: Genesis"), rolling up in its place and back down — the last part of a queue action's
 * answer ([QueueAnswer]), told where the eye already goes for what is playing.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MiniStripSubtitle(artist: String, modifier: Modifier = Modifier) {
    val latest = QueueAnswer.latest
    var told by remember { mutableStateOf<QueuedTrack?>(null) }
    LaunchedEffect(latest) {
        if (latest == null || !QueueAnswer.isFresh(latest)) return@LaunchedEffect
        told = latest
        delay(TOLD_FOR_MS)
        told = null
    }
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = told,
        transitionSpec = {
            // The answer rolls up into place, and the artist rolls back down after it.
            val sign = if (targetState != null) 1 else -1
            val spatial = motion.defaultSpatialSpec<IntOffset>()
            val enter = slideInVertically(spatial) { sign * it } + fadeIn(motion.defaultEffectsSpec())
            val exit = slideOutVertically(spatial) { -sign * it } + fadeOut(motion.defaultEffectsSpec())
            enter togetherWith exit
        },
        label = "miniSubtitle",
        modifier = modifier
    ) { shown ->
        Text(
            text = when (shown?.kind) {
                null -> artist
                QueueKind.NEXT -> stringResource(R.string.mini_answer_next, shown.title)
                QueueKind.END -> stringResource(R.string.mini_answer_queued, shown.title)
            },
            style = MaterialTheme.typography.bodyMediumEmphasized,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.scrollingTitle()
        )
    }
}

/** How long the strip says where the track went before it shows the artist again. */
private const val TOLD_FOR_MS = 3_000L
