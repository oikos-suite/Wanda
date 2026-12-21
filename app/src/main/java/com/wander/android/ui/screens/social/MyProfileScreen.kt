package com.wander.android.ui.screens.social

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.ui.components.SectionOverline
import com.wander.android.ui.components.SubPageHeader
import com.wander.android.ui.components.headerInset
import com.wander.android.ui.components.pageGlow

/**
 * Your own page: who other people see, and the way into your listening statistics.
 *
 * It exists at all because there was no self-view. `updateProfile` had been on the repository
 * since profiles did, with no caller anywhere — display name, bio and avatar were fields the
 * server stored and the app could never set, so everyone was their username forever.
 *
 * Reachable with no server paired and with no friends. Statistics are computed from this device's
 * own history and are about you either way; gating the screen on having an audience would hide
 * your own listening behind other people's existence.
 */
@Composable
internal fun MyProfileScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenStats: () -> Unit,
    viewModel: MyProfileViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var displayName by rememberSaveable { mutableStateOf("") }
    var bio by rememberSaveable { mutableStateOf("") }
    // Seeded once from the server's answer rather than kept in sync with it, so neither a reload
    // nor turning the phone overwrites what someone is typing.
    var seededFor by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(state.profile?.username) {
        val profile = state.profile ?: return@LaunchedEffect
        if (seededFor == profile.username) return@LaunchedEffect
        displayName = profile.displayName.orEmpty()
        bio = profile.bio.orEmpty()
        seededFor = profile.username
    }

    val scroll = rememberScrollState()
    val context = LocalContext.current
    val shareText = stringResource(R.string.profile_share_text, state.username)
    val shareTitle = stringResource(R.string.profile_share)
    // Save shows only once something differs from what the server holds.
    val changed = state.profile != null &&
        (displayName != state.profile?.displayName.orEmpty() || bio != state.profile?.bio.orEmpty())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pageGlow(scroll)
            .padding(contentPadding.headerInset())
            .verticalScroll(scroll)
            .padding(bottom = contentPadding.calculateBottomPadding())
    ) {
        SubPageHeader(
            title = stringResource(R.string.common_my_profile),
            onBack = onBack,
            titleStyle = MaterialTheme.typography.titleLarge
        )
        MyProfileIdentity(state)
        MyProfileActions(
            paired = state.isPaired,
            onOpenStats = onOpenStats,
            onShowCode = { viewModel.showCode(true) },
            onShare = { shareProfile(context, shareText, shareTitle) }
        )

        if (!state.isPaired) {
            Text(
                text = stringResource(R.string.social_pair_agro_server_settings_have),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
            return@Column
        }

        SectionOverline(stringResource(R.string.social_how_appear), padding = PaddingValues(20.dp, 26.dp, 20.dp, 10.dp))
        MyProfileFields(
            username = state.username,
            displayName = displayName,
            onDisplayName = { displayName = it },
            bio = bio,
            onBio = { bio = it }
        )

        state.error?.let { message ->
            Text(
                text = stringResource(message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }

        AnimatedVisibility(visible = changed || state.isSaving, enter = fadeIn(), exit = fadeOut()) {
            SaveButton(saving = state.isSaving, onClick = { viewModel.save(displayName, bio) })
        }
    }

    if (state.showingCode) {
        MyProfileCodeSheet(
            code = state.friendCode,
            error = state.friendCodeError,
            onRefresh = viewModel::refreshFriendCode,
            onRevoke = viewModel::revokeFriendCode,
            onDismiss = { viewModel.showCode(false) }
        )
    }
}

@Composable
private fun SaveButton(saving: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = !saving,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp).height(56.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(
                text = stringResource(if (saving) R.string.profile_saving else R.string.profile_save),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

private fun shareProfile(context: Context, text: String, title: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_TEXT, text)
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(send, title))
}
