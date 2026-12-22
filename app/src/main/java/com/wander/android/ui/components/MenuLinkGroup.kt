package com.wander.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The menu's actions that lead somewhere or start something, as one list: rows a hair apart, round
 * at the list's two ends, each with its icon in a circle, its label and, when it leads to a named
 * page, that name under it ("Artist" over the artist's name).
 */
@Composable
internal fun MenuLinkGroup(actions: List<MenuAction>, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(GroupedItemGap), modifier = modifier.fillMaxWidth()) {
        actions.forEachIndexed { index, action ->
            // Each row rounds off and its content shrinks under the finger; see [PressMorph].
            val morph = rememberPressMorph()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = LinkHeight)
                    .trackPress(morph)
                    .clip(morph.shape(index, actions.size))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(role = Role.Button, onClick = action.onClick)
                    .pressShrink(morph)
                    .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(IconCircle)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Icon(
                        action.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                LinkText(action, Modifier.weight(1f).padding(horizontal = 14.dp))
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LinkText(action: MenuAction, modifier: Modifier) {
    val detail = action.detail
    Column(modifier = modifier) {
        if (detail == null) {
            Text(
                action.label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            return@Column
        }
        Text(
            action.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = if (largeText()) 2 else 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val LinkHeight = 56.dp
private val IconCircle = 36.dp
