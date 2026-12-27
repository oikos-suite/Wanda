package com.wander.android.ui.screens.player.lens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.ui.screens.player.formatTime
import com.wander.android.ui.screens.player.relief.ReliefBars

/**
 * Over the page while the lens is open: the time it looks at, large enough to read past a thumb,
 * which refrain that is and, only over the lyrics ([isOverLyrics]), the words sung there.
 */
@Composable
internal fun LensReadout(lens: SeekLens, song: LensSong, isOverLyrics: Boolean, modifier: Modifier = Modifier) {
    val shade = MaterialTheme.colorScheme.surfaceContainerLowest
    val atMs = (lens.at * song.durationMs).toLong()
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                val shades = listOf(shade.copy(alpha = SHADE_TOP), shade)
                drawRect(
                    Brush.verticalGradient(shades, endY = size.height * SHADE_FULL_AT),
                    alpha = lens.open.coerceAtMost(1f)
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 80.dp)
                .graphicsLayer {
                    alpha = (lens.open * 2f - LATE).coerceIn(0f, 1f)
                    translationY = (1f - lens.open) * Rise.toPx()
                }
        ) {
            Text(
                text = formatTime(atMs),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 88.sp,
                    lineHeight = 92.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-3).sp,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            val refrain = ReliefBars.refrainAt(song.refrains, atMs)
            Text(
                text = if (refrain >= 0) stringResource(R.string.relief_refrain, refrain + 1) else "",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (isOverLyrics && song.lyricAt != null) WordsThere(song.lyricAt(atMs))
        }
    }
}

@Composable
private fun WordsThere(line: String?) {
    val scheme = MaterialTheme.colorScheme
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
    val comesUp = fadeIn(effects) + slideInVertically(spatial) { it / RISES_FROM }
    AnimatedContent(
        targetState = line,
        transitionSpec = { comesUp togetherWith fadeOut(effects) },
        label = "lensWords",
        modifier = Modifier.padding(top = 20.dp)
    ) { words ->
        Text(
            text = words ?: stringResource(R.string.lens_no_words),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = if (words != null) scheme.onSurface else scheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private val Rise = 60.dp

/** The words come up by a third of their own height. */
private const val RISES_FROM = 3
private const val LATE = 0.7f
private const val SHADE_TOP = 0.6f

/** Solid from just above the foot of the cover, so nothing shows where it ends. */
private const val SHADE_FULL_AT = 0.52f
