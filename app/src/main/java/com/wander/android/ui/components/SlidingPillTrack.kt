package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.SourceType
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * The source filter's single-choice row, drawn as one track with one pill under the chosen option.
 *
 * On a new choice the pill's leading edge runs ahead on the fast spring while its trailing edge
 * follows on the slow one, so the pill stretches over the options in between and then settles on
 * the new one. One object moves across one track: the eye reads it as the same list being
 * filtered, not as a jump to another page. The springs come from the theme's motion scheme, so
 * reduced motion settles at once.
 *
 * [content] draws one option inside its padded slot, already tinted with the colour that suits
 * whether it is chosen.
 */
@Composable
internal fun SlidingPillTrack(
    options: List<SourceType?>,
    selected: SourceType?,
    onSelect: (SourceType?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.(option: SourceType?, chosen: Boolean) -> Unit
) {
    // Each option's left and right edge, in the track's content coordinates.
    val edges = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val start = remember { Animatable(0f) }
    val end = remember { Animatable(0f) }
    var placed by remember { mutableStateOf(false) }
    val lead = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val trail = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val target = edges[options.indexOf(selected)]

    LaunchedEffect(target) {
        val (left, right) = target ?: return@LaunchedEffect
        if (!placed) {
            start.snapTo(left)
            end.snapTo(right)
            placed = true
            return@LaunchedEffect
        }
        val forward = right > end.value
        coroutineScope {
            launch { start.animateTo(left, if (forward) trail else lead) }
            launch { end.animateTo(right, if (forward) lead else trail) }
        }
    }

    val pill = MaterialTheme.colorScheme.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(TRACK_INSET.dp)
            .drawBehind {
                if (placed && target != null) {
                    drawRoundRect(
                        color = pill,
                        topLeft = Offset(start.value, 0f),
                        size = Size(end.value - start.value, size.height),
                        cornerRadius = CornerRadius(size.height / 2)
                    )
                }
            }
            .selectableGroup()
    ) {
        options.forEachIndexed { index, option ->
            PillOption(
                chosen = option == selected,
                enabled = enabled,
                onClick = { onSelect(option) },
                onEdges = { bounds -> if (edges[index] != bounds) edges[index] = bounds }
            ) { content(option, it) }
        }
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

// The same 48 dp overall height as the connected toggle rows it stands beside.
private const val TRACK_INSET = 4
private const val OPTION_HEIGHT = 40
private const val OPTION_PADDING = 14
