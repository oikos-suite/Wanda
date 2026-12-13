package com.wander.android.ui.screens.welcome

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.ui.components.groupedListItem
import com.wander.android.ui.components.rememberShelfEntranceScale

/** The first step: where music comes from, plus the optional "restore instead" escape hatch. */
@Composable
internal fun SourcesStep(
    status: SetupStatus,
    onGrantLocal: () -> Unit,
    onNavidromeLogin: () -> Unit,
    onYouTubeLogin: () -> Unit,
    onImportedBackup: () -> Unit
) {
    WelcomeTitle()

    val sources = listOf(
        SetupSource(
            R.string.common_music_device,
            R.string.welcome_plays_offline_costs_nothing_needs,
            Icons.Rounded.MusicNote,
            status.localGranted,
            R.string.welcome_grant_access,
            onGrantLocal
        ),
        SetupSource(
            R.string.common_navidrome,
            R.string.welcome_own_subsonic_compatible_server_full,
            Icons.Rounded.Cloud,
            status.navidromeConfigured,
            R.string.welcome_sign_in,
            onNavidromeLogin
        ),
        SetupSource(
            R.string.common_youtube_music,
            R.string.welcome_signs_through_own_session_cookie,
            Icons.Rounded.LibraryMusic,
            status.ytMusicConfigured,
            R.string.welcome_sign_in,
            onYouTubeLogin
        )
    )
    // The first source still to set up gets the primary pill: the next thing to do.
    val next = sources.indexOfFirst { !it.configured }
    // One group, so the rows' 2 dp gaps are theirs alone and not the step's 12 dp spacing.
    Column {
        sources.forEachIndexed { index, source ->
            SourceSetupCard(
                title = stringResource(source.title),
                description = stringResource(source.description),
                icon = source.icon,
                isConfigured = source.configured,
                actionLabel = stringResource(source.action),
                onAction = source.onAction,
                leading = index == next,
                modifier = Modifier
                    .scale(rememberShelfEntranceScale(index))
                    .groupedListItem(index, sources.size, horizontalInset = 0.dp)
            )
        }
    }

    ImportBackupAction(onImported = onImportedBackup)
}

/** The greeting, large, with the one line that says what Wanda is. */
@Composable
private fun WelcomeTitle() {
    Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 24.dp, bottom = 10.dp)) {
        Text(
            text = stringResource(R.string.welcome_welcome_wanda),
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, lineHeight = 38.sp),
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = stringResource(R.string.welcome_one_library_one_queue_one),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/** One row of the sources group, before it is drawn. */
private class SetupSource(
    val title: Int,
    val description: Int,
    val icon: ImageVector,
    val configured: Boolean,
    val action: Int,
    val onAction: () -> Unit
)
