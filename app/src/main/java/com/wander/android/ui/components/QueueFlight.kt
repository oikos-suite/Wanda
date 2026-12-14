package com.wander.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.ui.theme.LocalReducedMotion

/**
 * The cover of a track a menu just queued, dropping from where it sat in the menu into the mini
 * player's cover, shrinking and fading as it lands. Drawn over the shell once the menu has gone,
 * so it reads as the same picture going where the track went. Nothing flies with reduced motion,
 * without a mini player to land on, or for an answer that is no longer fresh.
 */
@Composable
internal fun BoxScope.QueueFlight() {
    val flight = queueFlight(LocalReducedMotion.current) ?: return
    key(flight.track.at) { Flying(flight) }
}

/** A cover on its way from [from] to [to], both in screen coordinates. */
private class Flight(val track: QueuedTrack, val from: Rect, val to: Rect)

/** The flight the latest answer asks for, or null when nothing should fly. */
private fun queueFlight(reducedMotion: Boolean): Flight? {
    val queued = QueueAnswer.latest?.takeIf { !reducedMotion && QueueAnswer.isFresh(it) } ?: return null
    val from = queued.from
    val to = QueueAnswer.miniCover?.takeIf { QueueAnswer.miniShown() }
    return if (from != null && to != null) Flight(queued, from, to) else null
}

@Composable
private fun BoxScope.Flying(flight: Flight) {
    var origin by remember { mutableStateOf<Offset?>(null) }
    val progress = remember { Animatable(0f) }
    var landed by remember { mutableStateOf(false) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        progress.animateTo(1f, spec)
        landed = true
    }
    // Where this overlay sits on screen, to turn the two screen rectangles into its own space.
    Box(Modifier.matchParentSize().onGloballyPositioned { origin = it.localToScreen(Offset.Zero) })
    val start = origin ?: return
    if (landed) return
    val (from, to) = flight.from to flight.to
    val size = with(LocalDensity.current) { from.width.toDp() }
    Artwork(
        url = flight.track.artworkUrl,
        contentDescription = null,
        sizeDp = size,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                val p = progress.value
                transformOrigin = TransformOrigin(0f, 0f)
                translationX = lerp(from.left, to.left, p) - start.x
                translationY = lerp(from.top, to.top, p) - start.y
                val scale = lerp(1f, to.width / from.width, p)
                scaleX = scale
                scaleY = scale
                // Whole for most of the way, then gone into the strip's own cover.
                alpha = ((1f - p) / LAND_FADE).coerceIn(0f, 1f)
            }
    )
}

/** The last share of the flight over which the cover fades into the strip's. */
private const val LAND_FADE = 0.3f
