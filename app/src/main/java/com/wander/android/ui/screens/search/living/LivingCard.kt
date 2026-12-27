package com.wander.android.ui.screens.search.living

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.R
import com.wander.android.data.model.InstantMatch
import com.wander.android.ui.components.ArtistMonogram
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.HERO_ARTWORK_CORNER
import com.wander.android.ui.components.PersonShape
import com.wander.android.ui.components.albumArtKey
import com.wander.android.ui.components.rememberPressScale
import com.wander.android.ui.components.sharedArtwork
import kotlin.math.roundToInt

/**
 * One match, at every size between a row and the best one's card. Its bounds are worked out while
 * laying out, so only that happens on the way; each size's words are there for its own half of it.
 */
@Composable
internal fun LivingCard(
    entry: LivingEntry,
    query: String,
    places: LivingPlaces,
    calls: LivingCalls,
    modifier: Modifier = Modifier
) {
    val match = entry.match
    val interactions = remember { MutableInteractionSource() }
    val press by rememberPressScale(interactions, pressedScale = PRESSED)
    val asBest by remember(entry) { derivedStateOf { entry.best.value > HALF } }
    val selected = calls.isSelected(match)
    val chosen = MaterialTheme.colorScheme.secondaryContainer
    val card = MaterialTheme.colorScheme.surfaceContainerHigh
    val more = { calls.onMore(match) }
    Layout(
        contents = listOf(
            { LivingCover(entry, match) },
            {
                val words = Modifier.wordsIn(entry)
                if (asBest) {
                    BestWords(match, query, onPlay = { calls.onPlay(match) }, words)
                } else {
                    RowWords(match, query, selected, words)
                }
            }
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
            .livingGround(entry, places, card, chosen.takeIf { selected == true })
            .combinedClickable(
                enabled = !entry.isLeaving,
                interactionSource = interactions,
                indication = null,
                onClick = { calls.onOpen(match) },
                onLongClickLabel = stringResource(R.string.common_more_options),
                onLongClick = more.takeUnless { match is InstantMatch.Artist }
            )
    ) { (covers, words), _ ->
        val cover = entry.cover.value
        val side = cover.width.roundToInt().coerceAtLeast(1)
        val coverPlaceable = covers.single().measure(Constraints.fixed(side, side))
        val room = lerp(places.rowRoom, places.bestRoom, entry.best.value.coerceIn(0f, 1f)).roundToInt()
        val gap = WordsGap.roundToPx()
        val wordsPlaceable = words.single().measure(Constraints(maxWidth = (room - side - gap).coerceAtLeast(0)))
        layout(maxOf(side, room), side) {
            coverPlaceable.place(0, 0)
            wordsPlaceable.place(side + gap, (side - wordsPlaceable.height) / 2)
        }
    }
}

@Composable
private fun LivingCover(entry: LivingEntry, match: InstantMatch) {
    if (match is InstantMatch.Artist) {
        ArtistMonogram(
            match.name,
            Modifier.fillMaxSize().clip(PersonShape),
            style = MaterialTheme.typography.headlineMedium
        )
        return
    }
    val key = (match as? InstantMatch.Record)?.let { albumArtKey(it.album.id) }
    Box(
        Modifier
            .sharedArtwork(key, CORNER_SHARE, HERO_ARTWORK_CORNER)
            .graphicsLayer {
                shape = RoundedCornerShape(entry.corner.value)
                clip = true
            }
    ) {
        Artwork(match.coverUrl, contentDescription = null, BestCover, Modifier.fillMaxSize(), RectangleShape)
    }
}

/** The best match's card behind it, and the [chosen] colour around it while it is selected. */
private fun Modifier.livingGround(entry: LivingEntry, places: LivingPlaces, card: Color, chosen: Color?): Modifier =
    drawBehind {
        val best = entry.best.value.coerceIn(0f, 1f)
        if (best > 0f) {
            val around = places.cardAround(entry.cover.value)
            drawRoundRect(card, around.topLeft, around.size, CornerRadius(CardCorner.toPx()), alpha = best)
        }
        if (chosen == null) return@drawBehind
        val out = SelectionReach.toPx()
        drawRoundRect(
            color = chosen,
            topLeft = Offset(-out, -out),
            size = Size(size.width + 2 * out, size.height + 2 * out),
            cornerRadius = CornerRadius(entry.corner.value + out)
        )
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

/** A cover's corner as a share of its side, near enough the same at both sizes. */
private const val CORNER_SHARE = 0.23f
private val CardCorner = 28.dp
private val WordsGap = 14.dp
private val SelectionReach = 6.dp
