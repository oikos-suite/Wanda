package com.wander.android.ui.components

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.sources.navidrome.home.HomeSaved

/** Says that a home address was saved but is not in use, why, and what to do about it. */
@Composable
internal fun HomeAddressNotice(saved: HomeSaved, onDismiss: () -> Unit) = WandaDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.home_address_saved_title)) },
    text = {
        Text(
            stringResource(
                if (saved == HomeSaved.ACCOUNT_REFUSED) {
                    R.string.home_address_saved_refused
                } else {
                    R.string.home_address_saved_silent
                }
            )
        )
    },
    confirmButton = {
        TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(R.string.action_close))
        }
    }
)
