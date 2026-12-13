package com.wander.android.ui.screens.social

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.ConnectedGroup
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.CuteAvatar
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.PersonShape

/** Your face large in its cookie shape on the glow, your name, and "@you · N friends" under it. */
@Composable
internal fun MyProfileIdentity(state: MyProfileUiState) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)
    ) {
        CuteAvatar(
            // Blank until paired, which is what draws the placeholder rather than a generated face
            // for a name that is not yours. See `CuteAvatar`.
            seed = state.username,
            avatarUrl = state.profile?.avatarUrl,
            size = 112.dp,
            shape = PersonShape
        )
        Text(
            text = state.profile?.name ?: state.username.ifBlank { stringResource(R.string.profile_not_signed_in) },
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = 12.dp)
        )
        if (state.isPaired) {
            val friends = pluralStringResource(R.plurals.social_friend_count, state.friendCount, state.friendCount)
            Text(
                text = stringResource(R.string.profile_handle_friends, state.username, friends),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * My listening, labelled and widest, then my code and sharing the profile as icon segments, all
 * one connected group. Without a server only the statistics remain, since they are local.
 */
@Composable
internal fun MyProfileActions(
    paired: Boolean,
    onOpenStats: () -> Unit,
    onShowCode: () -> Unit,
    onShare: () -> Unit
) {
    val code = stringResource(R.string.social_my_code)
    val share = stringResource(R.string.profile_share)
    val stats = MenuAction(
        Icons.Rounded.BarChart,
        stringResource(R.string.social_my_listening),
        ActionEmphasis.PRIMARY,
        onClick = onOpenStats
    )
    val actions = if (paired) {
        listOf(
            stats,
            MenuAction(Icons.Rounded.QrCode2, code, ActionEmphasis.SECONDARY, onClick = onShowCode),
            MenuAction(Icons.Rounded.Share, share, ActionEmphasis.SECONDARY, onClick = onShare)
        )
    } else {
        listOf(stats)
    }
    ConnectedGroup(
        actions = actions,
        size = ConnectedSize.ROW,
        weights = if (paired) listOf(STATS_WEIGHT, 1f, 1f) else listOf(1f),
        text = { if (it.emphasis == ActionEmphasis.PRIMARY) it.label else "" },
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp)
    )
}

/** My listening, labelled, against the two icon segments beside it. */
private const val STATS_WEIGHT = 2.2f
