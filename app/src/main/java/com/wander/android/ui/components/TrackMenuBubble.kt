package com.wander.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.wander.android.data.model.UnifiedTrack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The track menu's first step, over a lifted row: the long-pressed row rises out of the list,
 * everything behind it blurs, and a bubble of icons opens under it with the few things a long
 * press is mostly for, the heart, and "More", which hands over to the full sheet.
 *
 * The row is a copy drawn here, in the menu's own window, over the real one, which steps aside
 * while it is up (see [TrackMenuAnchor]). It rises from exactly where the row was and goes back
 * there on the way out, so closing reads as putting it down.
 */
@Composable
internal fun TrackMenuBubble(
    track: UnifiedTrack,
    row: PressedRow,
    liked: Boolean,
    /** Null when the track's source keeps no favourites; the heart is then absent. */
    onToggleLike: (() -> Unit)?,
    /** Builds the menu with what closing it means here, so every action folds the bubble away. */
    menu: (dismiss: () -> Unit) -> TrackMenu,
    /** Called as soon as "More" is pressed, so the sheet rises while the bubble folds away. */
    onMore: () -> Unit,
    /** Called once the bubble has folded away and the row is back in its list. */
    onClosed: () -> Unit
) {
    val anchor = LocalTrackMenuAnchor.current
    val scope = rememberCoroutineScope()
    val shown = remember { Animatable(0f) }
    val second = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    val rise = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val settle = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    LaunchedEffect(Unit) {
        anchor?.lift(row.token)
        launch {
            delay(SECOND_BAR_DELAY_MS)
            second.animateTo(1f, rise)
        }
        shown.animateTo(1f, rise)
    }
    DisposableEffect(anchor) {
        onDispose { anchor?.drop(row.token) }
    }
    val close: (first: () -> Unit) -> Unit = { first ->
        if (!closing) {
            closing = true
            first()
            scope.launch {
                launch { second.animateTo(0f, settle) }
                shown.animateTo(0f, settle)
                anchor?.drop(row.token)
                onClosed()
            }
        }
    }

    Dialog(
        onDismissRequest = { close {} },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BareWindow()
        BackdropBlurSource { shown.value.coerceIn(0f, 1f) }
        LiftStage(row = row, shown = { shown.value }, onTapOutside = { close {} }) {
            LiftedRow(track, fill = { shown.value })
            Bubble(
                menu = menu { close {} },
                liked = liked,
                onToggleLike = onToggleLike,
                onMore = { close(onMore) },
                first = { shown.value },
                second = { second.value }
            )
        }
    }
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

/**
 * Lays out the lifted row and the bubble under it. The row is placed where it settles and drawn,
 * through its layer, from where it was: scaled to the original's width and moved onto it at the
 * start, so the whole rise is a transform and nothing is measured again while it moves.
 */
@Composable
private fun LiftStage(
    row: PressedRow,
    shown: () -> Float,
    onTapOutside: () -> Unit,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    // Where this window sits on screen; the row was measured in screen pixels.
    var origin by remember { mutableStateOf<Offset?>(null) }
    val scrim = MaterialTheme.colorScheme.scrim
    val insets = WindowInsets.safeDrawing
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
        val start = row.bounds.translate(-at.x, -at.y)
        Layout(content = content) { measurables, constraints ->
            val margin = LiftMargin.roundToPx()
            val width = constraints.maxWidth - 2 * margin
            val card = measurables[0].measure(Constraints.fixedWidth(width))
            val bubbleMargin = BubbleMargin.roundToPx()
            val bubble = measurables[1].measure(Constraints.fixedWidth(constraints.maxWidth - 2 * bubbleMargin))
            val gap = BubbleGap.toPx()
            val top = liftedTop(
                rowTop = start.top,
                rowHeight = card.height * LIFT_SCALE,
                below = gap + bubble.height,
                ceiling = insets.getTop(this) + EdgeGap.toPx(),
                floor = constraints.maxHeight - insets.getBottom(this) - EdgeGap.toPx()
            )
            layout(constraints.maxWidth, constraints.maxHeight) {
                val corner = RoundedCornerShape(LiftCorner)
                card.placeWithLayer(margin, top.toInt()) {
                    val p = shown()
                    val scale = lerpFloat(start.width / card.width, LIFT_SCALE, p)
                    scaleX = scale
                    scaleY = scale
                    translationX = (start.center.x - (margin + card.width / 2f)) * (1f - p)
                    translationY = (start.center.y - (top + card.height / 2f)) * (1f - p)
                    shadowElevation = LiftElevation.toPx() * p.coerceIn(0f, 1f)
                    shape = corner
                    clip = true
                }
                val lifted = (card.height * (1f + LIFT_SCALE) / 2f).toInt()
                bubble.place(bubbleMargin, top.toInt() + lifted + gap.toInt())
            }
        }
    }
}

/**
 * Where the lifted row settles: where it already was, unless what opens under it would run off
 * the bottom, in which case it rises just enough — and never above the top edge.
 */
internal fun liftedTop(rowTop: Float, rowHeight: Float, below: Float, ceiling: Float, floor: Float): Float =
    rowTop.coerceAtMost(floor - rowHeight - below).coerceAtLeast(ceiling)

private fun lerpFloat(from: Float, to: Float, fraction: Float) = from + (to - from) * fraction

private val LiftMargin = 12.dp
private val LiftCorner = 22.dp
private val LiftElevation = 16.dp
private val BubbleMargin = 16.dp
private val BubbleGap = 10.dp
private val EdgeGap = 8.dp

/** How much the row grows as it lifts. */
private const val LIFT_SCALE = 1.04f
private const val SCRIM_ALPHA = 0.32f

/** The place row's bar follows the first a beat later, so the two read as one unfolding. */
private const val SECOND_BAR_DELAY_MS = 60L
