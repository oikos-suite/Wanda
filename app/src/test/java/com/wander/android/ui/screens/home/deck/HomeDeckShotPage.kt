package com.wander.android.ui.screens.home.deck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.model.shortNameRes
import com.wander.android.data.repository.FreshAlbum
import com.wander.android.data.sources.agro.AgroHandoffState
import com.wander.android.data.sources.agro.AgroHandoffTrack
import com.wander.android.data.sources.agro.FriendJam
import com.wander.android.data.sources.agro.JamMode
import com.wander.android.ui.components.HeaderActions
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.SourceFilterChips
import com.wander.android.ui.components.TrackRow
import com.wander.android.ui.components.pageGlow
import com.wander.android.ui.components.rememberGlass
import com.wander.android.ui.components.shotCover
import com.wander.android.ui.screens.home.HeaderEnd
import com.wander.android.ui.screens.home.HeaderTop
import com.wander.android.ui.screens.home.homeActions
import com.wander.android.ui.theme.WanderTheme

/**
 * Home's stack over a list like Home's, with one card of each kind: the real [HomeDeck], cards and
 * pages, on made-up music. Only the greeting's row is drawn here, since the real one reads which
 * sources answer.
 */
@Composable
internal fun HomeDeckShotPage(dark: Boolean) {
    WanderTheme(dynamicColor = false, darkTheme = dark) {
        CompositionLocalProvider(
            LocalGlass provides rememberGlass(true),
            LocalReplaySummary provides ShotSummary
        ) {
            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                val list = rememberLazyListState()
                val deck = rememberDeckState()
                val mover = rememberDeckMover(deck)
                var cards by remember { mutableStateOf(ShotCards) }
                val actions = remember { ShotActions(onGone = { gone -> cards = cards.filter { it.key != gone } }) }
                val model = HomeDeckModel(cards, deck, mover, actions, DeckBusy(false, false), isShown = true)
                val buttons = homeActions(hasSession = false, onOpenSessions = {}, onOpenSettings = {})
                var header by remember { mutableIntStateOf(0) }
                DeckSync(model)
                Box(Modifier.fillMaxSize().pageGlow(list)) {
                    HomeDeck(
                        model = model,
                        listState = list,
                        contentPadding = ShotInsets,
                        headerHeight = header,
                        gap = 28.dp,
                        pinned = { HeaderActions(buttons, it.padding(top = HeaderTop, end = HeaderEnd)) }
                    ) {
                        LazyColumn(
                            state = list,
                            contentPadding = ShotInsets,
                            verticalArrangement = Arrangement.spacedBy(28.dp)
                        ) {
                            item { ShotGreeting(Modifier.onSizeChanged { header = it.height }) }
                            item { Spacer(Modifier.height((CARD_TOP_ROOM + CARD_HEIGHT).dp)) }
                            item {
                                SourceFilterChips(
                                    sources = listOf(SourceType.NAVIDROME, SourceType.YTMUSIC, SourceType.LOCAL),
                                    selected = null,
                                    onSelect = {},
                                    label = SourceType::shortNameRes
                                )
                            }
                            items(ShotTracks.size * 3) {
                                TrackRow(track = ShotTracks[it % ShotTracks.size], onPlay = {})
                            }
                        }
                    }
                }
            }
        }
    }
}

private class ShotActions(private val onGone: (String) -> Unit) : DeckActions {
    override fun resume(session: AgroHandoffState) = onGone("resume")
    override fun decline(session: AgroHandoffState) = onGone("resume")
    override fun play(card: HomeCard, tracks: List<UnifiedTrack>, index: Int) = Unit
    override fun shuffle(card: HomeCard, tracks: List<UnifiedTrack>) = Unit
    override fun showMenu(track: UnifiedTrack) = Unit
    override fun join(jam: FriendJam) = Unit
    override fun watchReplay(year: Int) = Unit
    override fun hideReplay(year: Int) = onGone("replay")
}

private val ShotInsets = PaddingValues(top = 48.dp, bottom = 96.dp)

internal val ShotTracks = listOf(
    "Ouverture" to "Camille", "Rouge vif" to "Léo", "Marée" to "Manon", "Verdure" to "Yanis",
    "Soleil d’or" to "Camille", "Le départ" to "Inès", "Écho" to "Manon", "Fin d’été" to "Léo", "Coda" to "Inès"
).mapIndexed { i, (title, artist) ->
    UnifiedTrack(
        id = "${i + 1}",
        source = SourceType.NAVIDROME,
        title = title,
        artist = artist,
        durationMs = 214_000L,
        artworkUrl = shotCover("${i + 1}")
    )
}

private val ShotCards = listOf(
    HomeCard.Resume(
        session = AgroHandoffState(
            trackUri = "shot:4",
            trackTitle = "Marée haute",
            artistName = "Manon",
            albumName = null,
            artworkUrl = null,
            positionMs = 81_000L,
            isPlaying = true,
            deviceId = "salon",
            updatedAt = "2026-12-21T20:00:00Z",
            queue = ShotTracks.map { AgroHandoffTrack("shot:${it.id}", it.title, it.artist, null, it.artworkUrl) },
            queueIndex = 2
        ),
        deviceName = "Salon",
        artworkUrl = shotCover("4"),
        durationMs = 255_000L
    ),
    HomeCard.Picks("Écoutes en boucle", ShotTracks),
    HomeCard.LiveJam(
        FriendJam("jam", "Yanis", JamMode.entries.first(), listOf("Yanis", "Inès", "Camille"), "Rouge vif")
    ),
    HomeCard.NewAlbum(
        FreshAlbum(
            albumId = "6",
            title = "Soleil d’or",
            artist = "Camille",
            artworkUrl = shotCover("6"),
            source = SourceType.NAVIDROME,
            addedAt = System.currentTimeMillis(),
            tracks = ShotTracks.map { it.copy(artist = "Camille", artworkUrl = shotCover("6")) }
        )
    ),
    HomeCard.Replay(2026, listOf(180, 220, 160, 300, 340, 280, 420, 510, 390, 460, 530, 310))
)

private val ShotSummary = ReplaySummary.Ready(
    album = ReplaySummary.Top("Soleil d’or", shotCover("6")),
    artist = ReplaySummary.Top("Manon", shotCover("4")),
    track = ReplaySummary.Top("Rouge vif", shotCover("2"))
)
