package com.wander.android.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.playback.SleepTimerState
import com.wander.android.data.sources.agro.Jam
import com.wander.android.ui.components.AvatarGroup
import com.wander.android.ui.theme.LiveIndicator

/**
 * The two quiet buttons over the cover, minimize on the left and the overflow menu on the right,
 * and between them where the song is from. Whatever applies to the session rather than the song
 * takes that place while it does: see [PlayerStatus].
 */
@Composable
internal fun PlayerTopBar(
    status: PlayerStatus,
    /** The album's name, and the way to it when there is one. */
    album: String?,
    onOpenAlbum: (() -> Unit)?,
    onMinimize: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
    ) {
        OverlayButton(Icons.Outlined.KeyboardArrowDown, stringResource(R.string.player_minimize), onMinimize)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        ) {
            val jam = status.jam
            if (jam != null) {
                JamBadge(jam, status.onOpenJam)
            } else {
                AnimatedMediaToggle(state = status.mediaToggle, onSwap = status.onSwapMediaType)
                val isFree = status.mediaToggle == null && status.sleepTimer == SleepTimerState.Off
                if (isFree && !album.isNullOrBlank()) FromAlbum(album, onOpenAlbum)
            }
            SleepTimerChip(status.sleepTimer)
        }
        OverlayButton(Icons.Rounded.MoreVert, stringResource(R.string.player_more_options), onOpenMenu)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OverlayButton(icon: ImageVector, description: String, onClick: () -> Unit) = FilledTonalIconButton(
    onClick = onClick,
    shapes = IconButtonDefaults.shapes(),
    colors = playerOverlayButtonColors(),
    modifier = Modifier.size(OverlayButtonSize)
) {
    Icon(icon, contentDescription = description)
}

/** White over any cover, so with a shadow for the pale ones. */
@Composable
private fun FromAlbum(album: String, onOpen: (() -> Unit)?) = Text(
    text = stringResource(R.string.player_from_album, album),
    style = MaterialTheme.typography.labelLarge.copy(
        shadow = Shadow(Color.Black.copy(alpha = NAME_SHADOW_ALPHA), blurRadius = NAME_SHADOW_BLUR)
    ),
    fontWeight = FontWeight.SemiBold,
    color = Color.White,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier
        .clip(MaterialTheme.shapes.small)
        .clickable(role = Role.Button, enabled = onOpen != null) { onOpen?.invoke() }
        .padding(horizontal = 12.dp, vertical = 12.dp)
)

/** The live jam's badge: who is in the room, and the way to it. */
@Composable
private fun JamBadge(jam: Jam, onOpenJam: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.clickable(role = Role.Button, onClick = onOpenJam)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Box(modifier = Modifier.size(6.dp).background(LiveIndicator, CircleShape))
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.action_jam),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(6.dp))
            AvatarGroup(usernames = jam.members, size = 18.dp, overlap = 5.dp, maxDisplay = 3)
        }
    }
}

/**
 * Colors for a control that floats over the cover — minimize and the overflow here, the sleep
 * chip — chosen fixed rather than read off
 * `MaterialTheme.colorScheme`.
 *
 * The whole app is wrapped in a cover-tinted theme while a track with cover-art theming is playing
 * (see `CoverTintedTheme`), and a tonal container is exactly one of the roles it repaints — so a
 * button here used to pick up the very cover's own extracted colour. A control floating over that
 * same cover and dressed in its colour reads as barely there instead of discreet; a fixed neutral
 * scrim reads as a control regardless of what is behind it.
 */
@Composable
internal fun playerOverlayButtonColors() = IconButtonDefaults.filledTonalIconButtonColors(
    containerColor = Color.Black.copy(alpha = OVERLAY_SCRIM_ALPHA),
    contentColor = Color.White
)

/** The same scrim as `MediaTypeToggle`'s, so every chip over the cover is one family. */
private const val OVERLAY_SCRIM_ALPHA = 0.28f

/** Roomier than the default 40dp: these are reached for over a busy cover, at the top of the screen. */
private val OverlayButtonSize = 44.dp

private const val NAME_SHADOW_ALPHA = 0.55f
private const val NAME_SHADOW_BLUR = 14f
