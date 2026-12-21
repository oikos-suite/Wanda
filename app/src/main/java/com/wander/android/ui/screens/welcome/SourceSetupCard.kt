package com.wander.android.ui.screens.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.PillButton
import com.wander.android.ui.components.RoundBadge
import com.wander.android.ui.components.largeText

/**
 * One backend in the welcome flow, as a row of the sources group: a round badge, what it is, and
 * either a tick in a filled circle when it is already set up or a pill to set it up. Nothing here
 * claims to be connected when it is not. [leading] makes the pill primary, for the first source
 * still to set up, so the eye goes to the next thing to do.
 */
@Composable
internal fun SourceSetupCard(
    title: String,
    description: String,
    icon: ImageVector,
    isConfigured: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    leading: Boolean,
    modifier: Modifier = Modifier
) {
    // Beside large text the pill left the description a word a line.
    val below = largeText()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
    ) {
        RoundBadge(icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!isConfigured && below) SetUpButton(actionLabel, leading, onAction, Modifier.padding(top = 8.dp))
        }
        if (isConfigured) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(36.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.common_connected),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else if (!below) {
            SetUpButton(actionLabel, leading, onAction)
        }
    }
}

@Composable
private fun SetUpButton(label: String, leading: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PillButton(
        text = label,
        onClick = onClick,
        emphasis = if (leading) ActionEmphasis.PRIMARY else ActionEmphasis.TONAL,
        modifier = modifier
    )
}
