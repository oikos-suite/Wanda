package com.wander.android.ui.screens.queue

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Whether the queue is drawn as the evening's timeline rather than as a list, and the way between. */
@Stable
internal class EveningView(
    shown: MutableState<Boolean>,
    private val scope: CoroutineScope,
    private val spec: AnimationSpec<Float>
) {
    var isShown by shown
        private set
    private val drawn = Animatable(if (shown.value) 1f else 0f)

    /** 0 where the list has its rows, 1 where the timeline has its blocks. */
    val progress: Float get() = drawn.value

    fun toggle() = if (isShown) hide() else show()

    fun show() {
        isShown = true
        scope.launch { drawn.animateTo(1f, spec) }
    }

    fun hide() {
        scope.launch {
            drawn.animateTo(0f, spec)
            isShown = false
        }
    }
}

@Composable
internal fun rememberEveningView(): EveningView {
    val shown = rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    return remember(shown, scope, spec) { EveningView(shown, scope, spec) }
}
