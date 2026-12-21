package com.wander.android.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.Uri
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.Options
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.delay

/**
 * Covers for the films, which have no network: the app's own image loader, with every
 * `shot://cover/<id>` drawn here as a gradient in that track's colours. With colour in the covers,
 * a film shows what a phone does — the cover flying into the menu, and the menu's glow taken from
 * it. Each cover is drawn on the thread that asks for it, so it is in by the next frame.
 */
@OptIn(DelicateCoilApi::class)
internal fun installShotCovers(context: Context) {
    SingletonImageLoader.setUnsafe(
        ImageLoader.Builder(context)
            .components { add(ShotCoverFetcher.Factory) }
            .coroutineContext(EmptyCoroutineContext)
            .build()
    )
}

/** Puts the app's image loader back, for whatever runs after a film. */
@OptIn(DelicateCoilApi::class)
internal fun forgetShotCovers() = SingletonImageLoader.reset()

/** The cover of the film track with [id]. */
internal fun shotCover(id: String) = "$SCHEME://cover/$id"

/** The same cover, as if it came over the network: a moment late, and marked as downloaded. */
internal fun shotNetworkCover(id: String) = "$SCHEME://$NETWORK/$id"

private class ShotCoverFetcher(private val colors: IntArray, private val late: Boolean) : Fetcher {
    override suspend fun fetch(): FetchResult {
        if (late) delay(NETWORK_MS)
        val bitmap = Bitmap.createBitmap(COVER_PX, COVER_PX, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply {
            shader = LinearGradient(0f, 0f, COVER_PX.toFloat(), COVER_PX.toFloat(), colors, null, Shader.TileMode.CLAMP)
        }
        Canvas(bitmap).drawPaint(paint)
        val source = if (late) DataSource.NETWORK else DataSource.MEMORY
        return ImageFetchResult(bitmap.asImage(), isSampled = false, dataSource = source)
    }

    object Factory : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (data.scheme != SCHEME) return null
            val id = data.path.orEmpty().substringAfterLast('/')
            val colors = checkNotNull(CoverColors[id]) { "No film cover for track $id" }
            return ShotCoverFetcher(colors.map { it.toInt() }.toIntArray(), late = data.authority == NETWORK)
        }
    }
}

private const val SCHEME = "shot"
private const val NETWORK = "network"
private const val NETWORK_MS = 400L
private const val COVER_PX = 256

/** Each film track's cover: three stops from its light corner to its dark one. */
private val CoverColors = mapOf(
    "1" to longArrayOf(0xFFC4BFFF, 0xFF6D5DF6, 0xFF1B0A6B),
    "2" to longArrayOf(0xFFFFB36B, 0xFFE8577D, 0xFF3B1035),
    "3" to longArrayOf(0xFFF43F5E, 0xFF7C1D3A, 0xFF1A0710),
    "4" to longArrayOf(0xFF66D9D9, 0xFF0B5D7A, 0xFF0B1A2E),
    "5" to longArrayOf(0xFFD1FAE5, 0xFF10B981, 0xFF06281C),
    "6" to longArrayOf(0xFFFFE08A, 0xFFF59E0B, 0xFF4A2A05),
    "7" to longArrayOf(0xFFF9A8D4, 0xFFDB2777, 0xFF3B0A24),
    "8" to longArrayOf(0xFF93C5FD, 0xFF2563EB, 0xFF0B1A3E),
    "9" to longArrayOf(0xFFFDBA74, 0xFFEA580C, 0xFF431407)
)
