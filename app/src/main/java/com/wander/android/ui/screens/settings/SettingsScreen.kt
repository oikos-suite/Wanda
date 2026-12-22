package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.SearchField
import com.wander.android.ui.components.largeText
import com.wander.android.ui.components.riseIn
import com.wander.android.ui.components.stagger

/**
 * The settings hub: the search field, then one tile per page.
 *
 * This screen used to *be* the settings — seven tabs in a pager, every row of every section only a
 * swipe away and none of them findable. What it holds now is a title and seven tiles, each with its
 * own tone and two lines saying what is behind it; the rows themselves live on the pages this
 * opens. See [SettingsCategory] for the grouping and [SettingsCategoryScreen] for the pages.
 *
 * Deliberately free of plumbing. The ViewModel, the launchers and the confirmation dialogs are what
 * the *pages* need, and assembling them here would mean every visit to the settings paid for an
 * Agro refresh and a YouTube token check before drawing a list of seven labels — see
 * [rememberSettingsHost], which is where that now happens.
 *
 * Laid out as the Oikos design system lays out a settings home: the pages' frame (without a back
 * arrow, this being a tab, and with the theme's own glow), then the tiles two by two, rising in one
 * after another.
 */
@Composable
internal fun SettingsScreen(
    contentPadding: PaddingValues,
    /** The page to open, and the list item on it to bring into view — null for the top. */
    onOpenCategory: (SettingsCategory, String?) -> Unit
) {
    // Saved, so coming back from a page opened from the results lands on the same results.
    var query by rememberSaveable { mutableStateOf("") }

    // One above the other with large text, where half a screen breaks "Connections" in two.
    val perRow = if (largeText()) 1 else TILES_PER_ROW
    val rows = remember(perRow) { SettingsCategory.entries.chunked(perRow) }

    SettingsPageFrame(
        title = stringResource(R.string.nav_settings),
        glow = MaterialTheme.colorScheme.primary,
        contentPadding = contentPadding,
        onBack = null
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
            itemsIndexed(rows, key = { _, row -> "tiles-${row.first().name}" }) { index, row ->
                TileRow(row, perRow, firstIndex = index * perRow) { onOpenCategory(it, null) }
            }
        }
    }
}

/** One row of the hub's grid: two tiles of the same height, or one and an empty half. */
@Composable
private fun TileRow(
    row: List<SettingsCategory>,
    perRow: Int,
    firstIndex: Int,
    onOpen: (SettingsCategory) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(start = 16.dp, end = 16.dp, top = TileGap),
        horizontalArrangement = Arrangement.spacedBy(TileGap)
    ) {
        row.forEachIndexed { offset, category ->
            SettingsCategoryTile(
                category = category,
                onClick = { onOpen(category) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .riseIn(stagger(firstIndex + offset, step = TILE_STAGGER_MILLIS))
            )
        }
        repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

private const val TILES_PER_ROW = 2
private const val TILE_STAGGER_MILLIS = 25L
private val TileGap = 8.dp
