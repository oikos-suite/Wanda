package com.wander.android.ui.theme

import android.graphics.Bitmap
import android.graphics.Color
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val softCovers = LruCache<String, ImageBitmap>(12)

/**
 * The cover at [url] out of focus: what a cover's foot melts into. Blurred once, on a copy a few
 * dozen pixels wide that is then only stretched, so it costs no more to draw than any small
 * picture, and works on every Android. Null until it is made, and where there is no cover.
 */
@Composable
internal fun rememberSoftCover(url: String?): ImageBitmap? {
    val context = LocalContext.current
    val cover by produceState(initialValue = url?.let { softCovers[it] }, url) {
        value = url?.takeIf { it.isNotBlank() }?.let { key ->
            softCovers[key] ?: loadSmallCover(context, key)?.let { small ->
                withContext(Dispatchers.Default) { soften(small) }.also { softCovers.put(key, it) }
            }
        }
    }
    return cover
}

private fun soften(cover: Bitmap): ImageBitmap {
    val small = cover.scale(SIDE, SIDE)
    val pixels = IntArray(SIDE * SIDE)
    small.getPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE)
    repeat(PASSES) { blurAcross(pixels, step = 1, line = SIDE) }
    repeat(PASSES) { blurAcross(pixels, step = SIDE, line = 1) }
    return Bitmap.createBitmap(pixels, SIDE, SIDE, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** Averages every pixel with its neighbours along one way: [step] to the next one, [line] to the next row. */
private fun blurAcross(pixels: IntArray, step: Int, line: Int) {
    val row = IntArray(SIDE)
    for (r in 0 until SIDE) {
        for (i in 0 until SIDE) row[i] = pixels[r * line + i * step]
        for (i in 0 until SIDE) pixels[r * line + i * step] = averageAround(row, i)
    }
}

private fun averageAround(row: IntArray, at: Int): Int {
    var red = 0
    var green = 0
    var blue = 0
    for (i in at - REACH..at + REACH) {
        val pixel = row[i.coerceIn(0, SIDE - 1)]
        red += Color.red(pixel)
        green += Color.green(pixel)
        blue += Color.blue(pixel)
    }
    val count = REACH * 2 + 1
    return Color.rgb(red / count, green / count, blue / count)
}

/** Pixels across, how far each one looks round it, and how many times over. */
private const val SIDE = 40
private const val REACH = 2
private const val PASSES = 2
