package com.wander.android.ui.screens.home.bridge

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.Artwork

/**
 * The bridge drawn as a road: the first cover, dots blending from its colour to the second's, and
 * the second cover, on a line that shades between the two. Once [travelling], a light runs along
 * it from one end to the other, then [onArrived].
 */
@Composable
internal fun BridgeLine(
    from: UnifiedTrack,
    to: UnifiedTrack,
    fromColor: Color,
    toColor: Color,
    travelling: Boolean,
    onArrived: () -> Unit,
    modifier: Modifier = Modifier
) {
    val light = remember { Animatable(0f) }
    LaunchedEffect(travelling) {
        if (travelling) {
            light.animateTo(1f, tween(TRAVEL_MS, easing = LinearEasing))
            onArrived()
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth().height(EndCover), contentAlignment = Alignment.Center) {
        // From the middle of one cover to the middle of the other.
        val run = maxWidth - EndCover
        Canvas(Modifier.fillMaxWidth().padding(horizontal = EndCover / 2).height(LineWidth)) {
            drawLine(
                brush = Brush.horizontalGradient(listOf(fromColor, toColor)),
                start = Offset(0f, size.height / 2),
                end = Offset(size.width, size.height / 2),
                strokeWidth = size.height,
                cap = StrokeCap.Round,
                alpha = LINE_ALPHA
            )
        }
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            BridgeEndCover(from)
            for (dot in 1..DOTS) {
                Box(
                    Modifier
                        .size(Dot)
                        .border(DotRing, MaterialTheme.colorScheme.surfaceContainerLow, CircleShape)
                        .padding(DotRing)
                        .background(lerp(fromColor, toColor, dot / (DOTS + 1f)), CircleShape)
                )
            }
            BridgeEndCover(to)
        }
        if (travelling) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = EndCover / 2 - Light / 2)
                    .graphicsLayer { translationX = light.value * run.toPx() }
                    .size(Light)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun BridgeEndCover(track: UnifiedTrack) {
    Artwork(
        url = track.artworkUrl,
        contentDescription = null,
        sizeDp = EndCover,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.size(EndCover)
    )
}

/** How far along a stop sounds, as a knob on a short bar shading from one end's colour to the other's. */
@Composable
internal fun AlongGauge(along: Float, fromColor: Color, toColor: Color, modifier: Modifier = Modifier) {
    Box(modifier.width(GaugeWidth).height(Knob), contentAlignment = Alignment.CenterStart) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(GaugeHeight)
                .background(Brush.horizontalGradient(listOf(fromColor, toColor)), CircleShape)
        )
        Box(
            Modifier
                .padding(start = (GaugeWidth - Knob) * along)
                .size(Knob)
                .background(Color.White, CircleShape)
        )
    }
}

private val EndCover = 46.dp
private val Dot = 22.dp
private val DotRing = 3.dp
private val LineWidth = 3.dp
private val Light = 12.dp
private val GaugeWidth = 46.dp
private val GaugeHeight = 4.dp
private val Knob = 10.dp
private const val DOTS = 5
private const val LINE_ALPHA = 0.7f
private const val TRAVEL_MS = 1_600
