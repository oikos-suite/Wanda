package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wander.android.BuildConfig
import com.wander.android.R
import com.wander.android.ui.components.GroupedCard
import com.wander.android.ui.components.SearchField

/**
 * The settings hub: the search field, then one row per page, the pages that go together in one group.
 *
 * Deliberately free of plumbing. The ViewModel, the launchers and the confirmation dialogs are what
 * the *pages* need, and assembling them here would mean every visit to the settings paid for an
 * Agro refresh and a YouTube token check before drawing a list of seven labels — see
 * [rememberSettingsHost], which is where that now happens.
 */
@Composable
internal fun SettingsScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    /** The page to open, and the list item on it to bring into view — null for the top. */
    onOpenCategory: (SettingsCategory, String?) -> Unit
) {
    // Saved, so coming back from a page opened from the results lands on the same results.
    var query by rememberSaveable { mutableStateOf("") }

    SettingsPageFrame(
        title = stringResource(R.string.nav_settings),
        contentPadding = contentPadding,
        onBack = onBack
    ) {
        item(key = "search") {
            SearchField(
                query = query,
                onQueryChange = { query = it },
                hint = stringResource(R.string.settings_search_hint),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        if (query.isNotBlank()) {
            settingsSearchResults(query) { entry -> onOpenCategory(entry.category, entry.focusKey) }
        } else {
            items(Groups, key = { "group-${it.first().name}" }) { group ->
                GroupedCard(
                    items = group.map { category ->
                        { SettingsCategoryRow(category) { onOpenCategory(category, null) } }
                    }
                )
            }
            item(key = "version") {
                Text(
                    text = stringResource(R.string.settings_app_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                )
            }
        }
    }
}

/** What Wanda is connected to, then how it looks and plays, then what is set once. */
private val Groups = listOf(
    listOf(SettingsCategory.CONNECTIONS, SettingsCategory.SYNC),
    listOf(SettingsCategory.APPEARANCE, SettingsCategory.PLAYBACK),
    listOf(SettingsCategory.EXTERNAL, SettingsCategory.PRIVACY, SettingsCategory.ABOUT)
)
