package com.wander.android.ui.screens.library.soundmap

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.database.dao.SoundMapRow
import com.wander.android.data.soundmap.SoundMapLayout
import com.wander.android.data.soundmap.SoundMapPoint
import com.wander.android.ui.components.GestureShotTracks
import com.wander.android.ui.screens.library.LibraryTab
import com.wander.android.ui.screens.library.LibraryView
import com.wander.android.ui.screens.library.LibraryViewToggle
import com.wander.android.ui.screens.library.views
import com.wander.android.ui.theme.WanderTheme
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The Tracks section in its map view, as the page lays it out under the library's tabs: the count
 * and the List / Map toggle, then the real map, card and buttons over a library of [MAP_SONGS]
 * songs. The finger's preview and radio follow the view model's timings, without a player.
 * [mapArea] gets where the map content sits, to aim the finger at.
 */
@Composable
internal fun SoundMapShotPage(mapArea: MutableState<Rect?>) {
    WanderTheme(dynamicColor = false, darkTheme = true) {
        val points = remember { shotPoints() }
        val pick = remember { mutableStateOf<SoundMapPick?>(null) }
        val scope = rememberCoroutineScope()
        val hovering = remember { mutableStateOf<Job?>(null) }
        val hover: (Int) -> Unit = { index ->
            if (index != pick.value?.index) {
                val heard = pick.value?.mode == SoundMapPick.Mode.PREVIEW
                val track = trackFor(points[index].trackId)
                hovering.value?.cancel()
                val mode = if (heard) SoundMapPick.Mode.PREVIEW else SoundMapPick.Mode.CHOSEN
                pick.value = SoundMapPick(index, track, mode)
                hovering.value = scope.launch {
                    delay(if (heard) SWITCH_MS else PREVIEW_MS)
                    pick.value = pick.value?.copy(mode = SoundMapPick.Mode.PREVIEW)
                }
            }
        }
        val release: () -> Unit = {
            hovering.value?.cancel()
            pick.value = pick.value?.copy(mode = SoundMapPick.Mode.RADIO, others = RADIO_SIZE - 1)
        }
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(top = 16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.soundmap_count, points.size, points.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    LibraryViewToggle(options = LibraryTab.TRACKS.views, selected = LibraryView.MAP, onSelect = {})
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { mapArea.value = it.boundsInWindow() }
                ) {
                    SoundMapContent(
                        points = points,
                        pick = pick.value,
                        gestures = SoundMapGestures(hover, release, cancel = { hovering.value?.cancel() }),
                        onPlay = {},
                        onRadio = release,
                        contentPadding = PaddingValues(bottom = 24.dp)
                    )
                }
            }
        }
    }
}

private fun trackFor(id: String) = GestureShotTracks.first { it.id == id }

/**
 * A library of [MAP_SONGS] songs with tempo, energy and keys drawn at random, the same every run,
 * placed by the app's own layout. Each song wears one of the film covers.
 */
private fun shotPoints(): List<SoundMapPoint> {
    val random = Random(SEED)
    return SoundMapLayout.place(
        List(MAP_SONGS) { index ->
            val angle = random.nextInt(KEYS) * 2 * Math.PI / KEYS
            val clear = if (random.nextInt(ATONAL_ONE_IN) == 0) 0f else 0.4f + 0.6f * random.nextFloat()
            SoundMapRow(
                trackId = GestureShotTracks[index % GestureShotTracks.size].id,
                tempo = random.nextFloat(),
                energy = random.nextFloat(),
                keyX = (cos(angle) * clear).toFloat(),
                keyY = (sin(angle) * clear).toFloat()
            )
        }
    )
}

private const val MAP_SONGS = 160
private const val SEED = 7L
private const val KEYS = 12
private const val ATONAL_ONE_IN = 7
private const val PREVIEW_MS = 350L
private const val SWITCH_MS = 250L
private const val RADIO_SIZE = 25
