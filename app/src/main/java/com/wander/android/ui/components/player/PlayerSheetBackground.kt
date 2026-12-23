package com.wander.android.ui.components.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.util.lerp

/** How dark the cover's colour is taken before tinting. 0 = the seed itself, 1 = black. */
private const val DEEPEN_AMOUNT = 0.08f

/** How much of that colour tints the surface, docked or expanded alike — the base, flat layer. */
private const val SEED_BLEND_AMOUNT = 0.42f

/** How far toward white the seed is lifted for the ambient scrim's own two colour stops. */
private const val LIFT_AMOUNT = 0.32f

/** How strongly the scrim's brightest stop reads over the flat base. Deliberately subtle. */
private const val SCRIM_BLEND_AMOUNT = 0.16f

/**
 * How far the scrim's centre drifts side to side across the sheet's width, as a fraction of it —
 * small on purpose: this is meant to read as the surface breathing, not as a spotlight sweeping.
 */
private const val DRIFT_RANGE_FRACTION = 0.22f

/** How much of the scrim's brightest stop is left half way out. */
private const val SCRIM_MID_SHARE = 0.35f

/** What [drawPlayerSheetBackground] paints with; read as it draws, since both ease. */
@Stable
internal class PlayerSheetColors(flat: State<Color>, scrim: State<Color>) {
    /** The base, over the whole sheet. */
    val flat: Color by flat

    /** The scrim's brightest stop, already over [flat]: the same as it with no cover's colour. */
    val scrim: Color by scrim
}

/**
 * The sheet's colours over [baseColor], tinted by [coverSeed] when cover-art theming is on. A new
 * cover's ease in over the last one's.
 */
@Composable
internal fun rememberPlayerSheetColors(baseColor: Color, coverSeed: Color?): PlayerSheetColors {
    val flat = coverSeed?.let { lerpColor(baseColor, lerpColor(it, Color.Black, DEEPEN_AMOUNT), SEED_BLEND_AMOUNT) }
        ?: baseColor
    val scrim = coverSeed?.let { lerpColor(flat, lerpColor(it, Color.White, LIFT_AMOUNT), SCRIM_BLEND_AMOUNT) } ?: flat
    val spec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val easedFlat = animateColorAsState(flat, spec, label = "playerSheetFlat")
    val easedScrim = animateColorAsState(scrim, spec, label = "playerSheetScrim")
    return remember(easedFlat, easedScrim) { PlayerSheetColors(easedFlat, easedScrim) }
}

/**
 * Draws the player sheet's background: a flat cover-tinted base, since the base colour is now the
 * same value docked and expanded (see where this is called from `PlayerSheet.kt`) — the same *exact*
 * base colour at every point of the drag, not just the same two endpoints — plus an ambient scrim
 * on top of it: a two-stop radial gradient, built from the same cover's colour, whose centre drifts
 * slowly across the top of the sheet as [seekProgress] advances.
 *
 * The base flat fill is load-bearing on its own and must stay exactly that: a gradient standing in
 * for it once left the foot of the screen — where the controls live — reading as the darkest,
 * heaviest part of the player, which is why it was pulled back out from here before. The scrim is
 * additive on top of that unconditionally flat base rather than a replacement for it, is capped at
 * [SCRIM_BLEND_AMOUNT] so it never dominates the surface, and fades to fully transparent well short of
 * the sheet's bottom edge — the base colour is what the player's controls always sit on.
 */
internal fun DrawScope.drawPlayerSheetBackground(
    colors: PlayerSheetColors,
    seekProgress: Float,
    /** Below 1 while the strip is frosted glass — see `sheetFillAlpha`. */
    alpha: Float = 1f
) {
    val flat = colors.flat
    val scrim = colors.scrim
    drawRect(flat, alpha = alpha)
    if (scrim == flat) return

    val driftX = lerp(0.5f - DRIFT_RANGE_FRACTION / 2f, 0.5f + DRIFT_RANGE_FRACTION / 2f, seekProgress.coerceIn(0f, 1f))
    drawRect(
        brush = Brush.radialGradient(
            // Three stops, not two: a single fade from the brightest to transparent reads as one flat
            // spot with a hard-ish edge at this size, where a mid stop keeps the middle of the
            // gradient's own falloff instead of a straight fade holding the same brightness too long.
            colorStops = arrayOf(
                0f to scrim,
                0.55f to lerpColor(flat, scrim, SCRIM_MID_SHARE),
                1f to Color.Transparent
            ),
            center = Offset(size.width * driftX, 0f),
            radius = size.width.coerceAtLeast(1f)
        ),
        alpha = alpha
    )
}
