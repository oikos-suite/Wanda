package com.wander.android.ui.screens.search.living

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import com.wander.android.data.model.InstantAnswer
import com.wander.android.data.model.InstantMatch
import com.wander.android.ui.components.CoverSpots
import com.wander.android.ui.components.albumArtKey
import kotlin.math.roundToInt

/**
 * The library's own answers, rearranging at every letter: the best one on a card, songs under it
 * and their [heading]. Covers on the screen being searched ([spots]) come from where they stand on it.
 */
@Composable
internal fun LivingResults(
    answer: InstantAnswer,
    spots: CoverSpots,
    calls: LivingCalls,
    modifier: Modifier = Modifier,
    heading: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val stage = remember {
        LivingStage(scope, motion.defaultSpatialSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
    }
    var here by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var width by remember { mutableIntStateOf(0) }
    val places = remember(density, width) { LivingPlaces(density, width.toFloat()) }
    LaunchedEffect(answer.matches, places) {
        val page = here
        if (width == 0 || page == null) return@LaunchedEffect
        stage.show(answer.matches, places) { spots.of(it, page) }
    }
    Layout(
        content = {
            Box(Modifier.layoutId(Heading)) {
                AnimatedVisibility(
                    visible = answer.matches.size > 1,
                    enter = fadeIn(motion.defaultEffectsSpec()),
                    exit = fadeOut(motion.defaultEffectsSpec())
                ) { heading() }
            }
            stage.entries.forEach { entry ->
                key(entry.match.key) {
                    val card = @Composable { modifier: Modifier ->
                        LivingCard(entry, answer.query, places, calls, modifier)
                    }
                    when (val match = entry.match) {
                        is InstantMatch.Artist, is InstantMatch.Record -> card(Modifier.layoutId(entry))
                        is InstantMatch.Song -> calls.swipe(match.track, entry.rank > 0, Modifier.layoutId(entry)) {
                            card(Modifier)
                        }
                    }
                }
            }
        },
        modifier = modifier
            .onSizeChanged { width = it.width }
            .onPlaced { here = it }
    ) { measurables, constraints ->
        // By the entry each card was composed for: the stage may have moved on since.
        val (headings, cards) = measurables.partition { it.layoutId === Heading }
        val title = headings.single().measure(Constraints(maxWidth = constraints.maxWidth))
        val placeables = cards.map { it.layoutId as LivingEntry to it.measure(Constraints()) }
        layout(constraints.maxWidth, stage.height.value.roundToInt().coerceAtLeast(0)) {
            title.place(0, places.headingTop.roundToInt())
            placeables.forEach { (entry, card) ->
                val at = entry.cover.value.topLeft
                card.place(at.x.roundToInt(), at.y.roundToInt(), zIndex = entry.depth)
            }
        }
    }
}

private data object Heading

/** The best match over the others, the others in their order, and what is leaving under them all. */
private val LivingEntry.depth: Float get() = if (isLeaving) -1f else -rank / DEPTH_STEPS

private fun CoverSpots.of(match: InstantMatch, page: LayoutCoordinates) =
    match.albumId?.let { find(albumArtKey(it), page) }

private const val DEPTH_STEPS = 100f
