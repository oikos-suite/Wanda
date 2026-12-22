package com.wander.android.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wander.android.ui.theme.LocalReducedMotion

/**
 * Shown when a screen has nothing to display. Framed with an expressive Material shape backdrop,
 * headline typography, and clear next steps.
 *
 * It arrives rather than appears: the emblem opens out of a plain circle into its burst as it
 * turns upright, then the words and the button rise in one after another. Once, then it is still.
 *
 * Takes string resources: empty-state copy is fixed text and belongs in `strings.xml`.
 */
@Composable
fun EmptyState(
    @StringRes title: Int,
    @StringRes message: Int,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.MusicNote,
    @StringRes actionLabel: Int? = null,
    onAction: (() -> Unit)? = null
) {
    EmptyState(
        title = stringResource(title),
        message = stringResource(message),
        modifier = modifier,
        icon = icon,
        actionLabel = actionLabel?.let { stringResource(it) },
        onAction = onAction
    )
}

/**
 * [EmptyState] for text that is assembled at runtime (a search query quoted back, a name).
 * Fixed copy uses the `@StringRes` overload above.
 */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.MusicNote,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.padding(horizontal = 40.dp)
    ) {
        Emblem(icon)
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.balanced(),
            textAlign = TextAlign.Center,
            modifier = Modifier.riseIn(stagger(1))
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.balanced(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.riseIn(stagger(2))
        )
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.padding(top = 8.dp).riseIn(stagger(BUTTON_ORDER))
            ) {
                Text(actionLabel)
            }
        }
    }
}

/** The icon on its shape: a circle that opens into a burst while it grows and turns upright. */
@Composable
private fun Emblem(icon: ImageVector) {
    val reduced = LocalReducedMotion.current
    var open by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { open = true }
    val shape = rememberPressMorphShape(
        resting = MaterialShapes.SoftBurst,
        pressed = MaterialShapes.Circle,
        isPressed = !open
    )
    val turn by animateFloatAsState(
        targetValue = if (open) 0f else 1f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "emblemTurn"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(72.dp)
            .graphicsLayer {
                val scale = 1f - turn * EMBLEM_GROWS_BY
                scaleX = scale
                scaleY = scale
                alpha = (1f - turn).coerceIn(0f, 1f)
                rotationZ = turn * EMBLEM_TURN
            }
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
        )
    }
}

/** Lines of about the same length, so a short centred text never leaves its last word on its own. */
private fun TextStyle.balanced(): TextStyle = copy(lineBreak = LineBreak.Heading)

/** After the emblem, the title and the message. */
private const val BUTTON_ORDER = 3
private const val EMBLEM_GROWS_BY = 0.4f
private const val EMBLEM_TURN = -50f
