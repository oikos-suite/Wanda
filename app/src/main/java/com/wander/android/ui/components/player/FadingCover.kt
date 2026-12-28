package com.wander.android.ui.components.player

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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.util.lerp
import com.wander.android.ui.components.Artwork

/**
 * The player's cover, sharp over the whole of its frame; [fadesIntoPage] takes its foot away.
 * [zoom] swells the picture inside the frame and is read as it draws. [overlay] stands on it.
 */
@Composable
internal fun PlayerPicture(
    url: String?,
    contentDescription: String?,
    zoom: () -> Float,
    modifier: Modifier = Modifier,
    overlay: @Composable () -> Unit = {}
) {
    Box(modifier.clipToBounds()) {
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

/**
 * Fades the foot of a cover, or of one that takes the [whole] screen, into the page it lies on.
 * [amount] is how much of that shows, 0 for the picture alone, and is read as it draws.
 */
internal fun Modifier.fadesIntoPage(whole: Boolean, amount: () -> Float): Modifier {
    val stops = if (whole) ScreenFade else PageFade
    return this
        .graphicsLayer {
            compositingStrategy = if (amount() > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        }
        .drawWithContent {
            drawContent()
            val shown = amount().coerceIn(0f, 1f)
            if (shown > 0f) {
                // It starts as a sliver at the foot and climbs: faded all at once, the picture's edge
                // would show through all the way there.
                val left = stops.map { (at, kept) -> lerp(1f, at, shown) to Color.Black.copy(alpha = kept) }
                drawRect(Brush.verticalGradient(colorStops = left.toTypedArray()), blendMode = BlendMode.DstIn)
            }
        }
}

/**
 * Whole down to [FADE_FROM] and gone at the foot, down a curve that starts and ends level: a
 * straight one leaves a line across the cover where it begins.
 */
internal val PageFade: List<Pair<Float, Float>> = List(FADE_STEPS + 1) { step ->
    val at = step / FADE_STEPS.toFloat()
    lerp(FADE_FROM, 1f, at) to 1f - smoothStep(at, 0f, 1f)
}

private const val FADE_STEPS = 8
private const val FADE_FROM = 0.6f

/** Under a cover the size of the screen, the words and the controls keep a hint of it behind them. */
private val ScreenFade = listOf(0.38f to 1f, 0.52f to 0.55f, 0.64f to 0.18f, 1f to 0.12f)
