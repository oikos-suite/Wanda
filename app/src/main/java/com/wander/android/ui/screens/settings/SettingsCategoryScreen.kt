package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * One page of settings — the rows that used to be one tab of the pager.
 *
 * The bodies are the same `LazyListScope` extensions they always were, unchanged: a tab and a page
 * are the same list of rows, and the only thing that differs is how you arrive at it. The frame
 * around them, bar and insets, is [SettingsPageFrame]'s.
 */
@Composable
internal fun SettingsCategoryScreen(
    category: SettingsCategory,
    contentPadding: PaddingValues,
    /** A list item key to bring into view on arrival — see [SettingsSearchEntry.focusKey]. */
    focusKey: String? = null,
    onBack: () -> Unit,
    onNavidromeLogin: () -> Unit,
    onYouTubeLogin: () -> Unit,
    onDeezerLogin: () -> Unit = {},
    onOpenImport: () -> Unit,
    onOpenMergePreview: () -> Unit,
    onOpenBugReport: () -> Unit,
    onOpenReplay: () -> Unit,
    onOpenFingerprints: () -> Unit,
    onCustomizeHome: () -> Unit
) {
    val host = rememberSettingsHost(
        SettingsNavigation(
            onNavidromeLogin = onNavidromeLogin,
            onYouTubeLogin = onYouTubeLogin,
            onDeezerLogin = onDeezerLogin,
            onOpenImport = onOpenImport,
            onOpenMergePreview = onOpenMergePreview,
            onOpenBugReport = onOpenBugReport,
            onOpenReplay = onOpenReplay,
            onOpenFingerprints = onOpenFingerprints,
            onCustomizeHome = onCustomizeHome
        )
    )

    val listState = rememberLazyListState()
    ScrollToItemOnce(listState, focusKey)

    SettingsPageFrame(
        title = stringResource(category.label),
        contentPadding = contentPadding,
        onBack = onBack,
        listState = listState
    ) {
        when (category) {
            SettingsCategory.CONNECTIONS -> connectionsTab(host.state, host.actions)
            SettingsCategory.SYNC -> syncTab(host.state, host.actions, host.devices)
            SettingsCategory.APPEARANCE -> appearanceTab(host.state, host.actions)
            SettingsCategory.PLAYBACK -> playbackStorageTab(host.state, host.actions)
            SettingsCategory.EXTERNAL -> externalTab(host.state, host.actions)
            SettingsCategory.PRIVACY -> privacyTab(host.state, host.actions)
            SettingsCategory.ABOUT -> aboutTab(host.state, host.actions)
        }
    }
}
