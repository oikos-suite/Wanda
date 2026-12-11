package com.wander.android.ui.components

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wander.android.R
import com.wander.android.ui.theme.rememberCoverSeedColor
import kotlin.math.roundToInt

/**
 * A long-press menu as one living sheet: the screen behind blurs under a scrim, the sheet rises
 * from the bottom, and the cover flies from the row that was pressed ([pressed]) into the header's
 * slot, tinting the sheet's top with its own colour. On the way out the sheet falls and the cover
 * flies back into its row. Opened from a ⋯ instead, with no row, the cover rises with the sheet.
 *
 * The sheet is drawn here, in its own window over the whole screen, rather than as a platform
 * bottom sheet: that clips whatever it draws to itself, and the cover has to cross the screen.
 * It still closes the ways a sheet does — a tap outside, a pull down, back — and [content] gets
 * the same closing to call from its actions, so every way out flies the cover home.
 *
 * [handedOff] turns true when a carry on Home has taken the cover away under the finger for a
 * bridge: the sheet then falls at once, and leaves the cover to the carry.
 */
@Composable
internal fun LivingSheet(
    pressed: PressedRow?,
    artworkUrl: String?,
    onDismissRequest: () -> Unit,
    handedOff: Boolean = false,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit
) {
    val anchor = LocalTrackMenuAnchor.current
    val motion = rememberLivingSheetMotion(anchor, pressed)
    val slot = remember { CoverSlot() }
    val origin = remember { StageOrigin() }
    val dismiss = { motion.close(onDismissRequest) }
    LaunchedEffect(motion) { motion.open(laidOut = { origin.at != null }) }
    LaunchedEffect(handedOff) { if (handedOff) motion.handOff(onDismissRequest) }
    // However the sheet goes — even torn out of composition by its caller — the row gets its cover back.
    DisposableEffect(motion) { onDispose { pressed?.let { anchor?.show(it.token) } } }

    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false
        )
    ) {
        BareWindow()
        BackdropBlurSource { motion.shown.value.coerceIn(0f, 1f) }
        SheetBackHandler(motion, onDismissRequest)
        val scrim = MaterialTheme.colorScheme.scrim
        Box(modifier = Modifier.fillMaxSize().stageOrigin(origin, LocalView.current)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(scrim, alpha = SCRIM_ALPHA * motion.shown.value.coerceIn(0f, 1f)) }
                    .pointerInput(Unit) { detectTapGestures { dismiss() } }
            )
            SheetLayer(motion, slot, origin, pressed, artworkUrl) {
                SheetBody(motion, slot, artworkUrl, onDismissRequest) { content(dismiss) }
            }
        }
    }
}

/**
 * The sheet at the bottom of the stage and the flying cover over it, both moved by the sheet's
 * rise, pull and back swipe as one. The cover is placed in the sheet's own pixels, through
 * [stageToPanel], so that on screen it leaves exactly from the row and lands exactly in the slot.
 */
@Composable
private fun SheetLayer(
    motion: LivingSheetMotion,
    slot: CoverSlot,
    origin: StageOrigin,
    pressed: PressedRow?,
    artworkUrl: String?,
    body: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val topRoom = WindowInsets.statusBars.getTop(density) + with(density) { TopGap.roundToPx() }
    Layout(
        contents = listOf(body, { FlyingCover(motion, pressed, artworkUrl) }),
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = motion.offset()
                val scale = motion.scale()
                scaleX = scale
                scaleY = scale
                transformOrigin = SheetFoot
            }
    ) { (sheet, cover), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val panel = sheet.first().measure(
            Constraints(minWidth = width, maxWidth = width, maxHeight = (height - topRoom).coerceAtLeast(0))
        )
        motion.height = panel.height.toFloat()
        val top = height - panel.height
        val pivot = Offset(width / 2f, height.toFloat())
        val offset = motion.offset(panel.height.toFloat())
        val scale = motion.scale()
        val from = origin.at?.let { at -> pressed?.cover?.invoke()?.translate(-at) }
            ?.let { stageToPanel(it, pivot, offset, scale) }
        val slotted = slot.inBody()?.translate(0f, top.toFloat())
        // In flight, the cover aims where the slot rests; without a row, it rides in the slot.
        val to = if (from == null) slotted else slotted?.let { restingSlot(it, offset - motion.drag, scale) }
        val at = to?.let { flightBounds(from, it, motion.flight.value) } ?: from
        val flying = at?.let {
            cover.firstOrNull()?.measure(
                Constraints.fixed(it.width.roundToInt().coerceAtLeast(1), it.height.roundToInt().coerceAtLeast(1))
            )
        }
        layout(width, height) {
            panel.place(0, top)
            if (at != null) flying?.place(at.left.roundToInt(), at.top.roundToInt())
        }
    }
}

/** The sheet itself: its surface and glow, the handle, then [content] — pulled down to close. */
@Composable
private fun SheetBody(
    motion: LivingSheetMotion,
    slot: CoverSlot,
    artworkUrl: String?,
    onClosed: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val dismissVelocity = with(LocalDensity.current) { DismissVelocity.toPx() }
    val nested = remember(motion) { motion.nestedScroll(dismissVelocity, onClosed) }
    val seed = rememberCoverSeedColor(artworkUrl)
    val container = MaterialTheme.colorScheme.surfaceContainerLow
    val handle = MaterialTheme.colorScheme.onSurfaceVariant
    val close = stringResource(R.string.action_close)
    val shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner)
    Column(
        modifier = Modifier
            .onPlaced { slot.body = it }
            .fillMaxWidth()
            .drawBehind {
                // Reaching on below its foot, so the sheet's little give at the top of its rise
                // never shows a gap under it.
                val reach = size.copy(height = size.height + Overhang.toPx())
                val outline = shape.createOutline(reach, layoutDirection, this)
                drawOutline(outline, container)
                seed?.let { drawOutline(outline, CoverGlow(it.copy(alpha = it.alpha * GLOW_ALPHA))) }
            }
            .draggable(
                state = rememberDraggableState { motion.dragBy(it) },
                orientation = Orientation.Vertical,
                onDragStopped = { velocity -> motion.release(velocity, dismissVelocity, onClosed) }
            )
            .nestedScroll(nested)
            // The handle is drawn for fingers; screen readers close the sheet through this.
            .semantics {
                dismiss(close) {
                    motion.close(onClosed)
                    true
                }
            }
            .padding(top = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 32.dp, height = 4.dp)
                .drawBehind {
                    drawRoundRect(handle, alpha = HANDLE_ALPHA, cornerRadius = CornerRadius(size.height / 2f))
                }
        )
        Spacer(Modifier.height(SectionGap))
        CompositionLocalProvider(LocalCoverSlot provides slot) { content() }
    }
}

private val SheetCorner = 28.dp
private val SectionGap = 14.dp
private val TopGap = 12.dp
private val Overhang = 96.dp

/** A pull faster than this, downward, closes the sheet however short it was. */
private val DismissVelocity = 600.dp

/** The middle of the sheet's foot, which a back swipe shrinks it toward. */
private val SheetFoot = TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = 1f)

private const val SCRIM_ALPHA = 0.45f
private const val HANDLE_ALPHA = 0.5f
