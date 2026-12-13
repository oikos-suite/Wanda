package com.wander.android.ui.screens.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.ConnectedGroup
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.MenuSheetPageIndicator

/**
 * The foot of every setup step: a stretched pill marking the step, then one connected pair, the way
 * back (or "Passer" on the first step) narrow on the left and the way on wide in the primary colour.
 */
@Composable
internal fun WelcomeFooter(
    step: Int,
    stepCount: Int,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val first = step == 0
    val last = step == stepCount - 1
    val skipLabel = stringResource(R.string.welcome_skip_setup)
    val back = if (first) {
        MenuAction(Icons.Rounded.SkipNext, skipLabel, caption = stringResource(R.string.welcome_skip), onClick = onBack)
    } else {
        MenuAction(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back), onClick = onBack)
    }
    val next = MenuAction(
        icon = Icons.AutoMirrored.Rounded.ArrowForward,
        label = stringResource(if (last) R.string.welcome_start_listening else R.string.common_next),
        emphasis = ActionEmphasis.PRIMARY,
        onClick = onNext
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        MenuSheetPageIndicator(pageCount = stepCount, currentPage = step, pillWidth = 28.dp)
        ConnectedGroup(
            actions = listOf(back, next),
            size = ConnectedSize.ROW,
            weights = listOf(1f, NEXT_WEIGHT),
            text = { it.caption ?: it.label },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
    }
}

private const val NEXT_WEIGHT = 2.2f
