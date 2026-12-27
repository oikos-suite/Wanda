package com.wander.android.ui.components.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.R
import com.wander.android.ui.components.LoadingImage
import com.wander.android.ui.components.MiniLook
import com.wander.android.ui.components.rememberArtworkRequest

/**
 * The docked player's cover.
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
                shape = RoundedCornerShape(size.width * STRIP_CORNER)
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
 * Where the song is: a line along the docked player's foot, between it and the tabs. It has a layer
 * of its own, so a tick of [progress] draws a few pixels again and nothing else.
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
            .graphicsLayer { alpha = look.content() }
            .drawBehind {
                val middle = size.height / 2f
                val from = if (layoutDirection == LayoutDirection.Rtl) size.width else 0f
                val to = lerp(from, size.width - from, progress().coerceIn(0f, 1f))
                drawLine(track, Offset(0f, middle), Offset(size.width, middle), size.height, StrokeCap.Round)
                if (to != from) drawLine(done, Offset(from, middle), Offset(to, middle), size.height, StrokeCap.Round)
            }
    )
}

/** The next song, one tap away on every page. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MiniNextButton(onNext: () -> Unit) {
    IconButton(onClick = onNext, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(NextButtonSize)) {
        Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.action_next))
    }
}

private val LineInset = 20.dp
private val LineHeight = 2.dp
private val NextButtonSize = 44.dp

/** What is still to play: a trace of the line's own colour, not a second accent. */
private const val PROGRESS_TRACK_ALPHA = 0.14f
