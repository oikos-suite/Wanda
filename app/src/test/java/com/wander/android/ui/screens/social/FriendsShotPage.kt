package com.wander.android.ui.screens.social

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.sources.agro.AgroProfile
import com.wander.android.data.sources.agro.FriendState
import com.wander.android.ui.components.shotCover
import com.wander.android.ui.theme.WanderTheme

/**
 * Friends' real lists, as the Friends page stacks them: requests to answer, everyone, then the
 * requests still waiting. Accepting moves the profile into everyone, where its name sorts it.
 */
@Composable
internal fun FriendsShotPage(incoming: MutableState<List<AgroProfile>>, friends: MutableState<List<AgroProfile>>) {
    WanderTheme(dynamicColor = false, darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            LazyColumn(contentPadding = PaddingValues(top = 48.dp, bottom = 24.dp)) {
                requestSection(
                    key = "incoming",
                    title = R.string.social_wants_to_be_friends,
                    profiles = incoming.value,
                    actionLabel = R.string.common_accept,
                    onAction = { name ->
                        val accepted = incoming.value.first { it.username == name }
                        incoming.value = incoming.value - accepted
                        friends.value = (friends.value + accepted).sortedBy { it.name }
                    },
                    onOpenProfile = {}
                )
                allFriendsSection(
                    friends = friends.value,
                    playing = { null },
                    isListeningAlong = { false },
                    onOpenProfile = {},
                    onJoin = {}
                )
                requestSection(
                    key = "outgoing",
                    title = R.string.social_waiting_for_answer,
                    profiles = listOf(shotProfile("Zoé", 9)),
                    actionLabel = R.string.common_cancel,
                    onAction = {},
                    onOpenProfile = {}
                )
            }
        }
    }
}

internal fun shotProfile(name: String, cover: Int) = AgroProfile(
    username = name.lowercase(),
    displayName = name,
    bio = null,
    avatarUrl = shotCover(cover.toString()),
    createdAt = "2026-01-01T00:00:00Z",
    friendState = FriendState.ACCEPTED,
    outgoing = false,
    showNowPlaying = true,
    showStats = true,
    discoverable = true
)
