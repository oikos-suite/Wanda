package com.wander.android.ui.screens.replay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.theme.LocalReducedMotion
import kotlin.math.ceil

/**
 * The year's listening as a wall of squares, one per day of music played back to back, lighting
 * up one after another until the count is reached — then the sentence that says what it means.
 * A year past twenty weeks of music counts in weeks instead, so the wall stays a wall.
 */
@Composable
internal fun ReplayDaysGrid(minutes: Long, modifier: Modifier = Modifier) {
    val days = minutes / MINUTES_PER_DAY.toDouble()
    val inWeeks = days > MAX_DAY_SQUARES
    val lit = ceil(if (inWeeks) days / DAYS_PER_WEEK else days).toInt().coerceAtLeast(1)
    val total = (lit / COLUMNS + 2) * COLUMNS
    val shown = rememberFill()
    val ink = LocalContentColor.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CaptionGap)) {
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(COLUMNS.toFloat() / (total / COLUMNS))) {
            val cell = size.width / COLUMNS
            val gap = cell * GAP_FRACTION
            val on = (shown() * lit).toInt()
            for (index in 0 until total) {
                drawRoundRect(
                    color = if (index < on) ink else ink.copy(alpha = OFF_ALPHA),
                    topLeft = Offset((index % COLUMNS) * cell + gap / 2, (index / COLUMNS) * cell + gap / 2),
                    size = Size(cell - gap, cell - gap),
                    cornerRadius = CornerRadius(gap / 2)
                )
            }
        }
        val whole = days.toInt().coerceAtLeast(1)
        Text(
            text = if (inWeeks) {
                pluralStringResource(R.plurals.replay_minutes_weeks, lit, lit)
            } else {
                pluralStringResource(R.plurals.replay_minutes_days, whole, whole)
            },
            style = MaterialTheme.typography.titleMedium,
            color = ink,
            modifier = Modifier.replayRise(RISE_ORDER)
        )
    }
}

/** How much of the wall is lit, 0 to 1, read while drawing. */
@Composable
private fun rememberFill(): () -> Float {
    if (LocalReducedMotion.current) return { 1f }
    val fill = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fill.animateTo(1f, tween(FILL_MS, delayMillis = FILL_DELAY_MS, easing = LinearEasing)) }
    return { fill.value }
}

private val CaptionGap = 16.dp
private const val COLUMNS = 14
private const val MINUTES_PER_DAY = 1_440
private const val DAYS_PER_WEEK = 7.0
private const val MAX_DAY_SQUARES = 140
private const val GAP_FRACTION = 0.22f
private const val OFF_ALPHA = 0.16f
private const val FILL_MS = 1_800
private const val FILL_DELAY_MS = 500

/** After the wall has filled. */
private const val RISE_ORDER = 26
