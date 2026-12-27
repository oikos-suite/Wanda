package com.wander.android.ui.components.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toIntSize
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.theme.rememberSoftCover

/**
 * A cover that ends in its own colours instead of on an edge: whole at the top, and out of focus
 * from there down, where its frame is taller than the picture is wide. [melt] is how much of that
 * shows, 0 for the picture alone, and is read as it draws, like [zoom], which swells the picture
 * inside its frame. [overlay] stands on the picture and melts with it. With [fill] the picture takes
 * the whole of its frame, however tall.
 */
@Composable
internal fun MeltingCover(
    url: String?,
    contentDescription: String?,
    melt: () -> Float,
    zoom: () -> Float,
    modifier: Modifier = Modifier,
    fill: Boolean = false,
    overlay: @Composable () -> Unit = {}
) {
    val soft = rememberSoftCover(url)
    Box(modifier) {
        if (soft != null && !fill) {
            Canvas(Modifier.fillMaxSize()) {
                if (melt() > 0f) drawImage(soft, IntOffset.Zero, soft.size(), dstSize = size.toIntSize())
            }
        }
        Box(if (fill) Modifier.fillMaxSize().clipToBounds() else Modifier.pictureTop().melting(PictureMelt, melt)) {
            Artwork(
                url = url,
                contentDescription = contentDescription,
                sizeDp = MorphArtworkSize,
                shape = RectangleShape,
                // Nothing to cross-fade: this is one continuous element, and animating it is what
                // made its hand-off visible.
                crossfade = false,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoom()
                        scaleY = zoom()
                    }
            )
            overlay()
        }
    }
}

/** Fades the foot of a cover, or of one that takes the [whole] screen, into the page it lies on. */
internal fun Modifier.meltsIntoPage(whole: Boolean, melt: () -> Float): Modifier =
    melting(if (whole) ScreenMelt else PageMelt, melt)

private fun ImageBitmap.size() = IntSize(width, height)

/** The picture is a square across the top of the frame, or all of a frame that is less tall. */
private fun Modifier.pictureTop(): Modifier = layout { measurable, constraints ->
    val side = minOf(constraints.maxWidth, constraints.maxHeight)
    val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, side))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
}.clipToBounds()

/** The content is taken away down [stops], each a height and how much is left there. */
private fun Modifier.melting(stops: List<Pair<Float, Float>>, melt: () -> Float): Modifier = this
    .graphicsLayer {
        compositingStrategy = if (melt() > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }
    .drawWithContent {
        drawContent()
        val amount = melt().coerceIn(0f, 1f)
        if (amount > 0f) {
            val left = stops.map { (at, kept) -> at to Color.Black.copy(alpha = 1f - amount * (1f - kept)) }
            drawRect(Brush.verticalGradient(colorStops = left.toTypedArray()), blendMode = BlendMode.DstIn)
        }
    }

private val PictureMelt = listOf(0.76f to 1f, 0.85f to 0.62f, 0.94f to 0.2f, 1f to 0f)
private val PageMelt = listOf(0.72f to 1f, 0.82f to 0.7f, 0.92f to 0.28f, 1f to 0f)

/** Under a cover the size of the screen, the words and the controls keep a hint of it behind them. */
private val ScreenMelt = listOf(0.38f to 1f, 0.52f to 0.55f, 0.64f to 0.18f, 1f to 0.12f)
