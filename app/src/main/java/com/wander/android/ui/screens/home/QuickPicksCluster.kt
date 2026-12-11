package com.wander.android.ui.screens.home

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.CoverFace
import com.wander.android.ui.components.RowLift
import com.wander.android.ui.components.menuCover
import com.wander.android.ui.components.menuKey
import com.wander.android.ui.components.rememberRowLift
import com.wander.android.ui.components.trackCardPress
import com.wander.android.ui.screens.home.bridge.bridgeEnd

/**
 * Up to three covers in a row — a small one, a large one, a small one — staggered up and down so
 * they still read as scattered. Sizes come from the available width, with [ClusterGap] reserved
 * between neighbours, so the covers never touch on any phone.
 */
@Composable
internal fun CoverCluster(
    tracks: List<UnifiedTrack>,
    onPlay: (Int) -> Unit,
    onLongPress: (UnifiedTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // Read here: the inner Box's scope cannot reach `maxWidth` implicitly.
        val width = maxWidth
        val large = width * LARGE_COVER_FRACTION
        val small = (width - large - ClusterGap * 2) / 2
        Box(modifier = Modifier.fillMaxWidth().height(large)) {
            ClusterSlots.take(tracks.size).forEachIndexed { index, slot ->
                val size = if (slot.column == 1) large else small
                val shape = slot.shape.toShape()
                val x = when (slot.column) {
                    0 -> 0.dp
                    1 -> small + ClusterGap
                    else -> width - small
                }
                val lift = rememberRowLift(tracks[index].menuKey)
                ClusterCover(
                    track = tracks[index],
                    lift = lift,
                    shape = shape,
                    size = size,
                    modifier = Modifier
                        .offset(
                            x = x,
                            y = (large - size) * slot.y
                        )
                        .bridgeEnd(tracks[index], shape)
                        .trackCardPress(
                            lift = lift,
                            interactionSource = null,
                            onClick = { onPlay(index) },
                            onLongPress = { onLongPress(tracks[index]) },
                            indication = LocalIndication.current
                        ) { CoverFace(tracks[index].artworkUrl, size, shape) }
                )
            }
        }
    }
}

@Composable
private fun ClusterCover(track: UnifiedTrack, lift: RowLift, shape: Shape, size: Dp, modifier: Modifier) {
    Box(modifier = modifier.size(size)) {
        Artwork(
            url = track.artworkUrl,
            contentDescription = track.title,
            sizeDp = size,
            shape = shape,
            crossfade = true,
            modifier = Modifier
                .size(size)
                .menuCover(lift)
        )
    }
}

/** Where a cover sits in the cluster: a shape, a column (0 left, 1 centre, 2 right), a height. */
private class ClusterSlot(
    val shape: RoundedPolygon,
    val column: Int,
    /** 0 = top edge, 1 = bottom edge. */
    val y: Float
)

/** The first track takes the large centre slot; the next two flank it, one high and one low. */
private val ClusterSlots = listOf(
    ClusterSlot(MaterialShapes.Cookie9Sided, column = 1, y = 0f),
    ClusterSlot(MaterialShapes.Circle, column = 0, y = 0.1f),
    ClusterSlot(MaterialShapes.Clover4Leaf, column = 2, y = 0.9f)
)

/** Share of the width the centre cover takes; the two flanking covers split what is left. */
private const val LARGE_COVER_FRACTION = 0.5f

/** Clear space kept between neighbouring covers. */
private val ClusterGap = 12.dp
