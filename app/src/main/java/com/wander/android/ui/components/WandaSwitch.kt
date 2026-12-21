package com.wander.android.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The app's one switch. A check or a cross in the thumb, so its state reads without colour, and the
 * check in the primary colour, which shows on the thumb under any cover's theme: Material's own
 * takes the container's text colour, white on a white thumb under a dark cover.
 *
 * It only shows the state. The row it ends is the control (`Modifier.toggleable` with the switch's
 * role), so a screen reader reads one switch with its label rather than a row and then a second,
 * unlabelled one.
 */
@Composable
internal fun WandaSwitch(checked: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        enabled = enabled,
        colors = SwitchDefaults.colors(checkedIconColor = MaterialTheme.colorScheme.primary),
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        },
        modifier = modifier
    )
}
