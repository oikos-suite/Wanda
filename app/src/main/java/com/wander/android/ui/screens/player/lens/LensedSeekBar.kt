package com.wander.android.ui.screens.player.lens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.TrackRelief
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.screens.player.relief.ReliefBars
import kotlin.math.roundToInt

/**
 * [bar], opening into [lens] under a finger. The bar itself only shows the position and speaks to a
 * screen reader; every touch on its track is taken here.
 */
@Composable
internal fun LensedSeekBar(
    lens: SeekLens,
    song: LensSong,
    /** The track's loudness, null while it isn't known: the lens is then marked in seconds. */
    shape: TrackRelief?,
    place: TrackPlace,
    isSeekable: Boolean,
    calls: LensCalls,
    modifier: Modifier = Modifier,
    bar: @Composable () -> Unit
) {
    Box(modifier.fillMaxWidth()) {
        Box(Modifier.graphicsLayer { alpha = 1f - lens.open * BAR_LEAVES }) { bar() }
        if (isSeekable && song.durationMs > 0L) {
            Box(Modifier.matchParentSize().padding(place.around)) {
                LensSurface(lens, song, shape, place.inset, calls)
            }
        }
    }
    LensTicks(lens, song)
}

@Composable
private fun LensSurface(lens: SeekLens, song: LensSong, shape: TrackRelief?, inset: Dp, calls: LensCalls) {
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().lensGestures(lens, inset, mirrored, calls)
    ) {
        if (!lens.isShown) return@Box
        val ruler = remember(song.refrains, song.durationMs) { LensMarks.ofTime(song.refrains, song.durationMs) }
        val loudness = remember(shape, song.refrains, song.durationMs) {
            shape?.takeIf { it.levels.isNotEmpty() }?.let { LensMarks.ofShape(it, song.refrains, song.durationMs) }
        }
        val known = animateFloatAsState(
            targetValue = if (loudness != null) 1f else 0f,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "lensShape"
        )
        val scheme = MaterialTheme.colorScheme
        val painter = remember(scheme, inset) {
            LensPainter(scheme.onSurface, scheme.onSurfaceVariant, scheme.primary, scheme.onSurface, inset)
        }
        Box(
            Modifier.matchParentSize().drawBehind {
                val shown = (lens.open * BAR_LEAVES).coerceAtMost(1f)
                with(painter) {
                    if (known.value < 1f) paint(lens, ruler, shown * (1f - known.value), mirrored)
                    if (loudness != null) paint(lens, loudness, shown * known.value, mirrored)
                    paintPlayhead(lens, shown, mirrored)
                }
            }
        )
        Fineness(lens)
    }
}

/** Under the lens: that raising the finger makes it finer, and how fine it is now. */
@Composable
private fun Fineness(lens: SeekLens) {
    val times = lens.fineness.roundToInt()
    Text(
        text = if (times > 1) stringResource(R.string.lens_finer, times) else stringResource(R.string.lens_finer_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = HintRoom.roundToPx()))
                layout(placeable.width, 0) { placeable.place(0, HintBelow.roundToPx()) }
            }
            .fillMaxWidth()
            .graphicsLayer { alpha = (lens.open * 2f - 1f).coerceIn(0f, 1f) }
    )
}

/** A tick under the finger at each edge of a refrain, and every quarter of a minute between them. */
@Composable
private fun LensTicks(lens: SeekLens, song: LensSong) {
    if (!lens.isHeld) return
    val haptics = rememberHaptics()
    val atMs = (lens.at * song.durationMs).toLong()
    val stretch = ReliefBars.refrainAt(song.refrains, atMs) to atMs / TICK_EVERY_MS
    val first = remember { stretch }
    LaunchedEffect(stretch) { if (stretch != first) haptics.tick() }
}

/** The bar is gone by a third of the way open, as the lens takes its place. */
private const val BAR_LEAVES = 3f
private const val TICK_EVERY_MS = 15_000L
private val HintBelow = 126.dp
private val HintRoom = 40.dp
