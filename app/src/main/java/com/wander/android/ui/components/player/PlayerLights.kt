package com.wander.android.ui.components.player

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.ui.screens.player.NowPlayingViewModel
import com.wander.android.ui.theme.CoverLights
import com.wander.android.ui.theme.rememberCoverLights

/** What the lyrics are lit by: read off the cover while the player is out, so they open already lit. */
@Composable
internal fun rememberPlayerLights(coverUrl: String?): CoverLights {
    val viewModel: NowPlayingViewModel = hiltViewModel()
    val isLitByCover by viewModel.isCoverArtThemeEnabled.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    return rememberCoverLights(
        url = coverUrl.takeIf { isLitByCover },
        fallback = remember(scheme) {
            listOf(scheme.primaryContainer, scheme.tertiaryContainer, scheme.primary, scheme.secondaryContainer)
        }
    )
}
