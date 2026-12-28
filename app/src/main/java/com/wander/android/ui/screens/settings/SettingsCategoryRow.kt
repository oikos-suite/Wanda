package com.wander.android.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.rememberHaptics

/**
 * One page of settings as a row on the hub: the page's icon on a square in its
 * [SettingsCategory.tone], its name and what it holds, and the arrow that says it leads somewhere.
 */
@Composable
internal fun SettingsCategoryRow(category: SettingsCategory, onClick: () -> Unit) {
    val haptics = rememberHaptics()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) {
                haptics.settled()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        CategoryIcon(category)
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(category.label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(category.subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
    }
}

/** The page's icon in [ToneInk] on a square of its tone. */
@Composable
internal fun CategoryIcon(category: SettingsCategory) {
    Surface(shape = IconShape, color = category.tone, contentColor = ToneInk) {
        Box(Modifier.size(IconSquare), contentAlignment = Alignment.Center) {
            Icon(category.icon, contentDescription = null, modifier = Modifier.size(IconGlyph))
        }
    }
}

private val IconShape = RoundedCornerShape(12.dp)
private val IconSquare = 40.dp
private val IconGlyph = 22.dp
