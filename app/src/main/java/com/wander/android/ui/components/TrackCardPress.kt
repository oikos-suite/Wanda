package com.wander.android.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Indication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.wander.android.R

/**
 * A track card's tap and long press. The long press reports the card's cover to [lift] — the
 * caller marks that cover with [menuCover] — with [face], the cover as it looks at rest, for the
 * menu to fly into its sheet, just before [onLongPress] asks for the menu.
 *
 * Placed where the card's `combinedClickable` was, answering the press the same way: with
 * [indication], or with nothing but the card's own shrink.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.trackCardPress(
    lift: RowLift,
    interactionSource: MutableInteractionSource?,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    indication: Indication? = null,
    face: @Composable () -> Unit
): Modifier = combinedClickable(
    interactionSource = interactionSource,
    indication = indication,
    onClick = onClick,
    onLongClickLabel = stringResource(R.string.common_more_options),
    onLongClick = onLongPress?.let { open ->
        {
            lift.report(face)
            open()
        }
    }
)
