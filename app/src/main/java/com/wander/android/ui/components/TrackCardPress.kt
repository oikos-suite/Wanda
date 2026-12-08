package com.wander.android.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Indication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack

/**
 * A track card's tap and long press, the long press lifting the card into the arc menu as a row's
 * does ([TrackMenuAnchor]): the card reports itself with [copy] — its own face at rest, which the
 * menu lifts in its place — just before [onLongPress] asks for the menu. [pressScale] is how far
 * the card has shrunk under the finger at that moment, which the copy undoes as the finger lifts.
 *
 * Placed where the card's `combinedClickable` was, inside its press scale, and answering the press
 * the same way: with [indication], or with nothing but the card's own shrink.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.trackCardPress(
    track: UnifiedTrack,
    interactionSource: MutableInteractionSource?,
    pressScale: () -> Float,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    indication: Indication? = null,
    copy: @Composable () -> Unit
): Modifier {
    val lift = rememberRowLift(track.menuKey)
    return liftable(lift).combinedClickable(
        interactionSource = interactionSource,
        indication = indication,
        onClick = onClick,
        onLongClickLabel = stringResource(R.string.common_more_options),
        onLongClick = onLongPress?.let { open ->
            {
                lift.report(pressScale(), copy = copy)
                open()
            }
        }
    )
}
