package com.wander.android.ui.screens.home.bridge

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Home with bridges: its tracks can be carried onto one another ([bridgeEnd]), the carried cover is
 * drawn over everything, and dropping it opens the bridge radio between the two. [onLift] runs as
 * a cover comes away under the finger, for Home to let go of the menu the long press opened.
 */
@Composable
internal fun HomeBridge(
    onLift: () -> Unit,
    viewModel: BridgeViewModel = hiltViewModel(),
    content: @Composable () -> Unit
) {
    val lift by rememberUpdatedState(onLift)
    val drag = remember(viewModel) { BridgeDrag(onLift = { lift() }, onBridge = viewModel::open) }
    val sheet by viewModel.sheet.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalBridgeDrag provides drag) {
        Box(Modifier.fillMaxSize()) {
            content()
            BridgeDragLayer(drag)
        }
    }
    sheet?.let { BridgeSheet(state = it, onPlay = viewModel::play, onDismiss = viewModel::dismiss) }
}
