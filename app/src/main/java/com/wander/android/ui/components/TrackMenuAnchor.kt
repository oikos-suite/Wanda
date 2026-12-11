package com.wander.android.ui.components

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect

/**
 * Hands a long-pressed row's cover to its menu — a track's, an album's or a playlist's — so the
 * cover can fly from that very row into the sheet's header ([LivingSheet]) and back.
 *
 * The row reports itself just before it asks for the menu, and the menu claims the report by the
 * row's key as it opens. A report nobody claims at once is stale — a long press that opened some
 * other menu, or none — and is dropped, so a menu opened later from somewhere else never flies a
 * cover from a row that is no longer under the finger. Provided once by the shell; without it, the
 * menu opens with its cover already in place.
 */
@Stable
internal class TrackMenuAnchor {
    private var pressed: PressedRow? = null
    private var away: Away? by mutableStateOf(null)

    fun press(row: PressedRow) {
        pressed = row
    }

    /** The row just long-pressed under [key], if there is one, handed over once. */
    fun claim(key: String, now: Long = SystemClock.uptimeMillis()): PressedRow? {
        val row = pressed?.takeIf { it.key == key && now - it.at <= CLAIM_WINDOW_MS }
        pressed = null
        return row
    }

    /**
     * Takes the cover of the row [token] names out of its row while it is away in the menu, with
     * [hidden] saying how much of it to leave out from frame to frame: all of it while it is away,
     * less and less as it flies back in, so the row's own cover is there by the time it lands.
     */
    fun hide(token: Any, hidden: () -> Float) {
        away = Away(token, hidden)
    }

    /** Puts the cover of the row [token] names back in its row. */
    fun show(token: Any) {
        if (away?.token === token) away = null
    }

    /** How much of the cover of the row [token] names to leave out, from 0 (all of it drawn) to 1. */
    fun hidden(token: Any): Float = away?.takeIf { it.token === token }?.hidden?.invoke()?.coerceIn(0f, 1f) ?: 0f

    private class Away(val token: Any, val hidden: () -> Float)
}

/**
 * One long press: which row, under which key and when, where its cover is and what it looks like.
 *
 * [cover] says where the cover is on screen, in pixels, whenever asked — as the row springs back
 * from the press, and again when the menu closes — and null once the row has left the screen, so
 * there is no row to fly back to. [face] draws the cover as the row shows it at rest, in the row's
 * own shape, for the flight to leave from and land on.
 */
@Immutable
internal class PressedRow(
    val token: Any,
    val key: String,
    val at: Long,
    val cover: () -> Rect?,
    val face: @Composable () -> Unit
)

internal val LocalTrackMenuAnchor = staticCompositionLocalOf<TrackMenuAnchor?> { null }

/** A long press opens its menu at once; a report older than this was for some other menu. */
private const val CLAIM_WINDOW_MS = 1_000L
