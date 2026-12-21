package com.wander.android.ui.screens.player.lyrics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Where the page of lines is: on the line being sung, or wherever a finger has dragged it. Letting
 * go lands on the nearest line and plays from there.
 */
@Stable
internal class LyricsRoll(
    private val sung: State<Int>,
    private val scope: CoroutineScope,
    private val glide: DecayAnimationSpec<Float>,
    private val onLand: (line: Int) -> Unit
) {
    private val page = Animatable(sung.value.toFloat())

    /** The line in the middle, as a fraction between two while it moves; read it while drawing. */
    val at: Float get() = page.value

    var isDragged by mutableStateOf(false)
        private set

    /** The line just picked, until the player says it is there. */
    private var landing by mutableStateOf<Int?>(null)

    /** The page belongs to the finger, or is still on its way to where the finger sent it. */
    val isTaken: Boolean get() = isDragged || landing != null

    /** The line to be on. */
    val line: Int by derivedStateOf { if (isDragged) page.value.roundToInt() else landing ?: sung.value }

    fun grab() {
        isDragged = true
    }

    fun dragBy(sheet: LyricSheet, distance: Float) {
        // Read as it is applied: several of these can arrive within one frame.
        scope.launch { page.snapTo(sheet.dragged(page.value, distance)) }
    }

    fun release(sheet: LyricSheet, velocity: Float) {
        land(sheet, sheet.dragged(page.value, glide.calculateTargetValue(0f, velocity)).roundToInt())
        isDragged = false
    }

    fun land(sheet: LyricSheet, line: Int) {
        val picked = line.coerceIn(sheet.lines.indices)
        landing = picked
        onLand(picked)
    }

    suspend fun rollTo(line: Int, spec: AnimationSpec<Float>?) {
        if (spec == null) page.snapTo(line.toFloat()) else page.animateTo(line.toFloat(), spec)
    }

    /** Holds the picked line until the player reports it, so the page never starts back first. */
    suspend fun waitForPlayer() {
        val picked = landing ?: return
        withTimeoutOrNull(PLAYER_ANSWERS_MS) { snapshotFlow { sung.value }.first { it == picked } }
        landing = null
    }

    private companion object {
        const val PLAYER_ANSWERS_MS = 1_500L
    }
}

/** [isSeen] is whether anyone would see the page roll; until then it goes straight to the line. */
@Composable
internal fun rememberLyricsRoll(sung: State<Int>, isSeen: () -> Boolean, onLand: (line: Int) -> Unit): LyricsRoll {
    val scope = rememberCoroutineScope()
    val glide = rememberSplineBasedDecay<Float>()
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val land by rememberUpdatedState(onLand)
    val roll = remember(sung, scope, glide) { LyricsRoll(sung, scope, glide) { land(it) } }
    LaunchedEffect(roll, roll.line, roll.isDragged) {
        if (!roll.isDragged) roll.rollTo(roll.line, spec.takeIf { isSeen() })
    }
    LaunchedEffect(roll, roll.isTaken, roll.isDragged) {
        if (!roll.isDragged) roll.waitForPlayer()
    }
    return roll
}

/** 1 while a finger has the page: every line is then sharp and lit, to be read and picked. */
@Composable
internal fun LyricsRoll.loosened(): State<Float> = animateFloatAsState(
    targetValue = if (isTaken) 1f else 0f,
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "lyricsLoosened"
)
