package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * A single-choice row drawn as one track with one pill under the chosen option.
 *
 * On a new choice the pill first stretches, on the fast effects spring, until it covers both the
 * old option and the new one, then lets go of the old one and snaps onto the new one on the fast
 * spatial spring, overshooting a little so the letting go reads as a squeeze. Each step ends as
 * soon as it is within half a pixel, rather than on the spring's long invisible tail, so the
 * whole move takes about a third of a second. One object moves across one track, so the eye reads it as the same list
 * being narrowed rather than as a jump. The pill's two edges only ever move apart and then
 * together, so it never folds over itself however fast the choices change. The springs come from
 * the theme's motion scheme, so reduced motion settles at once.
 *
 * Options are addressed by position. [selected] is -1 when none is chosen: the pill fades out where
 * it was and fades back in on the next choice.
 *
 * The track scrolls sideways when its options do not all fit, with [sideInset] of room before the
 * first and after the last, and turns to keep the chosen option in sight. It turns only itself:
 * asking the screen to bring the option into view also scrolled any list the track sat in, so
 * Home jumped to show the whole row each time it came back in at the top of the screen.
 */
@Composable
internal fun SlidingPillTrack(
    count: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    sideInset: Dp = 0.dp,
    /** The tray the options stand in. Clear, they stand on the page itself. */
    tray: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    enabled: Boolean = true,
    content: @Composable RowScope.(index: Int, chosen: Boolean) -> Unit
) {
    // Each option's left and right edge, in the track's content coordinates.
    val edges = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val pill = remember { SlidingPill() }
    val stretch = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val settle = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val target = edges[selected]
    val shown by animateFloatAsState(
        targetValue = if (target != null) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "pillShown"
    )
    val scroll = rememberScrollState()
    var viewport by remember { mutableIntStateOf(0) }
    // Where the track's options start in the scrolling row, and the room kept at either end.
    val lead = with(LocalDensity.current) { (sideInset + TRACK_INSET.dp).toPx() }
    LaunchedEffect(target) {
        val (left, right) = target ?: return@LaunchedEffect
        launch { scroll.reveal(lead + left, lead + right, margin = lead, viewport = viewport) }
        pill.moveTo(left, right, stretch, settle)
    }

    val colour = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { viewport = it.width }
            .horizontalScroll(scroll)
            .padding(horizontal = sideInset)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(CircleShape)
                .background(tray)
                .padding(TRACK_INSET.dp)
                .drawBehind { with(pill) { drawPill(colour.copy(alpha = colour.alpha * shown)) } }
                .selectableGroup()
        ) {
            repeat(count) { index ->
                PillOption(
                    chosen = index == selected,
                    enabled = enabled,
                    onClick = { onSelect(index) },
                    onEdges = { bounds -> if (edges[index] != bounds) edges[index] = bounds }
                ) { content(index, it) }
            }
        }
    }
}

/**
 * Scrolls just far enough that [start]..[end], with [margin] either side, is inside the [viewport];
 * nothing when it already is, as when a row comes back on screen where it was left.
 */
private suspend fun ScrollState.reveal(start: Float, end: Float, margin: Float, viewport: Int) {
    if (viewport == 0) return
    val to = when {
        start - margin < value -> start - margin
        end + margin > value + viewport -> end + margin - viewport
        else -> return
    }
    animateScrollTo(to.roundToInt().coerceIn(0, maxValue))
}

/** The pill's two edges, which only ever move apart and then together; see [SlidingPillTrack]. */
private class SlidingPill {
    private val start = Animatable(0f, EDGE_THRESHOLD_PX)
    private val end = Animatable(0f, EDGE_THRESHOLD_PX)
    private var placed by mutableStateOf(false)

    /** Stretches over [left]..[right] as well as where it is, then lets go of the old option. */
    suspend fun moveTo(left: Float, right: Float, stretch: AnimationSpec<Float>, settle: AnimationSpec<Float>) {
        if (!placed) {
            // The first choice is where the pill starts, not somewhere it travels to.
            start.snapTo(left)
            end.snapTo(right)
            placed = true
            return
        }
        coroutineScope {
            launch { start.animateTo(min(start.value, left), stretch) }
            launch { end.animateTo(max(end.value, right), stretch) }
        }
        coroutineScope {
            launch { start.animateTo(left, settle) }
            launch { end.animateTo(right, settle) }
        }
    }

    fun DrawScope.drawPill(color: Color) {
        if (!placed || color.alpha == 0f) return
        drawRoundRect(
            color = color,
            topLeft = Offset(start.value, 0f),
            size = Size(max(0f, end.value - start.value), size.height),
            cornerRadius = CornerRadius(size.height / 2)
        )
    }
}

/** One option's slot: reports its edges for the pill and takes the tint that suits its state. */
@Composable
private fun PillOption(
    chosen: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onEdges: (Pair<Float, Float>) -> Unit,
    content: @Composable RowScope.(chosen: Boolean) -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "pillOptionTint"
    )
    CompositionLocalProvider(LocalContentColor provides tint) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .onPlaced { coordinates ->
                    val left = coordinates.positionInParent().x
                    onEdges(left to left + coordinates.size.width)
                }
                .clip(CircleShape)
                .selectable(selected = chosen, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                .height(OPTION_HEIGHT.dp)
                .padding(horizontal = OPTION_PADDING.dp)
        ) {
            content(chosen)
        }
    }
}

/** Close enough, in pixels, for an edge to count as arrived and the next step to start. */
private const val EDGE_THRESHOLD_PX = 0.5f

// The same 48 dp overall height as the connected toggle rows it stands beside.
private const val TRACK_INSET = 4
private const val OPTION_HEIGHT = 40
private const val OPTION_PADDING = 14
