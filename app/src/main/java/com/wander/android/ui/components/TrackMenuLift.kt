package com.wander.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.wander.android.R
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * A long-press menu's first step, over a lifted row: the long-pressed row — a track's, an album's,
 * a playlist's — rises out of the list, everything behind it blurs, and the menu's shapes fan out
 * on an arc above it, around the thumb ([MenuArc]): the few things a long press is mostly for,
 * the heart where the row does not already like by swiping, and "Everything", which hands over to
 * the full sheet. The finger that pressed can slide onto a shape and let go to choose it.
 *
 * The row is a copy drawn here, in the menu's own window, over the real one, which steps aside
 * while it is up (see [TrackMenuAnchor]). It rises from exactly where the row was and goes back to
 * where the row rests on the way out, at the row's own size. The row fades back in under it as it
 * lands, so by the time the copy goes there is nothing left to swap.
 */
@Composable
internal fun TrackMenuLift(
    row: PressedRow,
    liked: Boolean,
    /** Null when the track's source keeps no favourites; the heart is then absent. */
    onToggleLike: (() -> Unit)?,
    /** Builds the menu with what closing it means here, so every action folds the arc away. */
    menu: (dismiss: () -> Unit) -> TrackMenu,
    /** Called as soon as "Everything" is chosen, so the sheet rises while the arc folds away. */
    onMore: () -> Unit,
    /** Called once the arc has folded away and the row is back in its list. */
    onClosed: () -> Unit
) {
    val anchor = LocalTrackMenuAnchor.current
    val scope = rememberCoroutineScope()
    val shown = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    val rise = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    // An effects spring on the way down: it does not overshoot, so the copy never dips past the row.
    // The slow one, so the arc is seen folding back into the press rather than blinking out.
    val fall = MaterialTheme.motionScheme.slowEffectsSpec<Float>()

    LaunchedEffect(Unit) {
        anchor?.lift(row.token) { if (closing) shown.value * ROW_VEIL else 1f }
        shown.animateTo(1f, rise)
    }
    DisposableEffect(anchor) { onDispose { anchor?.drop(row.token) } }
    val close: (first: () -> Unit) -> Unit = { first ->
        if (!closing) {
            closing = true
            first()
            scope.launch {
                shown.animateTo(0f, fall)
                anchor?.drop(row.token)
                onClosed()
            }
        }
    }
    val items = arcItems(menu { close {} }, row.swipes, liked, onToggleLike, onMore = { close(onMore) })

    Dialog(
        onDismissRequest = { close {} },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BareWindow()
        BackdropBlurSource { shown.value.coerceIn(0f, 1f) }
        // Back down to where the row rests rather than where it was pressed: the press has let go.
        val from = if (closing) row.rest else row.bounds
        LiftStage(from, row.rest, shown = { shown.value }, onTapOutside = { close {} }) { at ->
            LiftedSurface(fill = { shown.value }, content = row.copy)
            MenuArc(
                items = items,
                row = row.rest.translate(-at),
                touch = (row.touch ?: row.rest.center) - at,
                toWindow = { it - at },
                shown = { shown.value },
                active = { !closing },
                onReleasedOnToggle = { close {} }
            )
        }
    }
}

/**
 * What the arc holds: the menu's own arc, then the heart where the row does not like by swiping,
 * then "Everything" — five at most, which is as many as the thumb reaches on one swing.
 */
@Composable
private fun arcItems(
    menu: TrackMenu,
    swipes: Boolean,
    liked: Boolean,
    onToggleLike: (() -> Unit)?,
    onMore: () -> Unit
): List<TrackMenuItem> {
    val heart = onToggleLike?.takeIf { !swipes }?.let { toggle ->
        TrackMenuItem(
            icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            label = stringResource(if (liked) R.string.action_unlike else R.string.action_like),
            on = liked,
            onClick = toggle
        )
    }
    val everything = TrackMenuItem(Icons.Rounded.MoreHoriz, stringResource(R.string.track_menu_all), onClick = onMore)
    val room = MAX_ARC_SHAPES - 1 - (if (heart != null) 1 else 0)
    return menu.arc.take(room) + listOfNotNull(heart) + everything
}

/**
 * No dim and no window animation: the scrim and every movement here are drawn by the stage, on
 * the theme's springs, and a platform dim on top would only darken them twice.
 */
@Composable
private fun BareWindow() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        window?.setDimAmount(0f)
        window?.setWindowAnimations(0)
    }
}

/** The lifted copy's own surface, fading in with [fill] as the copy leaves the list. */
@Composable
private fun LiftedSurface(fill: () -> Float, content: @Composable () -> Unit) {
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(
        propagateMinConstraints = true,
        modifier = Modifier.drawBehind { drawRect(surface, alpha = fill().coerceIn(0f, 1f)) }
    ) { content() }
}

/**
 * Lays out the lifted row and the arc over the whole window. The copy is measured at the row's
 * own size, so at rest it is the row pixel for pixel, placed where it rests, and drawn through its
 * layer from [from]: the whole rise is a transform and nothing is measured again while it moves.
 * It grows a little as it lifts, never wider than the screen's margins. [content] is told where
 * this window sits on screen, since the row was measured in screen pixels.
 */
@Composable
private fun LiftStage(
    from: Rect,
    rest: Rect,
    shown: () -> Float,
    onTapOutside: () -> Unit,
    content: @Composable (origin: Offset) -> Unit
) {
    val view = LocalView.current
    var origin by remember { mutableStateOf<Offset?>(null) }
    val scrim = MaterialTheme.colorScheme.scrim
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { placed ->
                val window = IntArray(2).also { view.rootView.getLocationOnScreen(it) }
                origin = placed.boundsInWindow().topLeft + Offset(window[0].toFloat(), window[1].toFloat())
            }
            .drawBehind { drawRect(scrim, alpha = SCRIM_ALPHA * shown().coerceIn(0f, 1f)) }
            .pointerInput(Unit) { detectTapGestures { onTapOutside() } }
    ) {
        val at = origin ?: return@Box
        Layout(
            content = { content(at) },
            measurePolicy = liftPolicy(from.translate(-at), rest.translate(-at), shown)
        )
    }
}

/**
 * Measures and places the stage's two children: the copy of the row where it rests, at [home]'s
 * size, drawn from [start] through its layer; and the arc, over the whole window.
 */
private fun liftPolicy(start: Rect, home: Rect, shown: () -> Float) =
    MeasurePolicy { measurables, constraints ->
        val width = home.width.roundToInt().coerceIn(1, constraints.maxWidth)
        // At the height it rests at too: a card that fills its share of a shelf would measure
        // shorter, or nothing at all, on its own.
        val height = home.height.roundToInt().coerceIn(1, constraints.maxHeight)
        val card = measurables[0].measure(Constraints.fixed(width, height))
        val room = constraints.maxWidth - 2 * LiftMargin.toPx()
        val liftScale = LIFT_SCALE * min(1f, room / card.width)
        val arc = measurables[1].measure(Constraints.fixed(constraints.maxWidth, constraints.maxHeight))
        val left = home.left.roundToInt()
        val top = home.top.roundToInt()
        layout(constraints.maxWidth, constraints.maxHeight) {
            val corner = RoundedCornerShape(LiftCorner)
            card.placeWithLayer(left, top) {
                val p = shown()
                val scale = lerpFloat(start.width / card.width, liftScale, p)
                scaleX = scale
                scaleY = scale
                translationX = (start.center.x - (left + card.width / 2f)) * (1f - p)
                translationY = (start.center.y - (top + card.height / 2f)) * (1f - p)
                shadowElevation = LiftElevation.toPx() * p.coerceIn(0f, 1f)
                shape = corner
                clip = true
            }
            arc.place(0, 0)
        }
    }

private fun lerpFloat(from: Float, to: Float, fraction: Float) = from + (to - from) * fraction

/** The least room the lifted row leaves at either side of the screen. */
private val LiftMargin = 12.dp
private val LiftCorner = 22.dp
private val LiftElevation = 16.dp

/** How much the row grows as it lifts. */
private const val LIFT_SCALE = 1.04f

/** As many shapes as the thumb reaches on one swing. */
private const val MAX_ARC_SHAPES = 5

/**
 * How quickly the row fades back in under its copy as the copy comes down: fully drawn by the
 * last third of the way, so its own heart and badges are already there when the copy goes.
 */
private const val ROW_VEIL = 3f
private const val SCRIM_ALPHA = 0.32f
