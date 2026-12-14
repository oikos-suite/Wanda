package com.wander.android.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Asked before anything that throws something away: a playlist, a downloaded file, a friend, a
 * session. Every such action is one tap from a row or a menu the user is otherwise just reading,
 * and none of them can be taken back by tapping again.
 *
 * A sheet rather than a dialog, rising from where the thumb already is, the way every other choice
 * in the app arrives. A menu that asks one of its own actions keeps the question in itself instead,
 * through [ConfirmInPlace].
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) = ConfirmDialog(ConfirmRequest(title, message, confirmLabel, onConfirm), onDismiss)

/** A destructive action waiting on [ConfirmDialog]: what to ask, and what to do on a yes. */
class ConfirmRequest(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val onConfirm: () -> Unit,
    /** The badge over the question: what kind of act this is. */
    val icon: ImageVector = Icons.Rounded.PriorityHigh
)

@Composable
fun ConfirmDialog(request: ConfirmRequest, onDismiss: () -> Unit) {
    WandaSheet(onDismissRequest = onDismiss) { animatedDismiss ->
        ConfirmSheetContent(
            request = request,
            onCancel = animatedDismiss,
            onConfirm = {
                request.onConfirm()
                animatedDismiss()
            }
        )
    }
}

/**
 * Holds at most one pending [ConfirmRequest] and shows its sheet, for a screen with several
 * destructive buttons: each one calls [ask] instead of acting.
 */
class ConfirmState internal constructor() {
    internal var pending by mutableStateOf<ConfirmRequest?>(null)

    fun ask(request: ConfirmRequest) {
        pending = request
    }
}

@Composable
fun rememberConfirmState(): ConfirmState {
    val state = remember { ConfirmState() }
    state.pending?.let { request -> ConfirmDialog(request, onDismiss = { state.pending = null }) }
    return state
}
