package com.wander.android.ui.screens.search.living

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.R
import com.wander.android.data.model.InstantMatch
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.HERO_ARTWORK_CORNER
import com.wander.android.ui.components.albumArtKey
import com.wander.android.ui.components.rememberPressScale
import com.wander.android.ui.components.sharedArtwork
import kotlin.math.roundToInt

/**
 * One match, at every size between a row and the large card. Its bounds are worked out while laying
 * out, so only that happens on the way; each size's words are there for its own half of it.
 */
@Composable
internal fun LivingCard(
    entry: LivingEntry,
    query: String,
    width: Float,
    calls: LivingCalls,
    modifier: Modifier = Modifier
) {
    val match = entry.match
    val interactions = remember { MutableInteractionSource() }
    val press by rememberPressScale(interactions, pressedScale = PRESSED)
    val asBest by remember(entry) { derivedStateOf { entry.best.value > HALF } }
    val selected = calls.isSelected(match)
    val ground = MaterialTheme.colorScheme.secondaryContainer
    Layout(
        contents = listOf(
            { LivingCover(entry, match, query, asBest, width, calls) },
            { if (!asBest) RowWords(match, query, selected, Modifier.wordsIn(entry)) }
        ),
        modifier = modifier
            .graphicsLayer {
                val shown = entry.shown.value
                alpha = shown.coerceIn(0f, 1f)
                val scale = lerp(SHRUNK, 1f, shown) * press
                scaleX = scale
                scaleY = scale
                // From the cover's middle, not the row's, which would draw the cover sideways.
                transformOrigin = TransformOrigin((entry.cover.value.width / 2 / size.width).coerceIn(0f, 1f), HALF)
            }
            .drawBehind {
                if (selected != true) return@drawBehind
                val out = SelectionReach.toPx()
                drawRoundRect(
                    color = ground,
                    topLeft = Offset(-out, -out),
                    size = Size(size.width + 2 * out, size.height + 2 * out),
                    cornerRadius = CornerRadius(entry.corner.value + out)
                )
            }
            .combinedClickable(
                enabled = !entry.isLeaving,
                interactionSource = interactions,
                indication = null,
                onClick = { calls.onOpen(match) },
                onLongClickLabel = stringResource(R.string.common_more_options),
                onLongClick = { calls.onMore(match) }
            )
    ) { (covers, words), _ ->
        val cover = entry.cover.value
        val coverWidth = cover.width.roundToInt().coerceAtLeast(1)
        val coverHeight = cover.height.roundToInt().coerceAtLeast(1)
        val coverPlaceable = covers.single().measure(Constraints.fixed(coverWidth, coverHeight))
        val gap = WordsGap.roundToPx()
        val room = (width.roundToInt() - coverWidth - gap).coerceAtLeast(0)
        val wordsPlaceable = words.firstOrNull()?.measure(Constraints(maxWidth = room))
        layout(maxOf(coverWidth, if (wordsPlaceable != null) width.roundToInt() else 0), coverHeight) {
            coverPlaceable.place(0, 0)
            wordsPlaceable?.place(coverWidth + gap, (coverHeight - wordsPlaceable.height) / 2)
        }
    }
}

@Composable
private fun LivingCover(
    entry: LivingEntry,
    match: InstantMatch,
    query: String,
    asBest: Boolean,
    width: Float,
    calls: LivingCalls
) {
    val key = (match as? InstantMatch.Record)?.let { albumArtKey(it.album.id) }
    Box(
        Modifier
            .sharedArtwork(key, if (asBest) BEST_CORNER_SHARE else ROW_CORNER_SHARE, HERO_ARTWORK_CORNER)
            .graphicsLayer {
                shape = RoundedCornerShape(entry.corner.value)
                clip = true
            }
    ) {
        Artwork(match.coverUrl, contentDescription = null, BestHeight, Modifier.fillMaxSize(), RectangleShape)
        if (asBest) {
            // Laid out for the card's full width from the start, so they don't wrap as it grows.
            val full = with(LocalDensity.current) { width.toDp() }
            BestWords(
                match = match,
                query = query,
                onPlay = { calls.onPlay(match) },
                modifier = Modifier
                    .fillMaxHeight()
                    .wrapContentWidth(Alignment.Start, unbounded = true)
                    .width(full)
                    .wordsIn(entry)
            )
        }
    }
}

/** Words fade out by half way to the other size, and the other's fade in from there. */
private fun Modifier.wordsIn(entry: LivingEntry): Modifier = graphicsLayer {
    val best = entry.best.value
    alpha = (maxOf(best, 1f - best) * 2f - 1f).coerceIn(0f, 1f)
}

private const val HALF = 0.5f
private const val PRESSED = 0.97f

/** How small a match is as it comes, and as it goes. */
private const val SHRUNK = 0.72f

/** Each size's corner, as a share of its cover's shorter side. */
private const val BEST_CORNER_SHARE = 0.125f
private const val ROW_CORNER_SHARE = 0.27f
private val WordsGap = 14.dp
private val SelectionReach = 6.dp
