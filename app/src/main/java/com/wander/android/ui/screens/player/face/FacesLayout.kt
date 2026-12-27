package com.wander.android.ui.screens.player.face

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.wander.android.ui.screens.player.lens.SeekLens
import kotlin.math.roundToInt

/** The parts of the player, each drawn where [FacesLayout] puts it. */
internal class FaceSlots(
    /** The whole cover's place, at the top. */
    val cover: @Composable () -> Unit,
    /** Over the cover: the buttons at its top, the song's name at its foot, the line being sung. */
    val topBar: @Composable () -> Unit,
    val title: @Composable () -> Unit,
    val sungLine: @Composable () -> Unit,
    /** The song's name beside the cover once that is in the corner. */
    val header: @Composable () -> Unit,
    val queue: @Composable () -> Unit,
    val lyrics: @Composable () -> Unit,
    /** The lens's readout, over everything but the controls. */
    val readout: @Composable () -> Unit,
    /** The seek bar, the transport and the way to each face: the same in all three, and never moved. */
    val controls: @Composable () -> Unit
)

/**
 * The player's one layout. The controls take the height they need at the foot; the cover, its title
 * and the line being sung share the rest, and the queue or the lyrics take that same room instead.
 *
 * Measured rather than proportioned: a fixed share would leave a gap over the controls on a tall
 * phone or bury the title on a short one. A phone too short for a cover worth its name gives up the
 * sung line first. On its side it has no height to share: the cover, the queue and the lyrics take
 * the left half, the title and the controls the right one.
 */
@Composable
internal fun FacesLayout(
    faces: PlayerFaces,
    lens: SeekLens,
    immersive: Boolean,
    /** How much of it all there is while the player opens over the docked strip; read as it draws. */
    shown: () -> Float,
    slots: FaceSlots,
    modifier: Modifier = Modifier
) {
    val insets = WindowInsets.safeDrawing
    Layout(
        contents = listOf(
            slots.cover,
            { if (!faces.isWhole) slots.topBar() },
            { if (!faces.isWhole) slots.title() },
            { if (!faces.isWhole) slots.sungLine() },
            { if (faces.isOut) slots.header() },
            { if (faces.isQueueShown) slots.queue() },
            { if (faces.isLyricsShown) slots.lyrics() },
            { if (lens.isShown) slots.readout() },
            slots.controls
        ),
        modifier = modifier.fillMaxSize(),
        measurePolicy = remember(faces, lens, immersive, insets, shown) {
            FacesPolicy(faces, lens, immersive, shown, insets)
        }
    )
}

/** How a [width] by [height] player is shared: on its side, the faces on the left and the controls on the right. */
private class Halves(width: Int, private val height: Int) {
    val isSideways = width > height
    val controlsAt = if (isSideways) width / 2 else 0
    val faceWidth = if (isSideways) controlsAt else width

    /** Where a face ends: over the title or the controls, at [over], unless those are beside it. */
    fun faceFoot(over: Int) = if (isSideways) height else over
}

private class FacesPolicy(
    private val faces: PlayerFaces,
    private val lens: SeekLens,
    private val immersive: Boolean,
    private val shown: () -> Float,
    private val insets: WindowInsets
) : MultiContentMeasurePolicy {
    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        fun part(index: Int, box: Constraints): Placeable? = measurables[index].firstOrNull()?.measure(box)
        val halves = Halves(width, height)
        val side = halves.controlsAt
        val overCover = Constraints(minWidth = halves.faceWidth, maxWidth = halves.faceWidth, maxHeight = height)
        val beside = Constraints(minWidth = width - side, maxWidth = width - side, maxHeight = height)

        val controls = part(CONTROLS, beside)
        val controlsTop = height - (controls?.height ?: 0)
        val title = part(TITLE, beside)
        val sung = part(SUNG, beside)
        val titleHeight = title?.height ?: 0
        // Right over the controls whether or not a line is sung: what is left over is all the cover's.
        val words = controlsTop - WordsOverControls.roundToPx()
        val withLine = words - (sung?.height ?: 0) - titleHeight
        val hasLine = sung != null && withLine >= if (halves.isSideways) UnderTopBar.toPx() else width * LEAST_COVER
        val titleTop = if (hasLine) withLine else words - titleHeight
        val coverFoot = titleTop.coerceIn(0, (width * TALLEST_COVER).roundToInt())

        val headerTop = insets.getTop(this) + CornerCoverTop.roundToPx()
        val paneTop = headerTop + (CornerCoverSize + PaneUnderHeader).roundToPx()
        val paneFoot = halves.faceFoot(controlsTop - PaneOverControls.roundToPx())
        val pane = Constraints.fixed(halves.faceWidth, (paneFoot - paneTop).coerceAtLeast(0))
        val screen = Constraints.fixed(width, height)

        // The cover stays where the whole cover goes while it is away, so that it knows the way back.
        val whole = if (immersive) screen else Constraints.fixed(halves.faceWidth, halves.faceFoot(coverFoot))
        val cover = part(COVER, whole)
        val topBar = part(TOP_BAR, overCover)
        val header = part(HEADER, Constraints.fixed(halves.faceWidth, CornerCoverSize.roundToPx()))
        val queue = part(QUEUE, pane)
        val lyrics = part(LYRICS, pane)
        val readout = part(READOUT, screen)

        return layout(width, height) {
            cover?.place(0, 0)
            topBar?.placeWithLayer(0, 0) { alpha = shown() * faces.coverFaceAlpha * clearOfLens() }
            title?.placeWithLayer(side, titleTop) { leaveUpwards() }
            if (hasLine) sung.placeWithLayer(side, words - sung.height) { leaveUpwards() }
            queue?.placeWithLayer(0, paneTop) { comeUp(faces.queueAlpha) }
            lyrics?.placeWithLayer(0, paneTop) { comeUp(faces.lyricsAlpha) }
            header?.placeWithLayer(0, headerTop) { alpha = shown() * faces.headerAlpha * clearOfLens() }
            readout?.place(0, 0)
            controls?.placeWithLayer(side, controlsTop) { alpha = shown() }
        }
    }

    private fun clearOfLens() = (1f - lens.open / GONE_FOR_LENS).coerceIn(0f, 1f)

    private fun GraphicsLayerScope.leaveUpwards() {
        alpha = shown() * faces.coverFaceAlpha * clearOfLens()
        translationY = -faces.open * TitleLeaves.toPx()
    }

    private fun GraphicsLayerScope.comeUp(there: Float) {
        alpha = shown() * there * clearOfLens()
        translationY = (1f - faces.open.coerceAtMost(1f)) * FaceRise.toPx()
    }

    private companion object {
        const val COVER = 0
        const val TOP_BAR = 1
        const val TITLE = 2
        const val SUNG = 3
        const val HEADER = 4
        const val QUEUE = 5
        const val LYRICS = 6
        const val READOUT = 7
        const val CONTROLS = 8

        val WordsOverControls = 16.dp
        val TitleLeaves = 60.dp
        val PaneUnderHeader = 20.dp
        val PaneOverControls = 8.dp

        /** Under this share of the screen's width, the cover needs the sung line's room. */
        const val LEAST_COVER = 0.72f

        /**
         * In widths: over this a square picture would lose too much of its sides. Only a phone taller
         * than any sold today, with nothing sung, has room left over.
         */
        const val TALLEST_COVER = 1.5f

        /** What the title leaves to the buttons at the top, on a phone on its side. */
        val UnderTopBar = 72.dp

        /** How far open the lens is when nothing is left of what it covers. */
        const val GONE_FOR_LENS = 0.3f
    }
}
