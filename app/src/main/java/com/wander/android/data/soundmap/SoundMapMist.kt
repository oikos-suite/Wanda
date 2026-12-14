package com.wander.android.data.soundmap

import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The sound map drawn as a coloured mist rather than a dot per song: every song spreads its key's
 * colour around its place, and where songs gather the mist thickens. Colours meeting blend, so the
 * map reads as regions (bright and fast here, calm and minor there) more than as single songs.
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
                val alpha = MAX_ALPHA * (1 - exp(-w / even.coerceAtLeast(MIN_EVEN)))
                argb(alpha, red[cell] / w, green[cell] / w, blue[cell] / w)
            }
        }
    }

    private fun argb(alpha: Float, red: Float, green: Float, blue: Float): Int =
        (alpha * BYTE_F).roundToInt() shl ALPHA_SHIFT or
            ((red * BYTE_F).roundToInt() shl RED_SHIFT) or
            ((green * BYTE_F).roundToInt() shl GREEN_SHIFT) or
            (blue * BYTE_F).roundToInt()

    /** A song's colour is cut off past three spreads, where it is under 1% of its strength. */
    private const val REACH_SIGMAS = 3f
    private const val HALF = 0.5f
    private const val MAX_ALPHA = 0.9f
    private const val MIN_EVEN = 0.05f
    private const val BYTE = 0xFF
    private const val BYTE_F = 255f
    private const val ALPHA_SHIFT = 24
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
}
