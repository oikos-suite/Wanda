package com.wander.android.ui.screens.importer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.SubPageHeader

/**
 * The importer's top: a round back button and the title, then the steps as one bar of segments,
 * the current one stretched wide, and the step's name in the primary colour with where it sits.
 */
@Composable
internal fun ImportStepHeader(step: Int, stepCount: Int, label: Int, onBack: () -> Unit) {
    Column {
        SubPageHeader(
            title = stringResource(R.string.importer_import_playlist),
            onBack = onBack,
            titleStyle = MaterialTheme.typography.headlineSmall
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp)
        ) {
            repeat(stepCount) { index -> StepSegment(reached = index + 1 <= step, current = index + 1 == step) }
        }
        val primary = MaterialTheme.colorScheme.primary
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = primary, fontWeight = FontWeight.Bold)) { append(stringResource(label)) }
                append(" · ")
                append(stringResource(R.string.importer_step_x_of_y, step, stepCount))
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp)
        )
    }
}

/** One step of the bar: wide while it is the current one, primary once reached. */
@Composable
private fun RowScope.StepSegment(reached: Boolean, current: Boolean) {
    val weight by animateFloatAsState(
        if (current) CURRENT_WEIGHT else 1f,
        MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "stepWeight"
    )
    val color by animateColorAsState(
        if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "stepColor"
    )
    Box(modifier = Modifier.weight(weight).height(8.dp).background(color, CircleShape))
}

private const val CURRENT_WEIGHT = 2.4f
