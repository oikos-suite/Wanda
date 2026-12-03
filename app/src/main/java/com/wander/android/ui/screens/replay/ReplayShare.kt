package com.wander.android.ui.screens.replay

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.wander.android.R
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Sharing one card of the story as a picture.
//
// The card is recorded into a `GraphicsLayer` as it draws, so sharing is a snapshot of what is on
// screen, held still (see `ReplayStill`), without laying the card out a second time off-screen.
// The file lives in the cache, is overwritten by the next share, and leaves the app only through a
// read grant on the one URI handed to the share sheet.

/**
 * Draws as normal, and records the card into [layer] on the frames [recording] asks for.
 *
 * Only then: recording the whole card on every frame, spinning covers and all, cost every frame
 * of the story a second pass for a picture that is taken once in a while, if ever.
 */
internal fun Modifier.replayCapture(layer: GraphicsLayer, recording: () -> Boolean): Modifier = drawWithContent {
    if (recording()) {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    } else {
        drawContent()
    }
}

/**
 * How the picture is finished around the card: the story's flat colour behind it, which belongs to
 * the scaffold and not the card, and [footer] along the bottom.
 *
 * The footer exists only in the picture. It used to be drawn into the recorded card, which was
 * also what the screen showed, so it sat at the bottom of every card on screen too, under the
 * song playing.
 */
internal class ReplayPosterLook(val background: Color, val footer: TextLayoutResult, val density: Density)

/**
 * Writes the captured card to a PNG and opens the system share sheet on it. False when the image
 * could not be written, for the caller to tell the user.
 */
internal suspend fun shareReplayCard(
    context: Context,
    still: ReplayStill,
    layer: GraphicsLayer,
    look: ReplayPosterLook
): Boolean {
    // A software copy: the layer's bitmap is hardware-backed, which neither PNG encoding nor a
    // software canvas takes.
    val card = still.capture { layer.toImageBitmap() }.asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
    val bitmap = poster(card.asImageBitmap(), look).asAndroidBitmap()
    card.recycle()
    val file = try {
        withContext(Dispatchers.IO) { writePng(context, bitmap) }
    } catch (cause: IOException) {
        return false
    } finally {
        bitmap.recycle()
    }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}$SHARE_AUTHORITY_SUFFIX", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = PNG_MIME
        putExtra(Intent.EXTRA_STREAM, uri)
        // ClipData as well as the extra, so the grant reaches the share sheet's own preview.
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(send, context.getString(R.string.replay_share_chooser))
    )
    return true
}

/** [card] over the flat colour, with the footer along the bottom. */
private fun poster(card: ImageBitmap, look: ReplayPosterLook): ImageBitmap {
    val out = ImageBitmap(card.width, card.height)
    val size = Size(card.width.toFloat(), card.height.toFloat())
    CanvasDrawScope().draw(look.density, LayoutDirection.Ltr, Canvas(out), size) {
        drawRect(look.background)
        drawImage(card)
        drawText(
            textLayoutResult = look.footer,
            topLeft = Offset(
                x = (size.width - look.footer.size.width) / 2f,
                y = size.height - look.footer.size.height - FooterBottom.toPx()
            )
        )
    }
    return out
}

private fun writePng(context: Context, bitmap: Bitmap): File {
    val dir = File(context.cacheDir, SHARE_DIR)
    if (!dir.isDirectory && !dir.mkdirs()) throw IOException("Could not create ${dir.name}")
    val file = File(dir, SHARE_FILE)
    file.outputStream().use { out ->
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, out)) {
            throw IOException("PNG encoding failed")
        }
    }
    return file
}

/** Clear of the gesture bar, which the picture includes but has nothing drawn in. */
private val FooterBottom = 40.dp
internal const val FOOTER_ALPHA = 0.74f

/** Must match the `<provider>` authority and `res/xml/replay_share_paths.xml`. */
private const val SHARE_AUTHORITY_SUFFIX = ".replayshare"
private const val SHARE_DIR = "replay"
private const val SHARE_FILE = "replay-card.png"
private const val PNG_MIME = "image/png"

/** Ignored by PNG, which is lossless; required by the API. */
private const val PNG_QUALITY = 100
