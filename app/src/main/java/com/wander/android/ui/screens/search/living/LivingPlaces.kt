package com.wander.android.ui.screens.search.living

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Where a match's cover stands, how round it is, and whether it is the large one. */
@Immutable
internal data class LivingPlace(val cover: Rect, val corner: Float, val isBest: Boolean)

/** Where the matches stand in [width]: the best one large, the others as rows under it. */
@Immutable
internal class LivingPlaces(density: Density, val width: Float) {
    private val bestHeight = with(density) { BestHeight.toPx() }
    private val bestCorner = with(density) { BestCorner.toPx() }
    private val gap = with(density) { RowGap.toPx() }
    private val rowCover = with(density) { RowCover.toPx() }
    private val rowCorner = with(density) { RowCorner.toPx() }

    /** A row is as tall as its cover, or its two lines of text where the system's are larger. */
    val rowHeight = maxOf(rowCover, with(density) { TitleLine.toPx() + CreditLine.toPx() })

    operator fun get(rank: Int): LivingPlace {
        if (rank == 0) return LivingPlace(Rect(Offset.Zero, Size(width, bestHeight)), bestCorner, isBest = true)
        val top = bestHeight + gap + (rank - 1) * (rowHeight + gap) + (rowHeight - rowCover) / 2
        return LivingPlace(Rect(Offset(0f, top), Size(rowCover, rowCover)), rowCorner, isBest = false)
    }

    fun heightOf(count: Int): Float = when (count) {
        0 -> 0f
        else -> bestHeight + (count - 1) * (rowHeight + gap)
    }
}

internal val BestHeight = 224.dp
private val BestCorner = 28.dp
private val RowCover = 52.dp
private val RowCorner = 14.dp
private val RowGap = 16.dp

/** The two lines of a row, apart: the system grows small text more than large, so they can't be added up first. */
private val TitleLine = 24.sp
private val CreditLine = 20.sp
