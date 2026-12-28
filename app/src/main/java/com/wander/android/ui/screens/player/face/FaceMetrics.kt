package com.wander.android.ui.screens.player.face

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/** The cover beside the song's name while another face has its place: how big, and how far in. */
internal val CornerCoverSize = 64.dp
internal val CornerCoverInset = 24.dp
internal val CornerCoverTop = 12.dp
internal val CornerCoverRadius = 18.dp

/** Where that cover stands, under the status bar's share of [insets]. */
internal fun Density.cornerCover(insets: WindowInsets): Rect = Rect(
    offset = Offset(CornerCoverInset.toPx(), insets.getTop(this) + CornerCoverTop.toPx()),
    size = Size(CornerCoverSize.toPx(), CornerCoverSize.toPx())
)
