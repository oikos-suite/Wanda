package com.wander.android.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import kotlin.math.roundToInt

/**
 * A long-press menu's shapes, fanned out on an arc above the lifted row, around the thumb that
 * pressed it — under the row instead when it sits too near the top. Each action has a silhouette
 * of its own; the one under the finger grows, rounds into a circle and takes the primary colour,
 * and its name shows over the arc. Letting go there chooses it, so a whole errand is one press,
 * one slide and one release. Letting go anywhere else keeps the arc open, to be tapped.
 *
 * [row] and [touch] are in the menu window's pixels; [toWindow] turns the screen pixels the finger
 * comes in into the same. The finger is followed only while [active]: an arc folding away — the
 * menu closing, or the cover carried off for a bridge — chooses nothing. The shapes come out of
 * the press as [shown] goes from 0 to 1. Every [items] entry closes the menu itself, except a
 * toggle ([TrackMenuItem.on]), which stays up when tapped and is closed by [onReleasedOnToggle]
 * when it was slid onto.
 */
@Composable
internal fun MenuArc(
    items: List<TrackMenuItem>,
    row: Rect,
    touch: Offset,
    toWindow: (Offset) -> Offset,
    shown: () -> Float,
    active: () -> Boolean,
    onReleasedOnToggle: () -> Unit
) {
    val anchor = LocalTrackMenuAnchor.current
    val density = LocalDensity.current
    val haptics = rememberHaptics()
    val insets = WindowInsets.safeDrawing
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val measures = with(density) {
            ArcMeasures(ArcRadius.toPx(), ButtonSize.toPx(), ArcGap.toPx(), EdgeMargin.toPx(), LabelRoom.toPx())
        }
        val width = constraints.maxWidth.toFloat()
        val ceiling = insets.getTop(density).toFloat()
        val plan = remember(items.size, row, touch, width, ceiling) {
            planArc(items.size, row, touch.x, width, ceiling, measures)
        }
        val hitReach = with(density) { HitReach.toPx() }
        DisposableEffect(anchor, plan) {
            anchor?.arc = plan.reach(touch, measures.button, with(density) { AwayDistance.toPx() })
            onDispose { anchor?.arc = null }
        }
        val hot by remember(plan) {
            derivedStateOf {
                anchor?.finger?.takeIf { it.down && active() }?.let { plan.shapeAt(toWindow(it.at), hitReach) }
            }
        }
        LaunchedEffect(hot) { if (hot != null) haptics.tick() }
        // The shape let go on stays lit, with its name, while the arc folds away.
        val picked = rememberReleasePick(plan, toWindow, hitReach, items, active, onReleasedOnToggle)
        items.forEachIndexed { index, item ->
            ArcShape(
                item = item,
                shape = ArcShapes[index % ArcShapes.size],
                hot = (hot ?: picked) == index,
                center = plan.centers[index],
                from = touch,
                progress = { arrival(shown(), index) }
            )
        }
        (hot ?: picked)?.let { items.getOrNull(it) }?.let { ArcLabel(it.label, plan, shown) }
    }
}

/**
 * One action of the arc, placed with its centre at [center] and coming out of [from].
 *
 * Its shadow is drawn from a still silhouette — the resting shape, or the circle it morphs into
 * while under the finger — never from the morphing outline as an elevation. An elevation shadow
 * on a concave outline makes the render thread tessellate a concave mesh again for each frame of
 * the morph and of the entrance, and that froze the screen for over five seconds: an ANR whose
 * render thread sat in Skia's concave shadow tessellator.
 */
@Composable
private fun ArcShape(
    item: TrackMenuItem,
    shape: RoundedPolygon,
    hot: Boolean,
    center: Offset,
    from: Offset,
    progress: () -> Float
) {
    val colors = MaterialTheme.colorScheme
    val outline = rememberPressMorphShape(resting = shape, pressed = MaterialShapes.Circle, isPressed = hot)
    // Asked for hot or not, so the shape stays remembered and its shadow stays cached.
    val resting = shape.toShape()
    val silhouette = if (hot) CircleShape else resting
    val grown by animateFloatAsState(
        targetValue = if (hot) HOT_SCALE else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "arcHot"
    )
    val (container, content) = when {
        hot -> colors.primary to colors.onPrimary
        item.on == true -> colors.tertiary to colors.onTertiary
        else -> colors.surfaceContainerHighest to colors.onSurface
    }
    Surface(
        onClick = item.onClick,
        shape = outline,
        color = container,
        contentColor = content,
        modifier = Modifier
            .centeredAt(center)
            .size(ButtonSize)
            .graphicsLayer {
                val p = progress()
                val scale = (ENTRY_SCALE + (1f - ENTRY_SCALE) * p) * grown
                scaleX = scale
                scaleY = scale
                alpha = p.coerceIn(0f, 1f)
                translationX = (from.x - center.x) * (1f - p)
                translationY = (from.y - center.y) * (1f - p)
            }
            .dropShadow(silhouette, AmbientShadow)
            .dropShadow(silhouette, KeyShadow)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(item.icon, contentDescription = item.label, modifier = Modifier.size(24.dp))
        }
    }
}

/**
 * The name of the shape under the finger, over the arc (or under it, when it opened under the
 * row), fading with the arc as [shown] falls.
 */
@Composable
private fun ArcLabel(text: String, plan: ArcPlan, shown: () -> Float) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.inverseOnSurface,
        maxLines = 1,
        modifier = Modifier
            .layout { measurable, constraints ->
                val margin = EdgeMargin.roundToPx()
                val placeable = measurable.measure(
                    constraints.copy(minWidth = 0, minHeight = 0, maxWidth = constraints.maxWidth - 2 * margin)
                )
                layout(placeable.width, placeable.height) {
                    val x = (plan.label.x - placeable.width / 2f).roundToInt()
                        .coerceIn(margin, (constraints.maxWidth - placeable.width - margin).coerceAtLeast(margin))
                    val y = if (plan.below) plan.label.y else plan.label.y - placeable.height
                    placeable.place(x, y.roundToInt())
                }
            }
            .graphicsLayer { alpha = shown().coerceIn(0f, 1f) }
            .background(MaterialTheme.colorScheme.inverseSurface, CircleShape)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

/** Places this, sized by what follows it, with its centre at [center] of the parent. */
private fun Modifier.centeredAt(center: Offset): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(placeable.width, placeable.height) {
        placeable.place(
            IntOffset((center.x - placeable.width / 2f).roundToInt(), (center.y - placeable.height / 2f).roundToInt())
        )
    }
}

/** How far into its entrance shape [index] is when the whole arc is [shown], each a beat after the last. */
private fun arrival(shown: Float, index: Int): Float {
    val start = STAGGER * index
    return if (shown <= start) 0f else (shown - start) / (1f - start)
}

/** A different silhouette for each place on the arc, so each action is known by its outline too. */
private val ArcShapes = listOf(
    MaterialShapes.Cookie9Sided,
    MaterialShapes.Clover4Leaf,
    MaterialShapes.Gem,
    MaterialShapes.Flower,
    MaterialShapes.Sunny
)

/** Wide, so the arc stays shallow and close to the row, its neighbours still clear of each other. */
private val ArcRadius = 176.dp
private val ButtonSize = 56.dp
private val ArcGap = 8.dp
private val EdgeMargin = 12.dp
private val LabelRoom = 48.dp

/** How near a shape's centre the finger has to be for the shape to be under it. */
private val HitReach = 40.dp

/** How far to the side the arc is not on the finger may go before it has left the arc behind. */
private val AwayDistance = 48.dp

/** M3's level-3 elevation (the 6 dp the shapes used to rise by): a wide soft shadow under a tight one. */
private val AmbientShadow = Shadow(radius = 8.dp, spread = 3.dp, offset = DpOffset(0.dp, 4.dp), alpha = 0.15f)
private val KeyShadow = Shadow(radius = 3.dp, offset = DpOffset(0.dp, 1.dp), alpha = 0.3f)

private const val HOT_SCALE = 1.28f
private const val ENTRY_SCALE = 0.3f
private const val STAGGER = 0.06f
