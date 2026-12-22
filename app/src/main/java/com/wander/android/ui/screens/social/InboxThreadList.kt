package com.wander.android.ui.screens.social

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.sources.agro.AgroDrop
import com.wander.android.ui.components.CuteAvatar
import com.wander.android.ui.components.groupedListItem
import com.wander.android.ui.components.listInset

/**
 * One row per person, showing the last thing exchanged with them.
 *
 * The list a mailbox never had. `Received` and `Sent` were two halves of the same exchange filed
 * apart, so a song and the song sent back in reply to it lived on different tabs and neither
 * screen could show a conversation.
 */
@Composable
internal fun InboxThreadList(
    state: InboxUiState,
    contentPadding: PaddingValues,
    listState: LazyListState,
    onOpenThread: (String) -> Unit
) {
    LazyColumn(
        state = listState,
        contentPadding = contentPadding.listInset(),
        modifier = Modifier.fillMaxSize()
    ) {
        items(
            count = state.threads.size,
            key = { index -> "thread_" + state.counterpart(state.threads[index]) }
        ) { index ->
            val latest = state.threads[index]
            val friend = state.counterpart(latest)
            ThreadRow(
                name = state.nameOf(friend),
                avatarUrl = state.avatarOf(friend),
                seed = friend,
                latest = latest,
                sentByMe = state.isMine(latest),
                unread = state.unreadByFriend[friend.lowercase()] ?: 0,
                position = index to state.threads.size,
                onClick = { onOpenThread(friend) },
                modifier = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun ThreadRow(
    name: String,
    avatarUrl: String?,
    seed: String,
    latest: AgroDrop,
    sentByMe: Boolean,
    unread: Int,
    position: Pair<Int, Int>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .groupedListItem(position.first, position.second)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
    ) {
        // Seeded on the username even when a picture exists, so the generated fallback stays the
        // same person's colours whether or not their avatar has loaded.
        CuteAvatar(seed = seed, avatarUrl = avatarUrl, size = 44.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (unread > 0) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                // Prefixed so a thread whose last message is your own does not read as though
                // they sent it — which, with only a title to go on, it otherwise would.
                text = if (sentByMe) {
                    stringResource(R.string.inbox_sent_by_you, latest.trackTitle)
                } else {
                    latest.trackTitle
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (unread > 0) {
            UnreadCount(unread)
        } else {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** A friend's unread count as the menus' small primary capsule. */
@Composable
private fun UnreadCount(unread: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.heightIn(min = 24.dp).widthIn(min = 24.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
            Text(
                text = if (unread > 99) "99+" else "$unread",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
