package com.wander.android.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

/**
 * The player's colours: its page is the cover's own colour rather than a neutral with a hint of it,
 * so that the foot of the cover fades into itself. With no cover to take a colour from, and on true
 * black, the colours around it stay as they are.
 */
@Composable
internal fun CoverGroundTheme(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val root = LocalTintRoot.current
    val dark = LocalDarkTheme.current
    val seed = root?.seed?.takeUnless { root.amoled && dark }
    val grounded = remember(scheme, seed, dark) { seed?.let { scheme.onCoverGround(it, dark) } ?: scheme }
    MaterialExpressiveTheme(
        colorScheme = grounded,
        motionScheme = MaterialTheme.motionScheme,
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography,
        content = content
    )
}

/**
 * [this] scheme standing on [seed]'s colour. How light each surface is does not depend on the cover,
 * only its hue and strength do, which is what keeps the text on it readable whatever the cover.
 */
internal fun ColorScheme.onCoverGround(seed: Color, dark: Boolean): ColorScheme {
    val hsl = seed.toHsl()
    val steps = if (dark) DarkGround else LightGround
    val strength = (hsl[1] * steps.strength).coerceAtMost(steps.strongest)
    fun tone(lightness: Float, of: Float = strength) = Color.hsl(hsl[0], of, lightness)
    val ground = tone(steps.ground)
    val raised = tone(steps.raised)
    return copy(
        primary = primary.takeIf { contrastRatio(it, raised) >= MIN_TEXT_CONTRAST } ?: tone(steps.accent),
        onPrimary = if (contrastRatio(primary, raised) >= MIN_TEXT_CONTRAST) onPrimary else tone(steps.onAccent),
        background = ground,
        onBackground = tone(steps.ink),
        surface = ground,
        onSurface = tone(steps.ink),
        surfaceVariant = tone(steps.highest),
        onSurfaceVariant = tone(steps.quietInk),
        surfaceContainerLowest = tone(steps.lowest),
        surfaceContainerLow = tone((steps.ground + steps.raised) / 2),
        surfaceContainer = tone((steps.ground + steps.raised) / 2),
        surfaceContainerHigh = raised,
        surfaceContainerHighest = tone(steps.highest),
        outlineVariant = tone(steps.highest)
    )
}

/** How light each part of the player is, and how much of the cover's colour goes into it. */
private class GroundSteps(
    /** Of the cover's own strength, up to [strongest]. */
    val strength: Float,
    val strongest: Float,
    val lowest: Float,
    val ground: Float,
    val raised: Float,
    val highest: Float,
    val ink: Float,
    val quietInk: Float,
    val accent: Float,
    val onAccent: Float
)

private val DarkGround = GroundSteps(
    strength = 0.5f, strongest = 0.32f,
    lowest = 0.1f, ground = 0.13f, raised = 0.2f, highest = 0.27f,
    ink = 0.95f, quietInk = 0.8f, accent = 0.86f, onAccent = 0.14f
)

private val LightGround = GroundSteps(
    strength = 0.8f, strongest = 0.55f,
    lowest = 0.94f, ground = 0.89f, raised = 0.83f, highest = 0.75f,
    ink = 0.1f, quietInk = 0.24f, accent = 0.22f, onAccent = 1f
)
