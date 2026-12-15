package com.wander.android.ui.navigation

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.player.PlayerSheet
import com.wander.android.ui.components.player.SheetDock
import com.wander.android.ui.components.player.rememberPlayerSheetState
import com.wander.android.ui.components.rememberGlass
import com.wander.android.ui.components.shellGlassSource
import com.wander.android.ui.theme.WanderTheme

/**
 * A light Home-like page of bright covers scrolling under the real dock and the real player sheet,
 * docked. With [glass] off, the two cards are solid, as before. The strip's own content is a
 * plain stand-in (cover, title, artist): the real one needs a running player.
 */
@Composable
internal fun DockGlassShotPage(glass: Boolean) {
    WanderTheme(dynamicColor = false, darkTheme = false) {
        CompositionLocalProvider(LocalGlass provides rememberGlass(glass)) {
            Box(Modifier.fillMaxSize()) {
                ScrollingCovers(Modifier.fillMaxSize().shellGlassSource())
                WanderDock(
                    currentRoute = null,
                    query = "",
                    items = DockItem.Default,
                    onOpenItem = {},
                    onOpenLibrary = {},
                    onQueryChange = {},
                    onListen = {},
                    onSearchFocusChanged = {},
                    pairedWithMiniPlayer = true,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = BOTTOM_INSET)
                )
                PlayerSheet(
                    sheetState = rememberPlayerSheetState(),
                    dock = SheetDock(
                        bottomInset = BOTTOM_INSET + DockRowHeight + 5.dp,
                        pairedWithDockRow = true
                    ),
                    isVisible = true
                ) { _, _, _ -> StripStandIn() }
            }
        }
    }
}

@Composable
private fun ScrollingCovers(modifier: Modifier) {
    val list = rememberLazyListState()
    LaunchedEffect(Unit) { list.animateScrollBy(SCROLL_PX, tween(SCROLL_MS, easing = LinearEasing)) }
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier) {
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 260.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Bonsoir", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            }
            items(SHOT_ROWS) { (title, artist, colors) -> ShotRow(title, artist, colors) }
        }
    }
}

/** A bright cover, a title and an artist: what the films scroll under the glass. */
@Composable
internal fun ShotRow(title: String, artist: String, colors: List<Color>) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(colors))
        )
        Column(Modifier.padding(start = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(artist, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun StripStandIn() {
    Row(
        modifier = Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.width(132.dp).fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(Color(0xFFFF6B6B), Color(0x00F7B733))))
        )
        Column(Modifier.weight(1f)) {
            Text("Nuit claire", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Lune Rousse", style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.width(16.dp))
    }
}

private val BOTTOM_INSET = 24.dp
private const val SCROLL_PX = 2600f
private const val SCROLL_MS = 4000

internal val SHOT_ROWS = listOf(
    Triple("Plage de nuit", "Lune Rousse", listOf(Color(0xFFFF9A8B), Color(0xFFFF6A88))),
    Triple("Ciel de craie", "Les Arpents", listOf(Color(0xFF4FACFE), Color(0xFF00F2FE))),
    Triple("Le grand bleu", "Inès Malo", listOf(Color(0xFF0F2027), Color(0xFF2C5364))),
    Triple("Orage d’été", "Août Club", listOf(Color(0xFFF7971E), Color(0xFFFFD200))),
    Triple("Minuit passé", "Dorian K.", listOf(Color(0xFF7F00FF), Color(0xFFE100FF))),
    Triple("Herbes hautes", "Fougère", listOf(Color(0xFF11998E), Color(0xFF38EF7D))),
    Triple("Vitres", "Sel", listOf(Color(0xFFEE0979), Color(0xFFFF6A00))),
    Triple("Retour", "Lune Rousse", listOf(Color(0xFF3A1C71), Color(0xFFFFAF7B))),
    Triple("Novembre", "Les Arpents", listOf(Color(0xFFC94B4B), Color(0xFF4B134F))),
    Triple("Marée basse", "Les Arpents", listOf(Color(0xFF00C6FF), Color(0xFF0072FF))),
    Triple("Fougère", "Inès Malo", listOf(Color(0xFF56AB2F), Color(0xFFD4FC79))),
    Triple("Hiver 98", "Dorian K.", listOf(Color(0xFF8E2DE2), Color(0xFFFF6FD8))),
    Triple("Sel", "Août Club", listOf(Color(0xFFF12711), Color(0xFFF5AF19))),
    Triple("Nuit claire", "Lune Rousse", listOf(Color(0xFFFF6B6B), Color(0xFFF7B733))),
    Triple("Mix du soir", "Wanda", listOf(Color(0xFF6D5DF6), Color(0xFFE8577D))),
    Triple("Découvertes", "Wanda", listOf(Color(0xFF00A3A3), Color(0xFFB4F8C8))),
    Triple("Énergie", "Wanda", listOf(Color(0xFFFB923C), Color(0xFFF43F5E))),
    Triple("Mix calme", "Wanda", listOf(Color(0xFFFFB1C3), Color(0xFFC4BFFF))),
    Triple("Plage de nuit", "Lune Rousse", listOf(Color(0xFFFF9A8B), Color(0xFFFF6A88))),
    Triple("Ciel de craie", "Les Arpents", listOf(Color(0xFF4FACFE), Color(0xFF00F2FE))),
    Triple("Orage d’été", "Août Club", listOf(Color(0xFFF7971E), Color(0xFFFFD200))),
    Triple("Minuit passé", "Dorian K.", listOf(Color(0xFF7F00FF), Color(0xFFE100FF))),
    Triple("Vitres", "Sel", listOf(Color(0xFFEE0979), Color(0xFFFF6A00))),
    Triple("Herbes hautes", "Fougère", listOf(Color(0xFF11998E), Color(0xFF38EF7D)))
)
