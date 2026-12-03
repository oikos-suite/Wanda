package com.wander.android.ui.screens.home.bridge

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.R
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.rememberHaptics
import kotlin.math.roundToInt

/**
 * The carried cover, drawn over the whole of Home: tilted under the finger with a label above it
 * saying what letting go will do, then flown to the track it was dropped on (or back home) before
 * the bridge opens. Empty while nothing is carried.
 */
@Composable
internal fun BridgeDragLayer(drag: BridgeDrag) {
    val source = drag.source ?: return
    val origin = remember { Origin() }
    val flight = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    // Whether [flight] has been moved to the finger for this drop. Until it has, it still holds
    // where the last drop ended, and reading it there drew the cover for a frame at the previous
    // landing place (the top corner, the first time) before it flew from the finger.
    var flying by remember { mutableStateOf(false) }
    val flySpec = MaterialTheme.motionScheme.defaultSpatialSpec<Offset>()
    val landing = drag.landing
    val held by animateFloatAsState(
        targetValue = if (landing == null) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "bridgeHeld"
    )
    LaunchedEffect(landing) {
        if (landing != null) {
            flight.snapTo(drag.pointer)
            flying = true
            flight.animateTo(landing, flySpec)
            drag.landed()
        }
        flying = false
    }
    TargetHaptics(drag)
    val cover = { if (flying) flight.value else drag.pointer }

    Box(Modifier.fillMaxSize().onGloballyPositioned { origin.at = it.positionInRoot() }) {
        Artwork(
            url = source.artworkUrl,
            contentDescription = null,
            sizeDp = CarriedCover,
            shape = CarriedShape,
            modifier = Modifier
                .size(CarriedCover)
                .graphicsLayer {
                    val at = cover()
                    val half = CarriedCover.toPx() / 2
                    translationX = at.x - origin.at.x - half
                    translationY = at.y - origin.at.y - half
                    rotationZ = TILT * held
                    val scale = lerp(LANDED_SCALE, HELD_SCALE, held)
                    scaleX = scale
                    scaleY = scale
                    shadowElevation = CarriedShadow.toPx()
                    shape = CarriedShape
                    clip = true
                }
        )
        DragLabel(drag, origin, cover, Modifier.graphicsLayer { alpha = held })
    }
}

/**
 * "Drop on another track", or "Bridge to …" once over one, kept on screen above the cover and
 * leaving with it when it is let go. Its width eases between the two texts instead of jumping.
 */
@Composable
private fun DragLabel(drag: BridgeDrag, origin: Origin, cover: () -> Offset, modifier: Modifier) {
    val text = drag.target?.let { stringResource(R.string.bridge_drag_to, it.title) }
        ?: stringResource(R.string.bridge_drag_hint)
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .layout { measurable, constraints ->
                val margin = LabelMargin.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(minWidth = 0, minHeight = 0, maxWidth = constraints.maxWidth - 2 * margin)
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val at = cover()
                    val x = at.x - origin.at.x - placeable.width / 2f
                    val y = at.y - origin.at.y - LabelLift.toPx()
                    placeable.place(
                        x.roundToInt().coerceIn(margin, constraints.maxWidth - placeable.width - margin),
                        y.roundToInt()
                    )
                }
            }
            .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec())
            .background(MaterialTheme.colorScheme.primary, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

/** A tick as the carried cover comes over a track it could be dropped on. */
@Composable
private fun TargetHaptics(drag: BridgeDrag) {
    val haptics = rememberHaptics()
    LaunchedEffect(drag.targetKey) {
        if (drag.targetKey != null) haptics.tick()
    }
}

/** Where the layer itself sits, to draw root-coordinate positions inside it. */
private class Origin {
    var at = Offset.Zero
}

private val CarriedCover = 76.dp
private val CarriedShape = RoundedCornerShape(20.dp)
private val CarriedShadow = 18.dp
private val LabelLift = 80.dp
private val LabelMargin = 8.dp
private const val TILT = -6f
private const val HELD_SCALE = 1.05f
private const val LANDED_SCALE = 0.9f
