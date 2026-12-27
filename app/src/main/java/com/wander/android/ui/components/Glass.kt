package com.wander.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.ui.theme.LocalDarkTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurDefaults
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource

/**
 * Frosted glass: chrome floating over a screen (the dock, the docked player, the bars, the
 * notices) lets what is under it show through, blurred, instead of hiding it behind a solid card.
 *
 * This is the shell's glass, which blurs the screens themselves. Null when the "Frosted glass"
 * setting is off, and where the phone can't blur what lies behind a view (see [isGlassSupported]):
 * there every card stays solid, exactly as it was.
 */
val LocalGlass = staticCompositionLocalOf<HazeState?> { null }

/**
 * Whether this phone can blur a backdrop: Android 12 and up, minus the devices Haze itself
 * excludes. Elsewhere Haze would only draw a plain translucent scrim, which shows the content sharp
 * through the card, so glass is off and its setting hidden.
 */
fun isGlassSupported(): Boolean = HazeBlurDefaults.isBlurEnabledByDefault()

/** The shell's glass for the setting's value — see [LocalGlass]. */
@Composable
fun rememberGlass(enabled: Boolean): HazeState? = remember(enabled) {
    if (enabled && isGlassSupported()) HazeState() else null
}

/**
 * A page's own glass, for a bar inside the page: Haze never samples a source the effect itself
 * sits in, so a top bar can't use the shell's. Null whenever the shell's glass is.
 */
@Composable
fun rememberPageGlass(): HazeState? {
    val on = LocalGlass.current != null
    return remember(on) { if (on) HazeState() else null }
}

/** Marks what [state]'s glass blurs. Nothing at all when glass is off. */
fun Modifier.glassSource(state: HazeState?): Modifier = if (state == null) this else hazeSource(state)

/** Marks the screens themselves as what the shell's glass blurs, not the chrome over them. */
@Composable
fun Modifier.shellGlassSource(): Modifier = glassSource(LocalGlass.current)

/** How much of a glass card's own colour covers the blur — enough to keep its text legible. */
const val GLASS_FILL_ALPHA = 0.6f

/** The same for the search field and buttons sitting on the dock's glass. */
const val GLASS_CONTROL_ALPHA = 0.55f

/** How much the content is blurred. A touch over Haze's default, so text behind can't be read. */
private val GlassBlurRadius = 24.dp

/**
 * How far into opening the player the mini player's blur is gone and its own colour is whole. The
 * blur is redrawn every frame over the card's whole area, so a card growing to the full screen
 * while still blurring cost a full-screen blur a frame for the whole opening: the lag felt on
 * expanding the player.
 */
const val GLASS_HANDOFF = 0.2f

/** How much of the glass is left [progress] of the way into opening; see [GLASS_HANDOFF]. */
fun glassLeft(progress: Float): Float = (1f - progress / GLASS_HANDOFF).coerceIn(0f, 1f)

/**
 * Blurs what [state]'s source draws under this node, tinted by [fill] at [GLASS_FILL_ALPHA] (none
 * when null, for a caller that paints its own colour). The caller clips to its shape first: the
 * blur fills the node's bounds. [alpha] is read while drawing, so a fade that changes every frame
 * recomposes nothing, and at 0 the blur isn't drawn at all.
 *
 * The backdrop is first painted with the screen's own background: where nothing is drawn under the
 * card, the blur would otherwise be transparent, letting the sharp content show through it.
 *
 * Blurred from a half-size copy of what is under it ([HazePerformanceMode.Performance]): at this
 * radius the result looks the same, and it is a quarter of the pixels to blur every frame
 * something scrolls under the dock and the mini player.
 */
@Composable
fun Modifier.glass(state: HazeState?, fill: Color?, alpha: () -> Float = { 1f }): Modifier {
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
    return hazeBlur(input = HazeInput.Sources(state), style = style, performanceMode = HazePerformanceMode.Performance)
}

/** The hairline that keeps a glass card's edge crisp now that it has no shadow to draw it. */
@Composable
fun glassEdgeColor(): Color = Color.White.copy(alpha = if (LocalDarkTheme.current) 0.08f else 0.6f)

/**
 * A [Surface] that turns to glass over [state]'s source: its [color] becomes the blur's tint, and
 * its shadow, which would show through as a grey smudge, gives way to the [glassEdgeColor] hairline.
 * Over a null [state] it is the same solid card as before.
 */
@Composable
fun GlassSurface(
    state: HazeState?,
    shape: Shape,
    color: Color,
    shadowElevation: Dp,
    modifier: Modifier = Modifier,
    contentColor: Color = contentColorFor(color),
    content: @Composable () -> Unit
) {
    Surface(
        shape = shape,
        color = if (state == null) color else Color.Transparent,
        contentColor = contentColor,
        shadowElevation = if (state == null) shadowElevation else 0.dp,
        border = if (state == null) null else BorderStroke(1.dp, glassEdgeColor()),
        modifier = modifier.clip(shape).glass(state, color),
        content = content
    )
}
