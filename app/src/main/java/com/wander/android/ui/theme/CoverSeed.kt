package com.wander.android.ui.theme

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlin.math.min
import kotlin.math.pow

/**
 * The colour [bitmap] is mostly made of, for the app and the player's page to take: see
 * [leadingColor]. Returns null if the palette is empty.
 *
 * Safely converts [Config#HARDWARE] bitmaps to software bitmaps to avoid crashes on Android 8+.
 */
fun extractSeedColor(bitmap: Bitmap): Color? {
    val isHardware = bitmap.config == Bitmap.Config.HARDWARE
    val readable = if (isHardware) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
    val palette = readable?.let(::paletteOf)
    if (isHardware) readable?.recycle()
    return palette?.swatches?.map { Tint(Color(it.rgb), it.population.toFloat()) }?.let(::leadingColor)
}

private fun paletteOf(bitmap: Bitmap): Palette? = try {
    Palette.from(bitmap)
        .maximumColorCount(SWATCHES)
        // The black and the white of a cover count too: on a black one, a red speck is only that.
        .clearFilters()
        .generate()
} catch (_: IllegalStateException) {
    // The bitmap was recycled under us: Coil's memory cache can let go of it at any time.
    // A missing seed colour just keeps the default theme.
    null
} catch (_: IllegalArgumentException) {
    // An empty or zero-sized bitmap, which Palette cannot sample.
    null
}

/**
 * The colour that leads among [tints]. The hues vote by the room they take, so that a small vivid
 * mark, a logo in a corner, does not colour everything; the most telling tint of the winner speaks
 * for it. A cover with next to no colour in it is led by the grey there is most of.
 */
internal fun leadingColor(tints: List<Tint>): Color? {
    val colored = tints.filter { it.chroma > HARDLY_COLOR }
    val vivid = colored.filter { it.chroma >= CLEARLY_COLOR }.room()
    if (vivid < tints.room() * LEAST_COLOR) return tints.maxByOrNull { it.amount }?.color
    val families = colored.map { lead -> colored.filter { it.hueApartFrom(lead) < SAME_HUE } }
    // Past a point more vivid is not more colour: a hot pink would outvote twice as much purple.
    val winner = families.maxByOrNull { family ->
        family.sumOf { (it.amount * min(it.chroma, VIVID_ENOUGH)).toDouble() }
    }
    return winner?.maxByOrNull { it.chroma * it.amount.pow(ROOM_COUNTS) }?.color
}

private fun List<Tint>.room(): Double = sumOf { it.amount.toDouble() }

private const val SWATCHES = 16
private const val HARDLY_COLOR = 0.06f
private const val CLEARLY_COLOR = 0.15f

/** Of the whole cover. */
private const val LEAST_COLOR = 0.02
private const val VIVID_ENOUGH = 0.35f

/** In degrees round the wheel. */
private const val SAME_HUE = 24f
private const val ROOM_COUNTS = 0.25f
