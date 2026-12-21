package com.wander.android.ui.screens.player.lyrics

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The lines' lettering: large and heavy, to be read from across a room. */
@Composable
@ReadOnlyComposable
internal fun lyricStyle(): TextStyle = MaterialTheme.typography.headlineLarge.copy(
    fontSize = 34.sp,
    lineHeight = 40.sp,
    fontWeight = FontWeight.ExtraBold,
    letterSpacing = (-0.5).sp
)

/**
 * White on the light, whatever the app's own colours: the light is dark in a light theme too, and
 * white is the one colour that reads on every cover.
 */
@Composable
internal fun OnLight(ground: Color, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MaterialTheme.colorScheme.onLight(ground)) {
        CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
    }
}

private fun ColorScheme.onLight(ground: Color): ColorScheme = copy(
    primary = Color.White,
    onPrimary = ground,
    primaryContainer = Color.White,
    onPrimaryContainer = ground,
    secondaryContainer = Color.White.copy(alpha = 0.16f),
    onSecondaryContainer = Color.White,
    surfaceContainer = lerp(ground, Color.White, RAISED),
    surfaceContainerHighest = lerp(ground, Color.White, RAISED_HIGH),
    onSurface = Color.White,
    onSurfaceVariant = Color.White.copy(alpha = 0.8f)
)

/**
 * Dissolves the lines before they reach the header and again on the way to the screen's foot, by
 * their own alpha: there is no one colour behind them to fade to. [top] is where the header ends;
 * [raised] is 1 while the controls at the foot stand taller than usual.
 */
internal fun Modifier.dissolveEdges(top: Float, raised: () -> Float): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val height = size.height
        val lift = raised() * FOOT_LIFT
        drawRect(
            Brush.verticalGradient(
                0f to Color.Transparent,
                (top / height).coerceIn(0f, 1f) to Color.Transparent,
                (top / height + TOP_FADE).coerceIn(0f, 1f) to Color.Black,
                FOOT_FADES_FROM - lift to Color.Black,
                FOOT_GONE_AT - lift to Color.Transparent,
                1f to Color.Transparent
            ),
            blendMode = BlendMode.DstIn
        )
    }

/** How far towards white what stands on the ground is. */
private const val RAISED = 0.1f
private const val RAISED_HIGH = 0.2f

private const val TOP_FADE = 0.1f
private const val FOOT_FADES_FROM = 0.7f
private const val FOOT_GONE_AT = 0.92f
private const val FOOT_LIFT = 0.17f
