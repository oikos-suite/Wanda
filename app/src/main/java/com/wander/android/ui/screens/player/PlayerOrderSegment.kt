package com.wander.android.ui.screens.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.ConnectedSegment

/**
 * Shuffle or repeat: an end of the transport group. Off, it wears the group's neutral surface; on,
 * the primary container, the colour every switched-on toggle in the app's connected groups takes.
 *
 * In a jam or a listen-along the running order is somebody else's, so the segment dims rather than
 * disappears (a control that vanishes reads as a bug, one that dims reads as "not right now") and
 * announces [unavailableDescription] in place of [description].
 *
 * @param spinOnToggle for a toggle whose icon never swaps (shuffle): a half turn on each flip stands
 *   in for the "something happened" motion the others get from their icon changing.
 */
@Composable
internal fun RowScope.PlayerOrderSegment(
    icon: ImageVector,
    description: String,
    unavailableDescription: String,
    active: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    first: Boolean,
    last: Boolean,
    spinOnToggle: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val content = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    ConnectedSegment(
        onClick = onToggle,
        container = if (active) scheme.primaryContainer else scheme.surfaceContainerHighest,
        content = if (enabled) content else content.copy(alpha = DISABLED_ALPHA),
        outerCorner = TransportCorner,
        first = first,
        last = last,
        enabled = enabled,
        modifier = Modifier.semantics {
            role = Role.Switch
            toggleableState = ToggleableState(active)
            contentDescription = if (enabled) description else unavailableDescription
        }
    ) {
        OrderIcon(icon, active, spinOnToggle)
    }
}

@Composable
private fun OrderIcon(icon: ImageVector, active: Boolean, spin: Boolean) {
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    if (spin) {
        val rotation = remember { Animatable(0f) }
        LaunchedEffect(active) { rotation.animateTo(rotation.value + HALF_TURN, spatial) }
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .size(IconSize)
                .graphicsLayer { rotationZ = rotation.value }
        )
        return
    }
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    AnimatedContent(
        targetState = icon,
        transitionSpec = {
            (fadeIn(effects) + scaleIn(spatial, initialScale = 0.6f))
                .togetherWith(fadeOut(effects) + scaleOut(spatial, targetScale = 0.6f))
        },
        label = "order-toggle-icon"
    ) { targetIcon ->
        Icon(imageVector = targetIcon, contentDescription = null, modifier = Modifier.size(IconSize))
    }
}

private const val HALF_TURN = 180f

/** Material's disabled-content opacity, for an icon that is present but not yours to press. */
private const val DISABLED_ALPHA = 0.38f

private val IconSize = 24.dp
