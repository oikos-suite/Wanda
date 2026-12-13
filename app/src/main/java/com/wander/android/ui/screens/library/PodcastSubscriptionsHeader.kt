package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.HeaderActions
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.SubPageHeader

/** What the subscriptions header can do; Refresh and the OPML pair live behind its "More". */
internal class PodcastHeaderCallbacks(
    val onBack: () -> Unit,
    val onSearch: () -> Unit,
    val onAdd: () -> Unit,
    val onRefresh: () -> Unit,
    val onImport: () -> Unit,
    val onExport: () -> Unit
)

/**
 * "Podcasts" with how many are followed, and Search / Add / More as one connected group, the
 * header every pushed page now has. Refresh and OPML import and export fold into More.
 */
@Composable
internal fun PodcastSubscriptionsHeader(count: Int?, busy: Boolean, callbacks: PodcastHeaderCallbacks) {
    var menuOpen by remember { mutableStateOf(false) }
    SubPageHeader(
        title = stringResource(R.string.podcasts_title),
        onBack = callbacks.onBack,
        subtitle = count?.let { pluralStringResource(R.plurals.podcasts_subscription_count, it, it) }
    ) {
        Box {
            HeaderActions(
                listOf(
                    MenuAction(
                        Icons.Rounded.Search,
                        stringResource(R.string.podcasts_search_title),
                        onClick = callbacks.onSearch
                    ),
                    MenuAction(
                        Icons.Rounded.Add,
                        stringResource(R.string.podcasts_add),
                        emphasis = ActionEmphasis.PRIMARY,
                        onClick = callbacks.onAdd
                    ),
                    MenuAction(
                        Icons.Rounded.MoreHoriz,
                        stringResource(R.string.podcasts_more),
                        onClick = { menuOpen = true }
                    )
                )
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.podcasts_refresh)) },
                    enabled = !busy,
                    onClick = {
                        menuOpen = false
                        callbacks.onRefresh()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.podcasts_import_opml)) },
                    onClick = {
                        menuOpen = false
                        callbacks.onImport()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.podcasts_export_opml)) },
                    onClick = {
                        menuOpen = false
                        callbacks.onExport()
                    }
                )
            }
        }
    }
}
