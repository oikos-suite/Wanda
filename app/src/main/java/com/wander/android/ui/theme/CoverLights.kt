package com.wander.android.ui.theme

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A cover's colours as light in a dark room: [ground] is the room, [lights] what shines in it. Both
 * are dark enough for white words to be read anywhere on them, whatever the cover.
 */
@Immutable
data class CoverLights(val ground: Color, val lights: List<Color>)

/** One of a picture's colours, and how much of the picture it is. */
internal class Tint(val color: Color, val amount: Float) {
    private val hsl = FloatArray(HSL).also { ColorUtils.colorToHSL(color.toArgb(), it) }
    val chroma = maxOf(color.red, color.green, color.blue) - minOf(color.red, color.green, color.blue)

    /** As light rather than paint: the same hue, never murky nor washed out. */
    val glow: Color get() =
        Color.hsl(hsl[0], hsl[1].coerceAtLeast(LEAST_SATURATED), hsl[2].coerceIn(DEEPEST, PALEST))

    /** In degrees round the wheel. */
    fun hueApartFrom(other: Tint): Float = abs(hsl[0] - other.hsl[0]).let { min(it, FULL_TURN - it) }

    private companion object {
        const val HSL = 3
        const val FULL_TURN = 360f
        const val LEAST_SATURATED = 0.55f
        const val DEEPEST = 0.45f
        const val PALEST = 0.62f
    }
}

/** The lights of the cover at [url], or of [fallback]'s colours until it is read and where there is none. */
@Composable
fun rememberCoverLights(url: String?, fallback: List<Color>): CoverLights {
    val context = LocalContext.current
    val read by produceState<CoverLights?>(initialValue = null, url) {
        value = url?.takeIf { it.isNotBlank() }?.let { loadSmallCover(context, it) }?.let { cover ->
            withContext(Dispatchers.Default) { tintsOf(cover).takeIf { it.isNotEmpty() }?.let(::coverLightsOf) }
        }
    }
    return read ?: remember(fallback) { coverLightsOf(fallback.map { Tint(it, 1f) }) }
}

private fun tintsOf(cover: Bitmap): List<Tint> = try {
    Palette.from(cover).maximumColorCount(SWATCHES).clearFilters().generate().swatches
        .map { Tint(Color(it.rgb), it.population.toFloat()) }
} catch (_: IllegalStateException) {
    // The bitmap was recycled under us, as in `extractSeedColor`: the theme's own colours will do.
    emptyList()
}

/**
 * Up to four hues of [tints] well apart from each other, the most telling first: a lot of a colour,
 * or a little of a vivid one. A cover with no colour in it is lit by its greys, as they are.
 */
internal fun coverLightsOf(tints: List<Tint>): CoverLights {
    val colorful = tints.filter { it.chroma >= GREY }
    if (colorful.isEmpty()) {
        val greys = tints.sortedByDescending { it.amount }.map { it.color }
        return CoverLights(greys.first().noBrighterThan(BRIGHTEST_GROUND), greys.asLights())
    }
    val picked = mutableListOf<Tint>()
    for (tint in colorful.sortedByDescending { sqrt(it.amount) * it.chroma }) {
        if (picked.none { it.hueApartFrom(tint) < SAME_HUE }) picked += tint
    }
    return CoverLights(
        ground = colorful.maxBy { it.amount * it.chroma }.glow.noBrighterThan(BRIGHTEST_GROUND),
        lights = picked.map { it.glow }.asLights()
    )
}

private fun List<Color>.asLights(): List<Color> {
    val shown = take(LIGHTS)
    return List(LIGHTS) { shown[it % shown.size].noBrighterThan(BRIGHTEST_LIGHT) }
}

private fun Color.noBrighterThan(limit: Float): Color {
    var dimmed = this
    var step = 0
    while (dimmed.luminance() > limit && step < DIM_STEPS) {
        step++
        dimmed = lerp(this, Color.Black, step / DIM_STEPS.toFloat())
    }
    return dimmed
}

private const val LIGHTS = 4
private const val SWATCHES = 24
private const val SAME_HUE = 24f
private const val GREY = 0.14f
private const val DIM_STEPS = 24

/** Under the veil the lyrics lay over it, white on the brightest light is still past 4.5 to 1. */
private const val BRIGHTEST_LIGHT = 0.36f
private const val BRIGHTEST_GROUND = 0.02f
