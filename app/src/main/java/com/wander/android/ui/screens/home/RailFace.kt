package com.wander.android.ui.screens.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.Artwork
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * One artist on the rail: a cookie-shaped portrait inside a cookie-shaped halo.
 *
 * The halo turns once on the slow spring while the portrait squashes and springs back, as if the
 * turn had wound it up; pressing the face shrinks the portrait under the finger.
 */
@Composable
internal fun RailFace(
    artist: RailArtist,
    onTurned: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colours = MaterialTheme.colorScheme
    val halo = if (artist.fresh) {
        Brush.sweepGradient(listOf(colours.primary, colours.tertiary, colours.secondary, colours.primary))
    } else {
        SolidColor(colours.surfaceContainerHighest)
    }
    val rotation = remember(artist.key) { Animatable(0f) }
    val squash = remember(artist.key) { Animatable(1f) }
    val spin = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(artist.key, artist.turn) {
        if (!artist.turn) return@LaunchedEffect
        coroutineScope {
            launch { rotation.animateTo(FULL_TURN, spin) }
            launch { squash.animateTo(1f, squashSpec()) }
        }
        onTurned()
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) PRESSED_SCALE else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "railFacePress"
    )
    val description = if (artist.fresh) stringResource(R.string.home_rail_artist_new, artist.name) else artist.name

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(FACE_SIZE.dp)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
    ) {
        FaceRing(
            portrait = artist.portrait,
            halo = halo,
            rotation = { rotation.value },
            scale = { squash.value * press }
        )
        Text(
            text = artist.name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (artist.fresh) FontWeight.Bold else FontWeight.Normal,
            color = if (artist.fresh) colours.onSurface else colours.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/** The halo and the portrait inside it, both cookie-shaped; read at draw time, so turning redraws only. */
@Composable
private fun FaceRing(portrait: String?, halo: Brush, rotation: () -> Float, scale: () -> Float) {
    val cookie = MaterialShapes.Cookie9Sided.toShape()
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(FACE_SIZE.dp)) {
        Box(
            Modifier
                .size(FACE_SIZE.dp)
                .graphicsLayer { rotationZ = rotation() }
                .clip(cookie)
                .background(halo)
        )
        Artwork(
            url = portrait,
            contentDescription = null,
            sizeDp = PORTRAIT_SIZE.dp,
            shape = cookie,
            modifier = Modifier.size(PORTRAIT_SIZE.dp).graphicsLayer {
                scaleX = scale()
                scaleY = scale()
            }
        )
    }
}

/** In, overshoot, settle: the portrait's answer to its halo going round. */
private fun squashSpec() = keyframes {
    durationMillis = SQUASH_MS
    1f at 0
    SQUASHED at SQUASHED_AT_MS
    OVERSHOOT at OVERSHOOT_AT_MS
    1f at SQUASH_MS
}

private const val FACE_SIZE = 62
private const val PORTRAIT_SIZE = 53
private const val FULL_TURN = 360f
private const val PRESSED_SCALE = 0.88f
private const val SQUASH_MS = 1_400
private const val SQUASHED_AT_MS = 420
private const val OVERSHOOT_AT_MS = 840
private const val SQUASHED = 0.86f
private const val OVERSHOOT = 1.06f
