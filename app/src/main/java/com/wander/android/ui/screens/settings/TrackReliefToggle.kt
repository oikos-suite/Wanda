package com.wander.android.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.ui.screens.player.relief.TrackReliefViewModel

/**
 * The switch for the track relief. Off by default: turned on, every track without a shape is
 * decoded for one on the fingerprint sweep's own terms (charging, on Wi-Fi), and the playing track
 * as soon as it plays.
 */
@Composable
internal fun TrackReliefToggle() {
    val viewModel: TrackReliefViewModel = hiltViewModel()
    val on by viewModel.enabled.collectAsStateWithLifecycle()
    SettingsToggle(
        title = stringResource(R.string.settings_track_relief),
        subtitle = stringResource(R.string.settings_track_relief_sub),
        checked = on,
        onCheckedChange = viewModel::setEnabled,
        icon = Icons.Rounded.GraphicEq
    )
}
