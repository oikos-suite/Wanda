package com.wander.android.ui.screens.settings

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.wander.android.ui.components.NoIndication
import com.wander.android.ui.components.glassSource
import com.wander.android.ui.components.listInset
import com.wander.android.ui.components.pageGlow
import com.wander.android.ui.components.rememberPageGlass

/**
 * A settings screen, the hub or a page, in the Oikos design system's frame: the [SettingsPageBar]
 * with [title], a [glow] at the top of the page that scrolls away with it, and the list, which runs
 * on under the bar so the rows scrolling away show through its glass.
 *
 * The bar takes the top inset and the list takes the bottom, as on every other screen with a bar
 * over a scroll — see `ScreenInsets`. Doing it here rather than in each page body is the point: a
 * rule each new page had to remember is a rule that gets forgotten, and this app has shipped a back
 * arrow behind the clock before.
 */
@Composable
internal fun SettingsPageFrame(
    title: String,
    glow: Color,
    contentPadding: PaddingValues,
    onBack: (() -> Unit)?,
    listState: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pageGlass = rememberPageGlass()
    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { SettingsPageBar(title, listState, scrollBehavior, pageGlass, contentPadding, onBack) }
    ) { bar ->
        // No ripple on the settings rows and tiles: they already sink and round off under the
        // finger, and the water-drop wave on top of that was one effect too many.
        CompositionLocalProvider(LocalIndication provides NoIndication) {
            Box(Modifier.fillMaxSize().pageGlow(listState, glow).glassSource(pageGlass)) {
                LazyColumn(
                    state = listState,
                    contentPadding = contentPadding.listInset(top = bar.calculateTopPadding()),
                    modifier = Modifier.fillMaxSize(),
                    content = content
                )
            }
        }
    }
}
