package com.wander.android.ui.screens.player.lyrics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.player.MorphArtworkSize
import com.wander.android.ui.components.player.PLAYING_ZOOM
import kotlin.math.roundToInt

/**
 * The player's cover on its way to the corner. The lyrics draw a cover of their own, starting
 * exactly over the player's, so that it stands above the light while the player stays as it is.
 */
@Composable
internal fun ShrinkingCover(url: String?, isPlaying: Boolean, opening: LyricsOpening) {
    val zoom by animateFloatAsState(
        targetValue = if (isPlaying) PLAYING_ZOOM else 1f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "lyricsCoverZoom"
    )
    val top = WindowInsets.safeDrawing
    Box(
        Modifier
            .layout { measurable, constraints ->
                val corner = Rect(
                    left = ThumbInset.toPx(),
                    top = top.getTop(this) + HeaderTop.toPx(),
                    right = (ThumbInset + ThumbSize).toPx(),
                    bottom = top.getTop(this) + (HeaderTop + ThumbSize).toPx()
                )
                val whole = Rect(0f, 0f, constraints.maxWidth.toFloat(), opening.coverHeight.toFloat())
                val at = coverAt(whole, corner, opening.amount)
                val width = at.width.roundToInt()
                val height = at.height.roundToInt()
                val placeable = measurable.measure(Constraints.fixed(width, height))
                layout(width, height) { placeable.place(at.left.roundToInt(), at.top.roundToInt()) }
            }
            .graphicsLayer {
                shape = RoundedCornerShape(ThumbCorner * opening.amount.coerceAtMost(1f))
                clip = true
            }
    ) {
        Artwork(
            url = url,
            contentDescription = null,
            sizeDp = MorphArtworkSize,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val drawn = lerp(zoom, 1f, opening.amount.coerceAtMost(1f))
                    scaleX = drawn
                    scaleY = drawn
                }
        )
    }
}

/** The cover [open] of the way from [whole] to [corner]; a little past it as it springs. */
internal fun coverAt(whole: Rect, corner: Rect, open: Float): Rect = Rect(
    left = lerp(whole.left, corner.left, open),
    top = lerp(whole.top, corner.top, open),
    right = lerp(whole.right, corner.right, open),
    bottom = lerp(whole.bottom, corner.bottom, open)
)

private val ThumbCorner = 16.dp
