package com.wander.android.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.lerp
import com.wander.android.ui.theme.CoverTintedTheme
import com.wander.android.ui.theme.LocalDarkTheme
import com.wander.android.ui.theme.rememberCoverSeedColor
import com.wander.android.ui.theme.untintedColorScheme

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
    // No crossfades: the sheet is rising, and a theme crossfading under it recomposed the whole
    // menu every frame of the rise, the first time a cover's menu opened. The glow at the top still
    // eases into the colour, which costs only a redraw.
    val seed = rememberCoverSeedColor(artworkUrl, crossfade = false)
    CoverTintedTheme(
        seedColor = seed,
        base = MaterialTheme.colorScheme,
        dark = LocalDarkTheme.current,
        // Inherited: an AMOLED app keeps its black sheet under the tint.
        amoled = false,
        crossfade = false
    ) {
        // Darker and quieter than the tinted surfaces on it: the untinted surface with a hint of
        // the cover, so the glow at the top carries the colour and the buttons stand out.
        val base = untintedColorScheme().surfaceContainerLow
        WandaSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            containerColor = seed?.let { lerp(base, it.copy(alpha = 1f), SURFACE_HINT) } ?: base,
            // Until the cover's colour is known, and for a cover with none, the theme's own glows.
            glow = seed ?: MaterialTheme.colorScheme.primary,
            content = content
        )
    }
}

/** How much of the cover's colour the sheet's own surface takes. */
private const val SURFACE_HINT = 0.05f
