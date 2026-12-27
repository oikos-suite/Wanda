package com.wander.android.ui.screens.player.lyrics

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The lines' lettering: large and heavy, to be read from across a room. */
@Composable
@ReadOnlyComposable
internal fun lyricStyle(): TextStyle = MaterialTheme.typography.headlineLarge.copy(
    fontSize = 27.sp,
    lineHeight = 34.sp,
    fontWeight = FontWeight.ExtraBold,
    letterSpacing = (-0.3).sp
)

/**
 * The player's own colours, or white on the light once [isLit], whatever they are: the light is dark
 * in a light theme too, and white is the one colour that reads on every cover.
 */
@Composable
internal fun LitTheme(isLit: Boolean, ground: Color, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // The theme is always there, only its colours change: put round the content when the light
    // comes, it would take the content down and build it again.
    MaterialTheme(colorScheme = if (isLit) remember(scheme, ground) { scheme.onLight(ground) } else scheme) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            content = content
        )
    }
}

private fun ColorScheme.onLight(ground: Color): ColorScheme = copy(
    primary = Color.White,
    onPrimary = ground,
    primaryContainer = Color.White,
    onPrimaryContainer = ground,
    secondaryContainer = Color.White.copy(alpha = 0.16f),
    onSecondaryContainer = Color.White,
    surfaceContainerLowest = ground,
    surfaceContainer = lerp(ground, Color.White, RAISED),
    // See-through, so the light still moves behind the player's buttons.
    surfaceContainerHigh = Color.White.copy(alpha = 0.13f),
    surfaceContainerHighest = lerp(ground, Color.White, RAISED_HIGH),
    onSurface = Color.White,
    onSurfaceVariant = Color.White.copy(alpha = 0.8f)
)

/** How far towards white what stands on the ground is. */
private const val RAISED = 0.1f
private const val RAISED_HIGH = 0.2f
