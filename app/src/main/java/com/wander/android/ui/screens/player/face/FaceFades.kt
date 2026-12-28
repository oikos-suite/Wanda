package com.wander.android.ui.screens.player.face

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** What belongs to the cover's own face is gone by the time the other one starts to show. */
internal val PlayerFaces.coverFaceAlpha: Float get() = (1f - open * 2.2f).coerceIn(0f, 1f)

/** The song's name beside the small cover, whichever face it heads. */
internal val PlayerFaces.headerAlpha: Float get() = (open * 2f - 1f).coerceIn(0f, 1f)

/** One face leaves before the other comes, so their words never lie over each other. */
internal val PlayerFaces.queueAlpha: Float get() = headerAlpha * (1f - turn * 2.2f).coerceIn(0f, 1f)
internal val PlayerFaces.lyricsAlpha: Float get() = headerAlpha * (turn * 2f - 1f).coerceIn(0f, 1f)

/** A face comes up by this much as it shows. */
internal val FaceRise = 40.dp

/**
 * Dissolves the content at its [top] and [foot] edges, over whatever is behind it. Nothing of it is
 * left in the last [cleared] of its height.
 */
internal fun Modifier.dissolvingEdges(top: Dp, cleared: () -> Dp = { 0.dp }, foot: () -> Dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val height = size.height.coerceAtLeast(1f)
        val end = (1f - cleared().toPx() / height).coerceIn(HALF, 1f)
        drawRect(
            Brush.verticalGradient(
                0f to Color.Transparent,
                (top.toPx() / height).coerceIn(0f, HALF) to Color.Black,
                (end - foot().toPx() / height).coerceIn(HALF, 1f) to Color.Black,
                end to Color.Transparent
            ),
            blendMode = BlendMode.DstIn
        )
    }

/** The top edge dissolves in the upper half and the foot in the lower one, however short the page is. */
private const val HALF = 0.5f
