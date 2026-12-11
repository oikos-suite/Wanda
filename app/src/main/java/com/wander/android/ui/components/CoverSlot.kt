package com.wander.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.dp

/**
 * Where a [LivingSheet]'s header keeps the place its cover lands in. The header lays out an empty
 * slot ([coverSlot]) and the sheet draws the cover there itself, over everything, so the same
 * cover can arrive from its row and leave again.
 */
@Stable
internal class CoverSlot {
    internal var body: LayoutCoordinates? = null
    internal var slot: LayoutCoordinates? = null

    /** The slot in the sheet's own pixels, once both are laid out; null before. */
    fun inBody(): Rect? {
        val sheet = body?.takeIf { it.isAttached }
        val place = slot?.takeIf { it.isAttached }
        return if (sheet != null && place != null) sheet.localBoundingBoxOf(place, clipBounds = false) else null
    }
}

/** The slot of the [LivingSheet] this is drawn in; null in any other sheet, which draws its own cover. */
internal val LocalCoverSlot = staticCompositionLocalOf<CoverSlot?> { null }

/** Marks this as the place the sheet's cover lands in. */
internal fun Modifier.coverSlot(slot: CoverSlot): Modifier = onPlaced { slot.slot = it }

/**
 * The cover in flight, laid out at whatever size it has reached: the header's rounded square, with
 * the row's own cover ([PressedRow.face]) over it near the row. Both are the same picture, so the
 * header's fades in under the row's, and only the corners change as the row's then drops away.
 * Gone once a carry has taken the cover for a bridge.
 */
@Composable
internal fun FlyingCover(motion: LivingSheetMotion, pressed: PressedRow?, artworkUrl: String?) {
    if (motion.handedOff) return
    Box(modifier = Modifier.fillMaxSize()) {
        Artwork(
            url = artworkUrl,
            contentDescription = null,
            sizeDp = CoverSlotSize,
            shape = MaterialShapes.Square.toShape(),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (pressed == null) 1f else 1f - faceAlpha(motion.flight.value) }
        )
        if (pressed != null) {
            Box(
                propagateMinConstraints = true,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (faceAlpha(motion.flight.value) > 0f) 1f else 0f }
            ) { pressed.face() }
        }
    }
}

/** The header's cover: the size it lands at in the sheet. */
internal val CoverSlotSize = 76.dp
