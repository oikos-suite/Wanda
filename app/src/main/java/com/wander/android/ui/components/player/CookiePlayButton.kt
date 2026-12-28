package com.wander.android.ui.components.player

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.rememberPressScale
import com.wander.android.ui.theme.LocalReducedMotion

/**
 * Play or pause on a nine-sided cookie, which gives a quarter turn as the music starts and stops. It
 * is on screen for the whole of a session, so it never turns by itself: that would draw every frame.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CookiePlayButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val turns = remember { Animatable(0f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(isPlaying, reducedMotion) {
        if (!reducedMotion) {
            turns.snapTo(turns.value % FULL_TURN)
            turns.animateTo(turns.value + QUARTER_TURN, spec)
        }
    }

    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)
    val label = stringResource(if (isPlaying) R.string.action_pause else R.string.action_play)
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialShapes.Cookie9Sided.toShape()

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(CookieSize)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .toggleable(
                value = isPlaying,
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = CookieSize / 2),
                role = Role.Button,
                onValueChange = { onToggle() }
            )
            .semantics { contentDescription = label }
    ) {
        // Only the container turns; the icon on top of it stays upright.
        Box(
            modifier = Modifier
                .size(CookieSize)
                .graphicsLayer { rotationZ = turns.value }
                .background(scheme.primary, shape)
        )
        // The icon names itself; the button already says the same, so the icon is hidden from
        // accessibility rather than read twice.
        Box(Modifier.clearAndSetSemantics { }) {
            CompositionLocalProvider(LocalContentColor provides scheme.onPrimary) {
                PlayPauseIcon(isPlaying = isPlaying, isBuffering = isBuffering, iconSize = CookieIconSize)
            }
        }
    }
}

private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90f

private val CookieSize = 48.dp
private val CookieIconSize = 24.dp
