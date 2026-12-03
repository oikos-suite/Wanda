package com.wander.android.ui.screens.home

import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.ListeningMoment
import com.wander.android.data.model.PastStep
import com.wander.android.ui.components.Artwork

/**
 * What the space above a pulled-down Home says: refresh first, then each step back in time with its
 * date and the covers of what was playing then, and a row of dots counting how far back the pull
 * has reached. Drawn in the space the page has moved down by, below [top] (the status bar), fading
 * in over the first notch's worth of pull. Reads the pull itself, so a drag recomposes the dial and
 * nothing around it.
 */
@Composable
internal fun TimeDial(pull: TimePullState, moments: Map<PastStep, ListeningMoment>, top: Dp) {
    val notch = pull.notch
    val moment = notch.step?.let(moments::get)
    val height = with(LocalDensity.current) { pull.offset.toDp() }
    val slideSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
    val fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = top)
            .height(height)
            .clipToBounds()
            .padding(top = 12.dp)
            .graphicsLayer { alpha = (height.value / FIRST_NOTCH_DP).coerceIn(0f, 1f) }
    ) {
        AnimatedContent(
            targetState = notch,
            transitionSpec = { (slideInVertically(slideSpec) { it / 2 } + fadeIn()) togetherWith fadeOut(fadeOutSpec) },
            label = "timeDialNotch"
        ) { shown ->
            Text(text = stringResource(shown.label()), style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            text = moment?.let { momentDate(it) }.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        NotchDots(reached = notch.step?.let { it.ordinal + 1 } ?: 0)
        moment?.let { DialCovers(it) }
    }
}

/** One dot per step back, filled up to the one the pull has reached. */
@Composable
private fun NotchDots(reached: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PastStep.entries.forEachIndexed { index, _ ->
            val on = index < reached
            Box(
                Modifier
                    .size(if (on) 10.dp else 8.dp)
                    .background(
                        color = if (on) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        shape = CircleShape
                    )
            )
        }
    }
}

/** The first covers of what was playing then, or a line saying nothing was. */
@Composable
private fun DialCovers(moment: ListeningMoment) {
    if (moment.tracks.isEmpty()) {
        Text(
            text = stringResource(R.string.home_time_nothing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
        moment.tracks.take(DIAL_COVERS).forEach { track ->
            Artwork(
                url = track.artworkUrl,
                contentDescription = null,
                sizeDp = DialCover,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.size(DialCover)
            )
        }
    }
}

/** "Tuesday 2 December, 20:41", with the year when the moment is a year back. */
@Composable
internal fun momentDate(moment: ListeningMoment): String {
    val context = LocalContext.current
    val year = if (moment.step == PastStep.YEAR) DateUtils.FORMAT_SHOW_YEAR else 0
    val flags = DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or year
    return DateUtils.formatDateTime(context, moment.atMs, flags)
}

@StringRes
private fun TimeNotch.label(): Int = when (this) {
    TimeNotch.NONE -> R.string.home_time_pull_refresh
    TimeNotch.REFRESH -> R.string.home_time_release_refresh
    TimeNotch.YESTERDAY -> R.string.home_time_yesterday
    TimeNotch.WEEK -> R.string.home_time_week
    TimeNotch.MONTH -> R.string.home_time_month
    TimeNotch.YEAR -> R.string.home_time_year
}

/** The step's heading on the page it opens. */
@StringRes
internal fun PastStep.label(): Int = when (this) {
    PastStep.YESTERDAY -> R.string.home_time_yesterday
    PastStep.WEEK -> R.string.home_time_week
    PastStep.MONTH -> R.string.home_time_month
    PastStep.YEAR -> R.string.home_time_year
}

private const val DIAL_COVERS = 3
private val DialCover = 40.dp
