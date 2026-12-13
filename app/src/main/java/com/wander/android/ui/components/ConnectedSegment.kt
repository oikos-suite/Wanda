package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp

/**
 * One button of an M3 Expressive connected group, the piece [ConnectedGroup] and the player's
 * transport are both built from: round on the group's outer ends ([first], [last]) and nearly
 * square where it meets a neighbour. Pressed, it widens on a spring while its neighbours give way,
 * and its corners round off to [outerCorner], so the group answers the finger as one.
 *
 * [restCorner] replaces all four resting corners, for a segment whose shape says something on its
 * own, like play going squarer while music plays; a change to it animates. [interactionSource] is
 * for a caller that reads the press itself, such as hold-to-seek on skip. [joinedTop] keeps the top
 * corners at the inner corner, pressed or not, for a group that hangs from a card above it.
 */
@Composable
internal fun RowScope.ConnectedSegment(
    onClick: () -> Unit,
    container: Color,
    content: Color,
    outerCorner: Dp,
    first: Boolean,
    last: Boolean,
    modifier: Modifier = Modifier,
    baseWeight: Float = 1f,
    enabled: Boolean = true,
    restCorner: Dp? = null,
    interactionSource: MutableInteractionSource? = null,
    joinedTop: Boolean = false,
    body: @Composable () -> Unit
) {
    val interaction = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val weight by animateFloatAsState(
        if (pressed) baseWeight * PRESSED_GROWTH else baseWeight,
        spatial,
        label = "segmentWeight"
    )
    val round by animateFloatAsState(if (pressed) 1f else 0f, spatial, label = "segmentRound")
    val dpSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()
    val restStart by animateDpAsState(
        restCorner ?: if (first) outerCorner else InnerCorner,
        dpSpatial,
        label = "segmentStart"
    )
    val restEnd by animateDpAsState(
        restCorner ?: if (last) outerCorner else InnerCorner,
        dpSpatial,
        label = "segmentEnd"
    )
    val start = lerp(restStart, outerCorner, round)
    val end = lerp(restEnd, outerCorner, round)
    val topStart = if (joinedTop) InnerCorner else start
    val topEnd = if (joinedTop) InnerCorner else end
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val shownContainer by animateColorAsState(container, effects, label = "segmentContainer")
    val shownContent by animateColorAsState(content, effects, label = "segmentContent")

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(topStart = topStart, bottomStart = start, topEnd = topEnd, bottomEnd = end),
        color = shownContainer,
        contentColor = shownContent,
        modifier = modifier
            .weight(weight)
            .fillMaxHeight()
            // Pressed from the moment a finger lands, not after a click's own short delay.
            .instantPress(interaction)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { body() }
    }
}

/** The gap between neighbours of a connected group. */
internal val ConnectedGap = 2.dp

/** The corner where two neighbours meet. */
private val InnerCorner = 8.dp

/** How much a pressed button takes from its neighbours. */
private const val PRESSED_GROWTH = 1.4f
