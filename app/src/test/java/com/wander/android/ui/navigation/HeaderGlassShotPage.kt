package com.wander.android.ui.navigation

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.NoticeKind
import com.wander.android.ui.components.NoticeVisuals
import com.wander.android.ui.components.SubPageHeader
import com.wander.android.ui.components.SubPageLayout
import com.wander.android.ui.components.WandaNoticeHost
import com.wander.android.ui.components.rememberGlass
import com.wander.android.ui.components.shellGlassSource
import com.wander.android.ui.theme.WanderTheme
import kotlinx.coroutines.flow.first

/**
 * A pushed page, the history's header over bright covers, scrolling under its header; a notice
 * then drops in over it from the shell. With [glass] off, the lifted bar and the notice are solid,
 * as before. The rows are stand-ins: the real log needs a database.
 */
@Composable
internal fun HeaderGlassShotPage(glass: Boolean) {
    WanderTheme(dynamicColor = false, darkTheme = false) {
        CompositionLocalProvider(LocalGlass provides rememberGlass(glass)) {
            val list = rememberLazyListState()
            val notices = remember { SnackbarHostState() }
            LaunchedEffect(Unit) { list.animateScrollBy(SCROLL_PX, tween(SCROLL_MS, easing = LinearEasing)) }
            LaunchedEffect(Unit) {
                snapshotFlow { list.firstVisibleItemIndex }.first { it >= NOTICE_AT_ROW }
                notices.showSnackbar(NoticeVisuals("1 titre ajouté à la file d’attente", NoticeKind.DONE))
            }
            Box(Modifier.fillMaxSize()) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize().shellGlassSource()
                ) {
                    SubPageLayout(
                        insets = PaddingValues(),
                        modifier = Modifier.fillMaxSize(),
                        header = { SubPageHeader("Historique", onBack = {}, lifted = list.canScrollBackward) }
                    ) { top ->
                        LazyColumn(
                            state = list,
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = top, bottom = 48.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(SHOT_ROWS + SHOT_ROWS) { (title, artist, colors) -> ShotRow(title, artist, colors) }
                        }
                    }
                }
                WandaNoticeHost(notices, Modifier.align(Alignment.TopCenter), glass = LocalGlass.current)
            }
        }
    }
}

private const val SCROLL_PX = 2600f
private const val SCROLL_MS = 4000
private const val NOTICE_AT_ROW = 5
