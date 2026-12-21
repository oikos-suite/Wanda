package com.wander.android.ui.screens.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R

/**
 * Everything drawn over the visible part of the cover: the top bar, and the lyrics pill in the
 * bottom corner.
 *
 * Sized by the caller to the cover's *visible* area — the part above the controls panel — so
 * "bottom corner" means just above the panel's edge in both layouts. It takes the top window inset
 * itself: the cover runs up behind the status bar, its buttons must not.
 *
 * Holds no pointer input of its own, so a tap on bare cover still reaches the cover's gestures
 * beneath it; only the buttons take touches here.
 */
@Composable
internal fun PlayerCoverOverlay(
    status: PlayerStatus,
    onOpenLyrics: () -> Unit,
    onMinimize: () -> Unit,
    onOpenMenu: () -> Unit,
    contentAlpha: () -> Float,
    overlayAlpha: () -> Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
    ) {
        PlayerTopBar(
            status = status,
            onMinimize = onMinimize,
            onOpenMenu = onOpenMenu,
            modifier = Modifier.graphicsLayer { alpha = contentAlpha() }
        )

        Spacer(Modifier.weight(1f))

        LyricsPill(
            onOpen = onOpenLyrics,
            modifier = Modifier
                .align(Alignment.End)
                .graphicsLayer { alpha = overlayAlpha() }
        )
    }
}

/** The way into the lyrics, on the same fixed scrim as the other controls over the cover. */
@Composable
private fun LyricsPill(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val scrim = playerOverlayButtonColors()
    Surface(
        onClick = onOpen,
        shape = CircleShape,
        color = scrim.containerColor,
        contentColor = scrim.contentColor,
        modifier = modifier.height(PillHeight)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, end = 14.dp)
        ) {
            Icon(Icons.Rounded.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text = stringResource(R.string.player_lyrics), style = MaterialTheme.typography.labelLarge)
        }
    }
}

private val PillHeight = 36.dp
