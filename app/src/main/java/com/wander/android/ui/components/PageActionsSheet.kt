package com.wander.android.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * What a page's own buttons leave out, behind their last one: the page's cover and name over
 * [actions], laid out as every other menu. Each closes the sheet as it runs.
 */
@Composable
internal fun PageActionsSheet(
    artworkUrl: String?,
    title: String,
    subtitle: String,
    actions: List<MenuAction>,
    onDismiss: () -> Unit
) {
    CoverTintedSheet(artworkUrl = artworkUrl, onDismissRequest = onDismiss) { animatedDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            SheetHeader(artworkUrl = artworkUrl, title = title, subtitle = subtitle)
            ActionButtonGroup(
                actions.map { action ->
                    MenuAction(
                        action.icon,
                        action.label,
                        action.emphasis,
                        action.selected,
                        action.caption,
                        action.detail
                    ) {
                        action.onClick()
                        animatedDismiss()
                    }
                }
            )
        }
    }
}
