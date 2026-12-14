package com.wander.android.data.soundmap

import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The sound map drawn as a coloured fog rather than a dot per song, in broad fields of colour that
 * melt into one another: every song spreads its key's colour far around its place, colours meeting
 * blend, and the blend is brought back to full colour so the fields stay vivid rather than going
 * grey. Where songs gather the fog is brighter and thicker. The map reads as regions (this corner
 * warm, that one blue) more than as single songs.
 *
 * Computed on a coarse grid of [Grid.columns] by [Grid.rows] cells, which the screen draws stretched
 * and smoothed: a mist needs no more detail, and a library of thousands of songs stays quick.
 */
internal object SoundMapMist {

    /** The grid, and where the map's 0..1 square sits in it: [insetX] and [insetY] of each side, 0..1. */
    data class Grid(val columns: Int, val rows: Int, val insetX: Float, val insetY: Float)

    /**
     * One ARGB pixel per cell, row by row from the top. [colors] holds each point's colour as ARGB;
     * [spread] is how far a song's colour reaches, in cells (one standard deviation).
     */
    fun pixels(points: List<SoundMapPoint>, colors: IntArray, grid: Grid, spread: Float): IntArray {
        val cells = grid.columns * grid.rows
        val weight = FloatArray(cells)
        val red = FloatArray(cells)
        val green = FloatArray(cells)
        val blue = FloatArray(cells)
        val reach = ceil(spread * REACH_SIGMAS).toInt()
        val falloff = 1f / (2 * spread * spread)
        points.forEachIndexed { index, point ->
            val cx = (grid.insetX + point.x * (1 - 2 * grid.insetX)) * grid.columns
            val cy = (grid.insetY + (1 - point.y) * (1 - 2 * grid.insetY)) * grid.rows
            val color = colors[index]
            val r = (color shr RED_SHIFT and BYTE) / BYTE_F
            val g = (color shr GREEN_SHIFT and BYTE) / BYTE_F
            val b = (color and BYTE) / BYTE_F
            for (row in max(0, (cy - reach).toInt())..min(grid.rows - 1, (cy + reach).toInt())) {
                val dy = row + HALF - cy
                for (column in max(0, (cx - reach).toInt())..min(grid.columns - 1, (cx + reach).toInt())) {
                    val dx = column + HALF - cx
                    val w = exp(-(dx * dx + dy * dy) * falloff)
                    val cell = row * grid.columns + column
                    weight[cell] += w
                    red[cell] += w * r
                    green[cell] += w * g
                    blue[cell] += w * b
                }
            }
        }
        // Measured against an even spread of the same songs, so a small library and a large one
        // both show where they gather rather than one solid fog.
        val even = points.size * 2 * Math.PI.toFloat() * spread * spread / cells
        return IntArray(cells) { cell ->
            val w = weight[cell]
            if (w <= 0f) {
                0
            } else {
                val thick = 1 - exp(-w / even.coerceAtLeast(MIN_EVEN))
                vivid(red[cell] / w, green[cell] / w, blue[cell] / w, thick)
            }
        }
    }

    /**
     * The blended colour at full strength: its hue kept, its saturation raised (a blend of many
     * colours is greyer than any of them), and its brightness and opacity rising with [thick].
     */
    private fun vivid(red: Float, green: Float, blue: Float, thick: Float): Int {
        val max = maxOf(red, green, blue)
        val min = minOf(red, green, blue)
        val saturation = if (max > 0f) (max - min) / max else 0f
        val boosted = (saturation * SATURATION_BOOST).coerceAtMost(MAX_SATURATION)
        val value = MIN_VALUE + (1 - MIN_VALUE) * thick * VALUE_RANGE

        // Each channel keeps its place between the colour's lowest and highest, which is its hue.
        fun channel(c: Float): Float {
            val share = if (max > min) (c - min) / (max - min) else 1f
            return value * (1 - boosted * (1 - share))
        }
        return argb(MIN_ALPHA + (MAX_ALPHA - MIN_ALPHA) * thick, channel(red), channel(green), channel(blue))
    }

    private fun argb(alpha: Float, red: Float, green: Float, blue: Float): Int =
        (alpha * BYTE_F).roundToInt() shl ALPHA_SHIFT or
            ((red * BYTE_F).roundToInt() shl RED_SHIFT) or
            ((green * BYTE_F).roundToInt() shl GREEN_SHIFT) or
            (blue * BYTE_F).roundToInt()

    /** A song's colour is cut off past three spreads, where it is under 1% of its strength. */
    private const val REACH_SIGMAS = 3f
    private const val HALF = 0.5f
    private const val MIN_ALPHA = 0.62f
    private const val MAX_ALPHA = 0.95f
    private const val SATURATION_BOOST = 1.7f
    private const val MAX_SATURATION = 0.8f
    private const val MIN_VALUE = 0.6f
    private const val VALUE_RANGE = 0.85f
    private const val MIN_EVEN = 0.05f
    private const val BYTE = 0xFF
    private const val BYTE_F = 255f
    private const val ALPHA_SHIFT = 24
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
}
