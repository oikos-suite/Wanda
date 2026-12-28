package com.wander.android.ui.screens.search.living

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.ui.components.PageInset
import com.wander.android.ui.screens.search.SearchHeadingHeight

/** Where a match's cover stands, how round it is, and whether it is the best one's, on its card. */
@Immutable
internal data class LivingPlace(val cover: Rect, val corner: Float, val isBest: Boolean)

/** Where the matches stand on a page [width] wide: the best one on a card, the others as rows under a heading. */
@Immutable
internal class LivingPlaces(density: Density, val width: Float) {
    private val inset = with(density) { BestInset.toPx() }
    private val cardLeft = with(density) { CardMargin.toPx() }
    private val rowLeft = with(density) { PageInset.toPx() }

    /** What a match may take across from its cover's start, on its card and as a row. */
    val bestRoom = width - 2 * (cardLeft + inset)
    val rowRoom = width - 2 * rowLeft

    private val bestCover = with(density) { BestCover.toPx() }
    private val bestCorner = with(density) { BestCorner.toPx() }
    private val gap = with(density) { RowGap.toPx() }
    private val rowCover = with(density) { RowCover.toPx() }
    private val rowCorner = with(density) { RowCorner.toPx() }

    /** The card is as tall as its cover, or its three lines of text where the system's are larger. */
    private val bestHeight = 2 * inset +
        maxOf(bestCover, with(density) { 2 * BestTitleLine.toPx() + 2 * CreditLine.toPx() })

    /** A row is as tall as its cover, or its two lines of text where the system's are larger. */
    val rowHeight = maxOf(rowCover, with(density) { TitleLine.toPx() + CreditLine.toPx() })

    /** Where the heading over the rows starts, and the rows after it. */
    val headingTop = bestHeight + with(density) { HeadingGap.toPx() }
    private val rowsTop = headingTop + maxOf(with(density) { SearchHeadingHeight.toPx() }, rowHeight / 2)

    operator fun get(rank: Int): LivingPlace {
        if (rank == 0) {
            val top = (bestHeight - bestCover) / 2
            val cover = Rect(Offset(cardLeft + inset, top), Size(bestCover, bestCover))
            return LivingPlace(cover, bestCorner, isBest = true)
        }
        val top = rowsTop + (rank - 1) * (rowHeight + gap) + (rowHeight - rowCover) / 2
        return LivingPlace(Rect(Offset(rowLeft, top), Size(rowCover, rowCover)), rowCorner, isBest = false)
    }

    /** The best one's card, from [cover]'s place on it, wherever that is on its way to. */
    fun cardAround(cover: Rect): Rect = Rect(
        Offset(cardLeft - cover.left, (cover.height - bestHeight) / 2),
        Size(width - 2 * cardLeft, bestHeight)
    )

    fun heightOf(count: Int): Float = when (count) {
        0 -> 0f
        1 -> bestHeight
        else -> rowsTop + (count - 1) * rowHeight + (count - 2) * gap
    }
}

internal val BestCover = 92.dp
private val BestInset = 16.dp
private val CardMargin = 16.dp
private val BestCorner = 20.dp

/** A row has the measures of a `TrackRow`: the other songs found follow it in the same list. */
private val RowCover = 52.dp
private val RowCorner = 12.dp
private val RowGap = 16.dp
private val HeadingGap = 8.dp

/** The lines of text, apart: the system grows small text more than large, so they can't be added up first. */
private val BestTitleLine = 28.sp
private val TitleLine = 24.sp
private val CreditLine = 20.sp
