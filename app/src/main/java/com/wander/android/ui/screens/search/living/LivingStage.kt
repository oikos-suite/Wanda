package com.wander.android.ui.screens.search.living

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.wander.android.data.model.InstantMatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** One match on stage, on its way from where it stood to where the latest letter puts it. */
@Stable
internal class LivingEntry(match: InstantMatch, from: LivingPlace) {
    var match by mutableStateOf(match)
    var rank by mutableIntStateOf(0)
    var isLeaving by mutableStateOf(false)

    val cover = Animatable(from.cover, Rect.VectorConverter)
    val corner = Animatable(from.corner)

    /** 0 a row, 1 the best match's large card. */
    val best = Animatable(if (from.isBest) 1f else 0f)
    val shown = Animatable(0f)
}

/**
 * The matches as they rearrange from one letter to the next. A match that stays moves to its new
 * place; a new one sets out from where its cover already is, and what no longer matches shrinks away.
 */
@Stable
internal class LivingStage(
    private val scope: CoroutineScope,
    private val moves: AnimationSpec<Rect>,
    private val turns: AnimationSpec<Float>,
    private val fades: AnimationSpec<Float>
) {
    val entries = mutableStateListOf<LivingEntry>()

    /** How tall the stage is, on its way to what the matches need. */
    val height = Animatable(0f)

    /** [spotOf] is where a match's cover is on the screen underneath, if it is there. */
    fun show(matches: List<InstantMatch>, places: LivingPlaces, spotOf: (InstantMatch) -> Rect?) {
        val leaving = entries.filter { entry -> matches.none { it.key == entry.match.key } }
        matches.forEachIndexed { rank, match ->
            val place = places[rank]
            val entry = entries.find { it.match.key == match.key }
                ?: LivingEntry(match, startOf(match, place, spotOf)).also(entries::add)
            entry.match = match
            entry.rank = rank
            entry.isLeaving = false
            entry.moveTo(place)
            scope.launch { entry.shown.animateTo(1f, fades) }
        }
        leaving.forEach { entry -> if (!entry.isLeaving) leave(entry, matches, places) }
        val wanted = places.heightOf(matches.size)
        scope.launch { if (height.value == 0f) height.snapTo(wanted) else height.animateTo(wanted, turns) }
    }

    /** A song comes out of its record where that is on stage; anything else from the screen, or in its place. */
    private fun startOf(match: InstantMatch, place: LivingPlace, spotOf: (InstantMatch) -> Rect?): LivingPlace {
        val record = entries.find { it.match is InstantMatch.Record && it.match.albumId == match.albumId }
        val from = record?.cover?.value?.let { inside(it, place.cover) } ?: spotOf(match) ?: return place
        return LivingPlace(from, place.corner, isBest = false)
    }

    private fun leave(entry: LivingEntry, matches: List<InstantMatch>, places: LivingPlaces) {
        entry.isLeaving = true
        val record = matches.indexOfFirst { it is InstantMatch.Record && it.albumId == entry.match.albumId }
        if (record >= 0) {
            val home = inside(places[record].cover, places[1].cover)
            entry.moveTo(LivingPlace(home, places[1].corner, isBest = false))
        }
        scope.launch {
            entry.shown.animateTo(0f, fades)
            // Typed back in before it was gone, it stays.
            if (entry.isLeaving) entries.remove(entry)
        }
    }

    private fun LivingEntry.moveTo(place: LivingPlace) {
        scope.launch { cover.animateTo(place.cover, moves) }
        scope.launch { corner.animateTo(place.corner, turns) }
        scope.launch { best.animateTo(if (place.isBest) 1f else 0f, turns) }
    }

    /** A cover the size of [like], in the middle of [record]'s left half. */
    private fun inside(record: Rect, like: Rect): Rect {
        val side = minOf(like.minDimension, record.minDimension)
        val inset = (record.minDimension - side) / 2
        return Rect(Offset(record.left + inset, record.top + (record.height - side) / 2), Size(side, side))
    }
}
