package com.wander.android.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Every dialog in the app: Material's own, coming up out of slightly smaller and lower on the
 * theme's spring ([riseIn]) instead of being there from one frame to the next.
 *
 * For a form or a notice that needs an answer. A question before something is lost for good is
 * [ConfirmDialog], and a list of things to do is a [WandaSheet].
 */
@Composable
fun WandaDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null
) = AlertDialog(
    onDismissRequest = onDismissRequest,
    confirmButton = confirmButton,
    modifier = modifier.riseIn(delayMillis = 0L, rise = 24.dp, from = 0.92f),
    dismissButton = dismissButton,
    icon = icon,
    title = title,
    text = text
)
