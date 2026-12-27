package com.wander.android.ui.components.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.R
import com.wander.android.ui.components.GLASS_CONTROL_ALPHA
import com.wander.android.ui.components.LoadingImage
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.MiniLook
import com.wander.android.ui.components.rememberArtworkRequest
import kotlin.math.abs

/**
 * The docked player's cover: soft corners, a disc once the bar is folded.
 *
 * Decoded at [MorphArtworkSize], the travelling cover's own size, so that the two are one bitmap
 * and the one can take over from the other without anything showing.
 */
@Composable
internal fun MiniStripCover(url: String?, look: MiniLook, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                alpha = look.cover()
                val share = lerp(STRIP_CORNER, CIRCLE, look.fold().coerceIn(0f, 1f))
                shape = RoundedCornerShape(size.width * share)
                clip = true
            }
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        if (url.isNullOrBlank()) {
            NoCoverIcon()
        } else {
            LoadingImage(
                model = rememberArtworkRequest(url = url, sizeDp = MorphArtworkSize, crossfade = false),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                error = { NoCoverIcon() }
            )
        }
    }
}

@Composable
private fun NoCoverIcon() {
    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * Where the song is: a line along the docked player's foot, between it and the tabs, and a ring
 * round the cover once the bar is folded. Each has a layer of its own, so a tick of [progress]
 * draws a few pixels again and nothing else.
 */
@Composable
internal fun BoxScope.MiniProgress(progress: () -> Float, look: MiniLook) {
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = PROGRESS_TRACK_ALPHA)
    val done = MaterialTheme.colorScheme.primary
    Spacer(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = LineInset)
            .height(LineHeight)
            .graphicsLayer { alpha = look.content() * (1f - look.fold()).coerceIn(0f, 1f) }
            .drawBehind {
                val middle = size.height / 2f
                val from = if (layoutDirection == LayoutDirection.Rtl) size.width else 0f
                val to = lerp(from, size.width - from, progress().coerceIn(0f, 1f))
                drawLine(track, Offset(0f, middle), Offset(size.width, middle), size.height, StrokeCap.Round)
                if (to != from) drawLine(done, Offset(from, middle), Offset(to, middle), size.height, StrokeCap.Round)
            }
    )
    Spacer(
        Modifier
            .align(Alignment.CenterStart)
            .offset(x = RingInset)
            .size(RingSize)
            .graphicsLayer { alpha = look.content() * look.fold().coerceIn(0f, 1f) }
            .drawBehind {
                val stroke = Stroke(RingStroke.toPx(), cap = StrokeCap.Round)
                val edge = stroke.width / 2f
                drawCircle(track, radius = size.width / 2f - edge, style = stroke)
                drawArc(
                    color = done,
                    startAngle = TWELVE_O_CLOCK,
                    sweepAngle = FULL_TURN * progress().coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(edge, edge),
                    size = Size(size.width - stroke.width, size.height - stroke.width),
                    style = stroke
                )
            }
    )
}

/** The line's last button: the next song, or search while the tabs' field is folded away. */
@Composable
internal fun MiniEndSlot(fold: () -> Float, onNext: () -> Unit, onSearch: () -> Unit) {
    val isFolded by remember(fold) { derivedStateOf { fold() > HALF_WAY } }
    val scheme = MaterialTheme.colorScheme
    val container = when {
        !isFolded -> Color.Transparent
        LocalGlass.current == null -> scheme.surfaceContainerLowest
        else -> scheme.surfaceContainerLowest.copy(alpha = GLASS_CONTROL_ALPHA)
    }
    IconButton(
        onClick = if (isFolded) onSearch else onNext,
        colors = IconButtonDefaults.iconButtonColors(containerColor = container, contentColor = scheme.onSurface),
        // One button gone half way as the other comes, so that there is only ever one to press.
        modifier = Modifier.size(SlotSize).graphicsLayer { alpha = (abs(fold() - HALF_WAY) * 2f).coerceIn(0f, 1f) }
    ) {
        if (isFolded) {
            Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.nav_search))
        } else {
            Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.action_next))
        }
    }
}

private val LineInset = 20.dp
private val LineHeight = 2.dp
private val RingInset = 4.dp
private val RingSize = 52.dp
private val RingStroke = 2.5.dp
private val SlotSize = 44.dp

/** What is still to play: a trace of the line's own colour, not a second accent. */
private const val PROGRESS_TRACK_ALPHA = 0.14f
private const val TWELVE_O_CLOCK = -90f
private const val FULL_TURN = 360f
private const val HALF_WAY = 0.5f
