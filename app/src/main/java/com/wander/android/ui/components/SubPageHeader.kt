package com.wander.android.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R

/**
 * A pushed page's header in the menus' language: back in a tonal circle, the title beside it, and
 * the page's own actions at the end — usually a [HeaderActions] group or a single pill.
 *
 * [lifted] is the page's own "something has scrolled under me": the page passes its list's
 * `canScrollBackward`. Lifted, the header takes a tonal bar that runs up under the status bar, a
 * hairline at its foot, and a title one step smaller, so the page reads as a list moving under a
 * bar rather than rows being sliced off at an invisible edge. One effects-track fade drives all
 * three, so they arrive together and never overshoot. In a [SubPageLayout] with frosted glass on,
 * the rows do run on under the header, and the bar is glass they show through, blurred.
 */
@Composable
internal fun SubPageHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack,
    backLabel: String = stringResource(R.string.common_back),
    lifted: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val lift by animateFloatAsState(
        targetValue = if (lifted) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "subPageHeaderLift"
    )
    val restingTitle = MaterialTheme.typography.headlineMedium
    val liftedTitle = MaterialTheme.typography.titleLarge
    // Inside a [SubPageLayout] with glass on, the rows run on under the header: the bar is glass.
    val glass = LocalHeaderGlass.current
    Box(modifier.fillMaxWidth()) {
        if (glass != null) HeaderGlassBar(glass) { lift }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (glass == null) Modifier.solidBar { lift } else Modifier)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
        ) {
            RoundBackButton(onClick = onBack, icon = backIcon, label = backLabel)
            Column(modifier = Modifier.weight(1f)) {
                FittedText(
                    text = title,
                    style = if (lift == 0f) restingTitle else lerp(restingTitle, liftedTitle, lift),
                    smallest = SmallestTitle
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            trailing()
        }
    }
}

/**
 * The lifted bar where there is no glass: tonal, [lift] strong, reaching back up under the status
 * bar (the page pads its header below it), with a hairline at its foot.
 */
@Composable
private fun Modifier.solidBar(lift: () -> Float): Modifier {
    val bar = MaterialTheme.colorScheme.surfaceContainer
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val statusBars = WindowInsets.statusBars
    return drawBehind {
        val strength = lift()
        if (strength == 0f) return@drawBehind
        val reach = statusBars.getTop(this).toFloat()
        drawRect(
            color = bar.copy(alpha = strength),
            topLeft = Offset(0f, -reach),
            size = Size(size.width, size.height + reach)
        )
        val line = HairlineWidth.toPx()
        drawRect(
            hairline.copy(alpha = strength * HAIRLINE_ALPHA),
            topLeft = Offset(0f, size.height - line),
            size = Size(size.width, line)
        )
    }
}

/** Back, or close, as a 48 dp tonal circle: the menus' round button, used on every pushed page. */
@Composable
internal fun RoundBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack,
    label: String = stringResource(R.string.common_back),
    container: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = modifier.size(48.dp)
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.padding(12.dp))
    }
}

/** How far a page's name shrinks before it is cut: still clearly the largest text in its bar. */
internal val SmallestTitle = 16.sp

private val HairlineWidth = 1.dp
private const val HAIRLINE_ALPHA = 0.6f
