package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.headerInset
import com.wander.android.ui.components.nestedListInset
import com.wander.android.ui.components.rememberShelfEntranceScale
import com.wander.android.ui.components.staticPageGlow

/**
 * The settings hub: one list of places to go.
 *
 * This screen used to *be* the settings — seven tabs in a pager, every row of every section only a
 * swipe away and none of them findable. What it holds now is a title and seven rows, each with its
 * own colour and a sentence saying what is behind it; the rows themselves live on the pages this
 * opens. See [SettingsCategory] for the grouping and [SettingsCategoryScreen] for the pages.
 *
 * Deliberately free of plumbing. The ViewModel, the launchers and the confirmation dialogs are what
 * the *pages* need, and assembling them here would mean every visit to the settings paid for an
 * Agro refresh and a YouTube token check before drawing a list of seven labels — see
 * [rememberSettingsHost], which is where that now happens.
 *
 * The title reads the same as Library's own header — `headlineLarge` over the page's glow — and the
 * categories are one group of rows in the settings pages' language, each with a chevron.
 */
@Composable
internal fun SettingsScreen(
    contentPadding: PaddingValues,
    /** The page to open, and the list item on it to bring into view — null for the top. */
    onOpenCategory: (SettingsCategory, String?) -> Unit
) {
    val listState = rememberLazyListState()
    // Saved, so coming back from a page opened from the results lands on the same results.
    var query by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().staticPageGlow().padding(contentPadding.headerInset())) {
        Text(
            text = stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
        )

        LazyColumn(
            state = listState,
            contentPadding = contentPadding.nestedListInset(),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "search") { SettingsSearchField(query = query, onQueryChange = { query = it }) }

            if (query.isNotBlank()) {
                settingsSearchResults(query) { entry -> onOpenCategory(entry.category, entry.focusKey) }
            } else {
                itemsIndexed(
                    SettingsCategory.entries,
                    key = { _, entry -> "category-${entry.name}" }
                ) { index, category ->
                    SettingsCategoryRow(
                        category = category,
                        index = index,
                        count = SettingsCategory.entries.size,
                        onClick = { onOpenCategory(category, null) },
                        modifier = Modifier.scale(rememberShelfEntranceScale(index))
                    )
                }
            }
        }
    }
}
