package com.wander.android.ui.screens.social

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.sources.agro.AgroDrop
import com.wander.android.ui.components.rememberHaptics

/**
 * A drop as a conversation bubble: the track card with its own connected row, the note under it,
 * and a foot with the padlock, the time, the reaction and the unread dot. Theirs sit on the left in
 * a neutral surface, yours on the right in the primary container.
 */
@Composable
internal fun ConversationDropMessage(
    drop: AgroDrop,
    incoming: Boolean,
    isResolving: Boolean,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
    onMore: () -> Unit
) {
    val haptics = rememberHaptics()
    val encryptedLabel = stringResource(R.string.inbox_end_to_end_encrypted)
    val bubbleShape = if (incoming) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 4.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 4.dp)
    }
    val scheme = MaterialTheme.colorScheme
    Box(
        contentAlignment = if (incoming) Alignment.CenterStart else Alignment.CenterEnd,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            color = if (incoming) scheme.surfaceContainerHigh else scheme.primaryContainer,
            contentColor = if (incoming) scheme.onSurface else scheme.onPrimaryContainer,
            shape = bubbleShape,
            modifier = Modifier
                .fillMaxWidth(BUBBLE_WIDTH)
                .widthIn(max = 340.dp)
                // What the silent padlock in the foot means, for a reader who cannot see it. On the
                // bubble rather than on the icon, so it is announced once, with the message.
                .semantics {
                    if (drop.isEncrypted) stateDescription = encryptedLabel
                }
                .clip(bubbleShape)
                .combinedClickable(
                    role = Role.Button,
                    onClick = onPlay,
                    onLongClickLabel = stringResource(R.string.common_more_options),
                    onLongClick = {
                        haptics.heldDown()
                        onMore()
                    }
                )
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                DropTrackCard(drop, isResolving, onPlay, onQueue, onMore)
                if (!drop.note.isNullOrBlank()) {
                    Text(
                        text = drop.note,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 2.dp)
                    )
                }
                BubbleFoot(drop, incoming)
            }
        }
    }
}

@Composable
private fun BubbleFoot(drop: AgroDrop, incoming: Boolean) {
    val time = remember(drop.createdAt) { dropTime(drop.createdAt) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp)
    ) {
        // Sealed notes only. The absence of a padlock on the older half of a conversation is itself
        // the information, and `EncryptionBoundary` above already says what it means.
        //
        // No `contentDescription`: the spoken description belongs to the bubble as a whole.
        if (drop.isEncrypted) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = muted, modifier = Modifier.size(12.dp))
        }
        if (time != null) Text(text = time, style = MaterialTheme.typography.labelSmall, color = muted)
        // A reaction travels back to the sender, unlike a read receipt — so their own bubble is
        // where they find out somebody answered.
        if (drop.reaction != null) {
            Text(
                text = drop.reaction,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
        if (incoming && drop.isUnread) {
            Box(
                modifier = Modifier
                    .padding(start = 2.dp)
                    .size(6.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
        }
    }
}

/** A bubble's share of the conversation's width: the mockup's 270 of 358. */
private const val BUBBLE_WIDTH = 0.76f
