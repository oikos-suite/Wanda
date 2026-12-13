package com.wander.android.ui.screens.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ConnectedGap
import com.wander.android.ui.components.ConnectedSegment
import com.wander.android.ui.components.ConnectedSize

/**
 * The foot of every sign-in screen: "Annuler" narrow on the left and the sign-in itself wide in
 * the primary colour, joined as one connected pair. [busy] swaps the sign-in's label for a loading
 * indicator while the server is being asked; a sign-in that cannot go yet is greyed, not hidden.
 */
@Composable
internal fun LoginActions(
    onCancel: () -> Unit,
    submitLabel: String,
    onSubmit: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    busy: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val size = ConnectedSize.ROW
    Row(
        horizontalArrangement = Arrangement.spacedBy(ConnectedGap),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).height(size.height)
    ) {
        ConnectedSegment(
            onClick = onCancel,
            container = scheme.surfaceContainerHigh,
            content = scheme.onSurface,
            outerCorner = size.outerCorner,
            first = true,
            last = false
        ) { SegmentLabel(Icons.Rounded.Close, stringResource(R.string.common_cancel)) }
        ConnectedSegment(
            onClick = onSubmit,
            container = if (enabled) scheme.primary else scheme.surfaceContainerHighest,
            content = if (enabled) scheme.onPrimary else scheme.onSurfaceVariant,
            outerCorner = size.outerCorner,
            first = false,
            last = true,
            baseWeight = SUBMIT_WEIGHT,
            enabled = enabled && !busy
        ) {
            if (busy) {
                LoadingIndicator(color = LocalContentColor.current, modifier = Modifier.size(32.dp))
            } else {
                SegmentLabel(Icons.AutoMirrored.Rounded.Login, submitLabel)
            }
        }
    }
}

@Composable
private fun SegmentLabel(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 12.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private const val SUBMIT_WEIGHT = 2.2f
