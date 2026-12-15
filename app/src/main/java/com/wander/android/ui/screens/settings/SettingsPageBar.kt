package com.wander.android.ui.screens.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.glass
import com.wander.android.ui.components.glassEdgeColor
import dev.chrisbanes.haze.HazeState

/**
 * The bar over the settings, in the Oikos design system's top bar: the title large and heavy under
 * the back arrow, folding into the bar as the list scrolls (give it an exit-until-collapsed
 * [scrollBehavior]), and clear until the rows run under it. From then on it takes a ground, frosted
 * glass over [pageGlass]'s source when there is one and the plain container colour when there is
 * not, with a hairline at its foot.
 *
 * [insets] is the shell's padding: the bar takes its top, so its ground runs up under the status
 * bar, and its sides. No back arrow when [onBack] is null, as on the hub, which is a tab.
 */
@Composable
internal fun SettingsPageBar(
    title: String,
    listState: LazyListState,
    scrollBehavior: TopAppBarScrollBehavior,
    pageGlass: HazeState?,
    insets: PaddingValues,
    onBack: (() -> Unit)?
) {
    val lift by animateFloatAsState(
        targetValue = if (listState.canScrollBackward) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "settingsBarLift"
    )
    val direction = LocalLayoutDirection.current
    Box(Modifier.fillMaxWidth()) {
        BarGround(pageGlass) { lift }
        LargeFlexibleTopAppBar(
            title = {
                Text(text = title, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back_settings)
                        )
                    }
                }
            },
            windowInsets = WindowInsets(
                left = insets.calculateLeftPadding(direction),
                top = insets.calculateTopPadding(),
                right = insets.calculateRightPadding(direction)
            ),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent
            ),
            scrollBehavior = scrollBehavior
        )
    }
}

/** The bar's ground and hairline, both [lift] strong: glass over [pageGlass], or the solid colour. */
@Composable
private fun BoxScope.BarGround(pageGlass: HazeState?, lift: () -> Float) {
    val fill = MaterialTheme.colorScheme.surfaceContainer
    val edge = if (pageGlass == null) MaterialTheme.colorScheme.outlineVariant else glassEdgeColor()
    val ground = if (pageGlass == null) {
        Modifier.drawBehind { drawRect(fill.copy(alpha = fill.alpha * lift())) }
    } else {
        Modifier.glass(pageGlass, fill, lift)
    }
    Box(
        Modifier
            .matchParentSize()
            .then(ground)
            .drawBehind {
                val line = 1.dp.toPx()
                drawRect(
                    color = edge.copy(alpha = edge.alpha * lift()),
                    topLeft = Offset(0f, size.height - line),
                    size = Size(size.width, line)
                )
            }
    )
}
