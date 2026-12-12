package com.wander.android.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.wander.android.ui.theme.CoverTintedTheme
import com.wander.android.ui.theme.LocalDarkTheme
import com.wander.android.ui.theme.rememberCoverSeedColor

/** Whether menus take their colours from the cover they are about: the cover colours setting. */
internal val LocalMenuCoverTint = staticCompositionLocalOf { false }

/**
 * A menu about one cover — a track, an album, a playlist — in that cover's colours: the whole
 * sheet re-tinted from it, as the player is, and a glow of it at the sheet's top. Without the
 * cover colours setting ([LocalMenuCoverTint]) it is a plain [WandaSheet].
 */
@Composable
internal fun CoverTintedSheet(
    artworkUrl: String?,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.(animatedDismiss: () -> Unit) -> Unit
) {
    if (!LocalMenuCoverTint.current) {
        WandaSheet(onDismissRequest = onDismissRequest, sheetState = sheetState, content = content)
        return
    }
    val seed = rememberCoverSeedColor(artworkUrl)
    CoverTintedTheme(
        seedColor = seed,
        base = MaterialTheme.colorScheme,
        dark = LocalDarkTheme.current,
        // Inherited: an AMOLED app keeps its black sheet under the tint.
        amoled = false
    ) {
        WandaSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            // Until the cover's colour is known, and for a cover with none, the theme's own glows.
            glow = seed ?: MaterialTheme.colorScheme.primary,
            content = content
        )
    }
}
