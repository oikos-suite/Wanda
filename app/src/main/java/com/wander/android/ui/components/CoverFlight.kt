package com.wander.android.ui.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.util.lerp

/**
 * Where a menu's cover is as it flies from its row into the sheet's header, [p] of the way there:
 * [from] at 0, the header's slot [to] at 1, every edge moving straight between the two. With no
 * row to fly from — the menu opened from a ⋯, or the row has left the screen — it stays in the
 * slot. All in the menu window's pixels.
 */
internal fun flightBounds(from: Rect?, to: Rect, p: Float): Rect {
    if (from == null) return to
    return Rect(
        left = lerp(from.left, to.left, p),
        top = lerp(from.top, to.top, p),
        right = lerp(from.right, to.right, p),
        bottom = lerp(from.bottom, to.bottom, p)
    )
}

/**
 * Where the header's cover slot is drawn: [slot] is in the sheet's own pixels, the sheet laid out
 * at [panelTop], [panelWidth] by [panelHeight], then moved down by [offset] — rising, or dragged —
 * and shrunk to [scale] about the middle of its foot by a back swipe.
 */
internal fun slotOnStage(
    slot: Rect,
    panelTop: Float,
    panelWidth: Float,
    panelHeight: Float,
    offset: Float,
    scale: Float
): Rect {
    val top = panelTop + offset
    val pivotX = panelWidth / 2f
    val pivotY = top + panelHeight
    fun x(at: Float) = pivotX + (at - pivotX) * scale
    fun y(at: Float) = pivotY + (top + at - pivotY) * scale
    return Rect(x(slot.left), y(slot.top), x(slot.right), y(slot.bottom))
}

/**
 * How much of the row's own cover shows on the flying one, [p] of the way to the header: all of
 * it at the row, so the hand-over from the row is seamless whatever its shape, and none from
 * [FACE_FADE_END] on, where the header's own rounded square has taken over.
 */
internal fun faceAlpha(p: Float): Float = (1f - p / FACE_FADE_END).coerceIn(0f, 1f)

/** How far into the flight the row's own cover has given way to the header's. */
internal const val FACE_FADE_END = 0.35f
