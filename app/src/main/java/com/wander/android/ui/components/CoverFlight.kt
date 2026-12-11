package com.wander.android.ui.components

import androidx.compose.ui.geometry.Offset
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
 * Where [stage], a place in the menu window's pixels, falls in the sheet's own pixels: the sheet
 * is drawn moved down by [offset] — rising, or dragged — and shrunk to [scale] about [pivot], the
 * middle of its foot, by a back swipe. The cover flies inside the sheet, so it is placed through
 * the same move and shrink, and has to start from where the row is on screen.
 */
internal fun stageToPanel(stage: Rect, pivot: Offset, offset: Float, scale: Float): Rect {
    fun x(at: Float) = pivot.x + (at - pivot.x) / scale
    fun y(at: Float) = pivot.y + (at - offset - pivot.y) / scale
    return Rect(x(stage.left), y(stage.top), x(stage.right), y(stage.bottom))
}

/**
 * Where [slot], in the sheet's own pixels, will be once the sheet has risen the [away] pixels it
 * still has to go, drawn at [scale]. The cover flies straight there, as in the mockup, rather than
 * at the slot as it rises or falls with the sheet, which would swing it below its row and back.
 */
internal fun restingSlot(slot: Rect, away: Float, scale: Float): Rect = slot.translate(0f, -away / scale)

/**
 * How much of the row's own cover is left on the flying one, [p] of the way to the header: all of
 * it at the row, so leaving the row is seamless whatever its shape, and none from [FACE_FADE_END]
 * on. The header's rounded square fades in under it by as much as this falls, so the cover never
 * thins out on the way: the two are the same picture, and only the corners change.
 */
internal fun faceAlpha(p: Float): Float = (1f - p / FACE_FADE_END).coerceIn(0f, 1f)

/** How far into the flight the row's own cover has given way to the header's. */
internal const val FACE_FADE_END = 0.35f
