package com.wander.android.ui.screens.search.living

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
 * The library's own answers, rearranging at every letter: the best one large, the next ones under
 * it. Covers on the screen being searched ([spots]) come from where they stand on it.
 */
@Composable
internal fun LivingResults(
    answer: InstantAnswer,
    spots: CoverSpots,
    calls: LivingCalls,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val stage = remember {
        LivingStage(scope, motion.defaultSpatialSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
    }
    var here by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var width by remember { mutableIntStateOf(0) }
    LaunchedEffect(answer.matches, width, density) {
        val page = here
        if (width == 0 || page == null) return@LaunchedEffect
        stage.show(answer.matches, LivingPlaces(density, width.toFloat())) { spots.of(it, page) }
    }
    Layout(
        content = {
            stage.entries.forEach { entry ->
                key(entry.match.key) {
                    val card = @Composable { modifier: Modifier ->
                        LivingCard(entry, answer.query, width.toFloat(), calls, modifier)
                    }
                    when (val match = entry.match) {
                        is InstantMatch.Record -> card(Modifier.layoutId(entry))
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
        val cards = measurables.map { it.layoutId as LivingEntry to it.measure(Constraints()) }
        layout(constraints.maxWidth, stage.height.value.roundToInt().coerceAtLeast(0)) {
            cards.forEach { (entry, card) ->
                val at = entry.cover.value.topLeft
                card.place(at.x.roundToInt(), at.y.roundToInt(), zIndex = entry.depth)
            }
        }
    }
}

/** The best match over the others, the others in their order, and what is leaving under them all. */
private val LivingEntry.depth: Float get() = if (isLeaving) -1f else -rank / DEPTH_STEPS

private fun CoverSpots.of(match: InstantMatch, page: LayoutCoordinates) =
    match.albumId?.let { find(albumArtKey(it), page) }

private const val DEPTH_STEPS = 100f
