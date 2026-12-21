package com.wander.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.decode.DataSource

/**
 * A remote image that breathes like a [SkeletonBox] until it lands.
 *
 * Every cover, collage tile and avatar used to sit as a flat block while it loaded, which reads the
 * same as an image that is never coming. The placeholder is drawn *behind* the image rather than
 * swapped for it, so a memory-cache hit that resolves a frame after composition covers it at once
 * instead of flashing. Once the load settles the placeholder leaves composition, and its animation
 * with it — nothing keeps ticking behind a finished image.
 *
 * A picture that came over the network settles in: it fades up over its placeholder and eases back
 * from slightly large. One already on the phone is simply there, so scrolling through covers seen
 * before never flickers.
 *
 * [error] is drawn when the load fails, in place of the empty background that used to stand there.
 */
@Composable
internal fun LoadingImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    error: @Composable BoxScope.() -> Unit = {}
) {
    var state by remember(model) { mutableStateOf<LoadState>(LoadState.Loading) }
    val settling = remember(model) { Animatable(0f) }
    val settle = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    LaunchedEffect(settling, state) {
        if (state != LoadState.Settling) return@LaunchedEffect
        settling.animateTo(1f, settle)
        state = LoadState.Loaded
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when (state) {
            LoadState.Loading, LoadState.Settling -> SkeletonBox(Modifier.matchParentSize(), shape = RectangleShape)
            LoadState.Failed -> error()
            LoadState.Loaded -> Unit
        }
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = contentScale,
            onState = { painterState ->
                state = when (painterState) {
                    is AsyncImagePainter.State.Success -> {
                        val downloaded = painterState.result.dataSource == DataSource.NETWORK
                        if (downloaded && state != LoadState.Loaded) LoadState.Settling else LoadState.Loaded
                    }
                    is AsyncImagePainter.State.Error -> LoadState.Failed
                    is AsyncImagePainter.State.Loading, AsyncImagePainter.State.Empty -> LoadState.Loading
                }
            },
            modifier = Modifier.matchParentSize().then(
                if (state == LoadState.Settling) Modifier.settlingIn { settling.value } else Modifier
            )
        )
    }
}

/** A picture [progress] of the way in: faint and slightly large at first, itself at the end. */
private fun Modifier.settlingIn(progress: () -> Float): Modifier = graphicsLayer {
    val value = progress()
    alpha = value.coerceIn(0f, 1f)
    val scale = SETTLE_FROM - (SETTLE_FROM - 1f) * value
    scaleX = scale
    scaleY = scale
}

private const val SETTLE_FROM = 1.08f

private enum class LoadState { Loading, Settling, Loaded, Failed }
