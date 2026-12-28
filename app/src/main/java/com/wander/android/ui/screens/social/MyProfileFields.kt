package com.wander.android.ui.screens.social

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.repository.KolbxyzPerson
import com.wander.android.ui.components.GroupedItemGap
import com.wander.android.ui.components.groupedItemShape
import com.wander.android.ui.components.sentenceKeyboard

/**
 * Display name and bio as one group of two tiles, the settings pages' language: a small primary
 * label, the text you edit in place under it, and the hint under the name.
 *
 * With a [kolbxyz] account the name and picture are that account's, so their tile leads there.
 */
@Composable
internal fun MyProfileFields(
    username: String,
    kolbxyz: KolbxyzPerson?,
    displayName: String,
    onDisplayName: (String) -> Unit,
    bio: String,
    onBio: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(GroupedItemGap),
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        if (kolbxyz != null) {
            KolbxyzNameTile(kolbxyz, shape = groupedItemShape(0, 2))
        } else {
            FieldTile(
                label = stringResource(R.string.social_display_name),
                value = displayName,
                onValue = onDisplayName,
                shape = groupedItemShape(0, 2),
                minHeight = 56,
                singleLine = true,
                hint = stringResource(R.string.social_shown_instead_username_leave_it, username)
            )
        }
        FieldTile(
            label = stringResource(R.string.social_bio),
            value = bio,
            onValue = onBio,
            shape = groupedItemShape(1, 2),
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
    // The whole tile is the field: a tap anywhere on it starts typing, and a screen reader hears
    // the field's name with what is in it.
    BasicTextField(
        value = value,
        onValueChange = onValue,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = sentenceKeyboard(if (singleLine) ImeAction.Next else ImeAction.Default),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { field -> Tile(label, hint, shape, minHeight, content = field) }
    )
}

/** Opens the account where they are looked after. Without a browser there is nowhere to go. */
@Composable
private fun KolbxyzNameTile(person: KolbxyzPerson, shape: RoundedCornerShape) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    Tile(
        label = stringResource(R.string.profile_kolbxyz_name),
        hint = stringResource(R.string.profile_kolbxyz_hint),
        shape = shape,
        minHeight = 56,
        modifier = Modifier.clip(shape).clickable(role = Role.Button) {
            try {
                uriHandler.openUri(person.accountUrl)
            } catch (_: IllegalArgumentException) {
                Toast.makeText(context, R.string.kolbxyz_no_browser, Toast.LENGTH_LONG).show()
            }
        }
    ) {
        Text(
            text = person.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun Tile(
    label: String,
    hint: String?,
    shape: RoundedCornerShape,
    minHeight: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) = Column(
    verticalArrangement = Arrangement.spacedBy(2.dp),
    modifier = modifier
        .background(MaterialTheme.colorScheme.surfaceContainer, shape)
        .fillMaxWidth()
        .heightIn(min = minHeight.dp)
        .padding(horizontal = 16.dp, vertical = 10.dp)
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
    content()
    if (hint != null) {
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
