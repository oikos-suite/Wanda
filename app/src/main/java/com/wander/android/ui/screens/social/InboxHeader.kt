package com.wander.android.ui.screens.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.CuteAvatar
import com.wander.android.ui.components.PillButton
import com.wander.android.ui.components.RoundBackButton
import com.wander.android.ui.components.SubPageHeader

/**
 * The inbox's header in the menus' language. On the list: back in a tonal circle, "Messages", and
 * the unread count as a primary pill that jumps to the first unread thread. Inside a thread: the
 * friend's face and name, with "End-to-end encrypted" under it only when every note is sealed.
 */
@Composable
internal fun InboxHeader(
    state: InboxUiState,
    onBack: () -> Unit,
    onShowUnread: () -> Unit,
    modifier: Modifier = Modifier,
    lifted: Boolean = false
) {
    val friend = state.openWith
    if (friend == null) {
        SubPageHeader(
            title = stringResource(R.string.inbox_title),
            onBack = onBack,
            modifier = modifier,
            lifted = lifted
        ) {
            if (state.unread > 0) {
                PillButton(
                    text = pluralStringResource(R.plurals.inbox_new_count, state.unread, state.unread),
                    onClick = onShowUnread,
                    emphasis = ActionEmphasis.PRIMARY,
                    height = 28.dp
                )
            }
        }
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
    ) {
        RoundBackButton(onClick = onBack)
        CuteAvatar(seed = friend, avatarUrl = state.avatarOf(friend), size = 40.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.nameOf(friend),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // Only a thread sealed throughout says so. A claim over a conversation whose older half
            // is in the clear would be one this app cannot make — the boundary line inside says it.
            if (isFullySealed(state.conversation)) SealedLine()
        }
    }
}

@Composable
private fun SealedLine() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = stringResource(R.string.inbox_end_to_end_encrypted),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
