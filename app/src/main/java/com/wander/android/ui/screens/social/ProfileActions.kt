package com.wander.android.ui.screens.social

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.sources.agro.AgroProfile
import com.wander.android.data.sources.agro.FriendState
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.HeroConnectedRow
import com.wander.android.ui.components.MenuAction

/**
 * What you came to this page to do with this person, as the detail pages' connected row: the
 * wide, labelled first segment is it.
 *
 * With a friend that is asking them into a jam, then Activity, where the songs you two send each
 * other land; with anyone else it is whatever moves the friendship along. The row always ends on
 * "more", where unfriending and blocking wait one deliberate step away, so nothing in the row
 * itself ends anything.
 */
@Composable
internal fun ProfileActions(
    profile: AgroProfile,
    onInviteToJam: () -> Unit,
    onOpenActivity: () -> Unit,
    onAddFriend: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onRemove: () -> Unit,
    onBlock: () -> Unit
) {
    val actions = when (profile.friendState) {
        FriendState.ACCEPTED -> listOf(
            MenuAction(
                Icons.Rounded.GraphicEq,
                stringResource(R.string.social_invite_to_jam),
                ActionEmphasis.PRIMARY,
                onClick = onInviteToJam
            ),
            MenuAction(
                Icons.Rounded.AutoAwesome,
                stringResource(R.string.common_activity),
                ActionEmphasis.SECONDARY,
                onClick = onOpenActivity
            )
        )
        FriendState.NONE -> listOf(
            MenuAction(
                Icons.Rounded.PersonAdd,
                stringResource(R.string.social_add_friend),
                ActionEmphasis.PRIMARY,
                onClick = onAddFriend
            )
        )
        FriendState.PENDING -> if (profile.outgoing) {
            listOf(
                MenuAction(
                    Icons.Rounded.Close,
                    stringResource(R.string.social_cancel_request),
                    ActionEmphasis.SECONDARY,
                    onClick = onDecline
                )
            )
        } else {
            listOf(
                MenuAction(
                    Icons.Rounded.Check,
                    stringResource(R.string.common_accept),
                    ActionEmphasis.PRIMARY,
                    onClick = onAccept
                ),
                MenuAction(
                    Icons.Rounded.Close,
                    stringResource(R.string.social_decline),
                    ActionEmphasis.SECONDARY,
                    onClick = onDecline
                )
            )
        }
    }
    HeroConnectedRow(actions = actions) {
        ProfileMoreSegment(profile, onRemove = onRemove, onBlock = onBlock)
    }
}

/** Shared with [ProfileSkeleton], which mirrors this row: the actions of a friend's page, and "more". */
internal const val PROFILE_ACTION_COUNT = 3
