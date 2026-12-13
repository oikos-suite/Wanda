package com.wander.android.ui.screens.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R

/**
 * Display name and bio as one group of two tiles, the settings pages' language: a small primary
 * label, the text you edit in place under it, and the hint under the name.
 */
@Composable
internal fun MyProfileFields(
    username: String,
    displayName: String,
    onDisplayName: (String) -> Unit,
    bio: String,
    onBio: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        FieldTile(
            label = stringResource(R.string.social_display_name),
            value = displayName,
            onValue = onDisplayName,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
            minHeight = 56,
            singleLine = true,
            hint = stringResource(R.string.social_shown_instead_username_leave_it, username)
        )
        FieldTile(
            label = stringResource(R.string.social_bio),
            value = bio,
            onValue = onBio,
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            minHeight = 84,
            singleLine = false
        )
    }
}

@Composable
private fun FieldTile(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    shape: RoundedCornerShape,
    minHeight: Int,
    singleLine: Boolean,
    hint: String? = null
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight.dp)
            .clip(shape)
            .background(scheme.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = scheme.primary
        )
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 2,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
            cursorBrush = SolidColor(scheme.primary),
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
        )
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
