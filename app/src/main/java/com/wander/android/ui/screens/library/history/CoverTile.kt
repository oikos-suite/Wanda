package com.wander.android.ui.screens.library.history

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.allowRgb565
import coil3.request.bitmapConfig
import coil3.toBitmap
import com.wander.android.data.model.YearLog
import com.wander.android.ui.theme.extractSeedColor
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** A cover small enough to have a year of them: the picture for a month's squares, its colour for a year's dots. */
@Stable
internal class CoverTile(image: ImageBitmap, val tint: Color) {
    val size: Int = minOf(image.width, image.height)
    val brush = ShaderBrush(ImageShader(image))
}

/**
 * The covers of [log]'s days as they come in, those of [month] first and a few at a time: a year
 * can hold a couple of hundred, and most are already on the phone from being shown elsewhere. Only
 * one year's are kept.
 */
@Composable
internal fun rememberCoverTiles(log: YearLog?, month: YearMonth): Map<String, CoverTile> {
    val context = LocalContext.current
    val tiles = remember { mutableStateMapOf<String, CoverTile>() }
    LaunchedEffect(log) {
        val days = log?.days ?: return@LaunchedEffect
        val wanted = days.entries
            .sortedBy { (day, _) -> if (YearMonth.from(day) == month) 0 else 1 }
            .mapNotNull { it.value.artworkUrl }
            .distinct()
        tiles.keys.retainAll(wanted.toSet())
        val lanes = Semaphore(LANES)
        for (url in wanted - tiles.keys) {
            launch {
                lanes.withPermit {
                    val request = ImageRequest.Builder(context)
                        .data(url)
                        .size(TILE_PX)
                        // Palette and shaders both read the pixels.
                        .allowHardware(false)
                        .allowRgb565(false)
                        .bitmapConfig(Bitmap.Config.ARGB_8888)
                        .build()
                    val result = SingletonImageLoader.get(context).execute(request)
                    if (result is SuccessResult) {
                        val bitmap = result.image.toBitmap()
                        val tint = withContext(Dispatchers.Default) { extractSeedColor(bitmap) }
                        if (tint != null) tiles[url] = CoverTile(bitmap.asImageBitmap(), tint)
                    }
                }
            }
        }
    }
    return tiles
}

private const val TILE_PX = 128
private const val LANES = 4
