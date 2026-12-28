package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * One choice in a row of them over a list: a filled tone while off, the page's one loud colour once
 * on. [opensMenu] adds the arrow of one
 * that asks which rather than whether.
 */
@Composable
internal fun FlatChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    opensMenu: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val container by animateColorAsState(
        if (selected) scheme.primary else scheme.surfaceContainerHigh,
        motion.fastEffectsSpec(),
        label = "chipContainer"
    )
    val content by animateColorAsState(
        if (selected) scheme.onPrimary else scheme.onSurface,
        motion.fastEffectsSpec(),
        label = "chipContent"
    )
    Surface(
        selected = selected,
        onClick = onClick,
        shape = ChipShape,
        color = container,
        contentColor = content,
        modifier = modifier.semantics { role = if (opensMenu) Role.DropdownList else Role.Checkbox }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(ChipHeight)) {
            icon?.let { Icon(it, contentDescription = null, modifier = Modifier.padding(start = 10.dp).size(18.dp)) }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(
                    start = if (icon != null) 6.dp else 14.dp,
                    end = if (opensMenu) 2.dp else 14.dp
                )
            )
            if (opensMenu) {
                Icon(Icons.Rounded.ArrowDropDown, null, modifier = Modifier.padding(end = 8.dp).size(20.dp))
            }
        }
    }
}

private val ChipHeight = 36.dp
private val ChipShape = RoundedCornerShape(10.dp)
