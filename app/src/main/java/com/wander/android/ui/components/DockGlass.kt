package com.wander.android.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.wander.android.ui.theme.LocalDarkTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurDefaults
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource

/**
 * The frosted glass behind the dock and the docked mini player: what scrolls under them shows
 * through, blurred, instead of vanishing behind two solid cards.
 *
 * Null where the platform can't blur a backdrop (below Android 12, and the devices Haze itself
 * excludes). Those keep the solid cards exactly as they were: Haze would otherwise draw a plain
 * translucent scrim there, which shows the content sharp through the card, not frosted.
 */
val LocalDockGlass = staticCompositionLocalOf<HazeState?> { null }

/** One state for the whole shell, provided around it, or null where glass is off — see [LocalDockGlass]. */
@Composable
fun rememberDockGlass(): HazeState? = remember {
    if (HazeBlurDefaults.isBlurEnabledByDefault()) HazeState() else null
}

/** How much of a glass card's own colour covers the blur — enough to keep its text legible. */
const val GLASS_FILL_ALPHA = 0.6f

/** The same for the search field and buttons sitting on the dock's glass. */
const val GLASS_CONTROL_ALPHA = 0.55f

/** How much the cards' content is blurred. A touch over Haze's default, so text behind can't be read. */
private val GlassBlurRadius = 24.dp

/** Marks what the glass blurs: the screens themselves, not the chrome floating over them. */
@Composable
fun Modifier.dockGlassSource(): Modifier = LocalDockGlass.current?.let { hazeSource(it) } ?: this

/**
 * Blurs what lies under this node, tinted by [fill] at [GLASS_FILL_ALPHA]. The caller clips to its
 * shape first: the blur fills the node's bounds. [alpha] is read while drawing, so a fade that
 * changes every frame (the player opening over the strip) recomposes nothing, and at 0 the blur
 * isn't drawn at all.
 *
 * The backdrop is first painted with the screen's own background: where nothing is drawn under the
 * card, the blur would otherwise be transparent, letting the sharp content show through it.
 */
@Composable
fun Modifier.dockGlass(state: HazeState?, fill: Color?, alpha: () -> Float = { 1f }): Modifier {
    if (state == null) return this
    val background = MaterialTheme.colorScheme.background
    val style = remember(background, fill, alpha) {
        HazeBlurStyle {
            blurRadius(GlassBlurRadius)
            backgroundColor(background)
            colorEffects(fill?.let { listOf(HazeColorEffect.tint(it.copy(alpha = GLASS_FILL_ALPHA))) }.orEmpty())
            alpha(alpha())
        }
    }
    return hazeBlur(input = HazeInput.Sources(state), style = style)
}

/** The hairline that keeps a glass card's edge crisp now that it has no shadow to draw it. */
@Composable
fun glassEdgeColor(): Color = Color.White.copy(alpha = if (LocalDarkTheme.current) 0.08f else 0.6f)
