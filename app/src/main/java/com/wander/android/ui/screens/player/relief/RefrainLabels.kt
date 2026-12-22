package com.wander.android.ui.screens.player.relief

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wander.android.R
import kotlin.math.roundToInt

/**
 * "Chorus 1", "Chorus 2"… above the relief, each where its refrain [starts] (0 to 1 along the
 * track), the one playing lit, and each a tap to jump there. A label that would run into the one
 * before it is left out, as two refrains seconds apart on a narrow bar would, rather than drawn
 * over it; the seek bar's screen reader actions still list every refrain.
 *
 * Always [LabelRowHeight] tall, refrains or not, so lyrics arriving after the track starts do not
 * push the player around.
 */
@Composable
internal fun RefrainLabels(
    starts: List<Float>,
    current: Int,
    enabled: Boolean,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    Layout(
        modifier = modifier.fillMaxWidth().height(LabelRowHeight),
        content = {
            starts.indices.forEach { index ->
                Text(
                    text = stringResource(R.string.relief_refrain, index + 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (index == current) accent else accent.copy(alpha = IDLE_ALPHA),
                    maxLines = 1,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button, enabled = enabled) { onJump(index) }
                        .padding(end = 4.dp)
                )
            }
        }
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            var free = 0
            placeables.forEachIndexed { index, placeable ->
                val x = (starts[index] * constraints.maxWidth).roundToInt()
                    .coerceAtMost(constraints.maxWidth - placeable.width)
                    .coerceAtLeast(0)
                if (x >= free) {
                    placeable.placeRelative(x, constraints.maxHeight - placeable.height)
                    free = x + placeable.width + LabelGap.roundToPx()
                }
            }
        }
    }
}

internal val LabelRowHeight = 16.dp
private val LabelGap = 6.dp
private const val IDLE_ALPHA = 0.6f
