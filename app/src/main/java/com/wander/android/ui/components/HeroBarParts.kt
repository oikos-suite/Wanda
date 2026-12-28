package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.R

/** The way back, dark glass over the page's [picture][isOverPicture] and the theme's own button after it. */
@Composable
internal fun HeroBackButton(onBack: () -> Unit, isOverPicture: Boolean) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scheme = MaterialTheme.colorScheme
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val container by animateColorAsState(
        if (isOverPicture) OnPicture else scheme.surfaceContainerHigh,
        effects,
        label = "heroBackContainer"
    )
    val content by animateColorAsState(
        if (isOverPicture) Color.White else scheme.onSurface,
        effects,
        label = "heroBackContent"
    )
    FilledTonalIconButton(
        onClick = onBack,
        // Round at rest, as the way back is everywhere in Android, and squarer while it is held.
        shape = rememberPressMorphShape(MaterialShapes.Circle, MaterialShapes.Square, pressed),
        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = container, contentColor = content),
        interactionSource = interaction,
        modifier = Modifier.size(OnPictureSize)
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
    }
}

/**
 * A round button standing on a picture, or a plain icon where [there is none][isOnPicture]. [isLit]
 * fills it, for one whose choice narrows the page.
 */
@Composable
internal fun PictureButton(
    icon: ImageVector,
    label: String,
    isLit: Boolean = false,
    isOnPicture: Boolean = true,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    FilledIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = when {
                isLit -> scheme.primary
                isOnPicture -> OnPicture
                else -> Color.Transparent
            },
            contentColor = when {
                isLit -> scheme.onPrimary
                isOnPicture -> Color.White
                else -> scheme.onSurface
            }
        ),
        modifier = Modifier.size(OnPictureSize)
    ) {
        Icon(icon, contentDescription = label)
    }
}

/** A light shade under the status bar and the buttons on a picture, gone once [isShown] is not so. */
@Composable
internal fun PictureShade(isShown: () -> Boolean, height: Dp) {
    val shade = animateFloatAsState(
        if (isShown()) 1f else 0f,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "pictureShade"
    )
    Spacer(Modifier.fillMaxWidth().height(height).drawBehind { drawRect(ShadeBrush, alpha = shade.value) })
}

private val ShadeBrush = Brush.verticalGradient(
    listOf(Color.Black.copy(alpha = 0.42f), Color.Black.copy(alpha = 0.16f), Color.Transparent)
)

/** A button standing on a picture: dark enough for a white icon over a white cover. */
internal val OnPicture = Color.Black.copy(alpha = 0.42f)

/** The size of a button standing on a picture. */
internal val OnPictureSize = 44.dp
