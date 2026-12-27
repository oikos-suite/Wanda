package com.wander.android.ui.screens.player.face

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack

/**
 * The foot of the player: the lyrics on one side, the queue on the other, and what plays next
 * between them, which opens the queue too. The button of the face that is up is filled, and takes
 * it back down.
 */
@Composable
internal fun FaceFoot(
    face: PlayerFace,
    next: UnifiedTrack?,
    isRadioMode: Boolean,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth().height(FootHeight)) {
        FaceButton(
            icon = Icons.Rounded.Lyrics,
            label = stringResource(R.string.player_lyrics),
            isUp = face == PlayerFace.LYRICS,
            onToggle = onToggleLyrics
        )
        NextUp(next, isRadioMode, onToggleQueue, Modifier.weight(1f).padding(horizontal = 8.dp))
        FaceButton(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            label = stringResource(R.string.player_queue),
            isUp = face == PlayerFace.QUEUE,
            onToggle = onToggleQueue
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FaceButton(icon: ImageVector, label: String, isUp: Boolean, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    FilledIconToggleButton(
        checked = isUp,
        onCheckedChange = { onToggle() },
        shapes = IconButtonDefaults.toggleableShapes(checkedShape = CircleShape),
        colors = IconButtonDefaults.filledIconToggleButtonColors(
            containerColor = Color.Transparent,
            contentColor = scheme.onSurfaceVariant,
            checkedContainerColor = scheme.primary,
            checkedContentColor = scheme.onPrimary
        ),
        modifier = Modifier.size(width = FootButtonWidth, height = FootHeight)
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
    }
}

/**
 * With nothing queued after this song it says what happens instead: the radio keeps going, or the
 * queue simply ends.
 */
@Composable
private fun NextUp(next: UnifiedTrack?, isRadioMode: Boolean, onOpenQueue: () -> Unit, modifier: Modifier) {
    val label = stringResource(R.string.player_next_up_label)
    val without = stringResource(if (isRadioMode) R.string.player_next_up_radio else R.string.player_next_up_end)
    val description = when {
        next == null -> stringResource(R.string.player_next_up_fallback_description, without)
        next.artist.isBlank() -> stringResource(R.string.player_next_up_description_title_only, next.title)
        else -> stringResource(R.string.player_next_up_description, next.title, next.artist)
    }
    val strong = SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onOpenQueue)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onOpenQueue(); true }
            }
    ) {
        Text(
            text = buildAnnotatedString {
                if (next == null) {
                    append(without)
                } else {
                    append(label)
                    append("  ")
                    withStyle(strong) { append(next.title) }
                }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val FootHeight = 52.dp
private val FootButtonWidth = 56.dp
