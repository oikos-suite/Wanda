package com.wander.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The small pill at the end of a grouped row or beside a section title — Join, Connect, Split,
 * Clear all — coloured by the same [ActionEmphasis] as the menus' connected buttons.
 */
@Composable
internal fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    emphasis: ActionEmphasis = ActionEmphasis.TONAL,
    height: Dp = 36.dp,
    enabled: Boolean = true
) {
    val (container, content) = pillColors(emphasis)
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = modifier.height(height)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(start = if (icon != null) 10.dp else 14.dp, end = 14.dp)
        ) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun pillColors(emphasis: ActionEmphasis): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (emphasis) {
        ActionEmphasis.PRIMARY -> scheme.primary to scheme.onPrimary
        ActionEmphasis.SECONDARY -> scheme.primaryContainer to scheme.onPrimaryContainer
        ActionEmphasis.ICON, ActionEmphasis.TONAL -> scheme.surfaceContainerHigh to scheme.onSurface
        ActionEmphasis.DANGER -> scheme.errorContainer to scheme.onErrorContainer
    }
}
