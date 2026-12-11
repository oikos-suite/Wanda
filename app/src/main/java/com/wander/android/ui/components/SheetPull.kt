package com.wander.android.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates

/**
 * Pulls a [LivingSheet] down by the finger's travel across the screen, and lets it go at the
 * finger's speed. The travel is measured on the stage, through the sheet's [coordinates], rather
 * than against the sheet itself: the sheet moves under the finger as it is pulled, and a travel
 * measured against it took back each step the sheet had just made, so it followed at half pace.
 */
internal suspend fun PointerInputScope.pullSheet(
    motion: LivingSheetMotion,
    coordinates: () -> LayoutCoordinates?,
    dismissVelocity: Float,
    onClosed: () -> Unit
) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val start = awaitVerticalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
        ?: return@awaitEachGesture
    var last = onStage(coordinates, start) ?: return@awaitEachGesture
    val tracker = VelocityTracker().apply { addPosition(start.uptimeMillis, Offset(0f, last)) }
    val lifted = verticalDrag(start.id) { change ->
        onStage(coordinates, change)?.let { y ->
            motion.dragBy(y - last)
            last = y
            tracker.addPosition(change.uptimeMillis, Offset(0f, y))
        }
        change.consume()
    }
    motion.release(if (lifted) tracker.calculateVelocity().y else 0f, dismissVelocity, onClosed)
}

/** Where [change] is on the stage, top to bottom, or null once the sheet has left it. */
private fun onStage(coordinates: () -> LayoutCoordinates?, change: PointerInputChange): Float? =
    coordinates()?.takeIf { it.isAttached }?.localToRoot(change.position)?.y
