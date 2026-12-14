package com.wander.android.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.wander.android.R

/**
 * The question asked before something goes for good, laid out for a sheet: a round badge saying
 * what kind of act it is, the question, why it cannot be taken back, and the two answers as one
 * connected pair. Cancel comes first and the act second, wider and in the error colour, so the
 * one that cannot be undone is the one the eye has to look for.
 */
@Composable
internal fun ConfirmSheetContent(
    request: ConfirmRequest,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(BadgeSize).background(scheme.errorContainer, CircleShape)
        ) {
            Icon(
                imageVector = request.icon,
                contentDescription = null,
                tint = scheme.onErrorContainer,
                modifier = Modifier.size(BadgeGlyph)
            )
        }
        Text(
            text = request.title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = request.message,
            style = MaterialTheme.typography.bodyLarge,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(ConnectedGap),
            modifier = Modifier.fillMaxWidth().padding(top = 22.dp).height(ConnectedSize.ROW.height)
        ) {
            val cancel = stringResource(R.string.common_cancel)
            Answer(cancel, scheme.surfaceContainerHighest, scheme.onSurface, first = true, onClick = onCancel)
            Answer(request.confirmLabel, scheme.errorContainer, scheme.onErrorContainer, first = false) {
                haptics.confirmed()
                onConfirm()
            }
        }
    }
}

@Composable
private fun RowScope.Answer(
    label: String,
    container: Color,
    content: Color,
    first: Boolean,
    onClick: () -> Unit
) {
    ConnectedSegment(
        onClick = onClick,
        container = container,
        content = content,
        outerCorner = ConnectedSize.ROW.outerCorner,
        first = first,
        last = !first,
        baseWeight = if (first) 1f else CONFIRM_WEIGHT
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (first) FontWeight.SemiBold else FontWeight.Bold
            ),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

/**
 * A sheet's own content, or the question one of its actions asked, in the same sheet: the menu
 * fades out, the question fades in and the sheet settles to its height, instead of the menu
 * vanishing under a dialog. Either answer is [onAnswered], which closes the sheet.
 */
@Composable
internal fun ConfirmInPlace(
    asking: ConfirmRequest?,
    onAnswered: () -> Unit,
    content: @Composable () -> Unit
) {
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    AnimatedContent(
        targetState = asking,
        contentKey = { it != null },
        transitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) using SizeTransform { _, _ -> spatial } },
        label = "confirmInPlace"
    ) { shown ->
        if (shown == null) {
            content()
        } else {
            ConfirmSheetContent(
                request = shown,
                onCancel = onAnswered,
                onConfirm = {
                    shown.onConfirm()
                    onAnswered()
                }
            )
        }
    }
}

private val BadgeSize = 56.dp
private val BadgeGlyph = 28.dp

/** How much wider the act is than Cancel, as in the menus' hero pair. */
private const val CONFIRM_WEIGHT = 1.3f
