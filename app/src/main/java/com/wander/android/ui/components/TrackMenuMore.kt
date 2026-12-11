package com.wander.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Everything a menu does less often, folded under "More" and opened in place: the sheet grows on a
 * spring instead of swapping to another page. The subject's details, when there are any, come
 * last, and open in place too.
 */
@Composable
internal fun TrackMenuMore(items: List<TrackMenuItem>, info: MenuInfo?, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    var showingInfo by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Expander(
            icon = Icons.Rounded.MoreHoriz,
            label = stringResource(R.string.track_menu_more),
            open = open,
            onToggle = { open = !open },
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        AnimatedVisibility(visible = open, enter = unfold(), exit = fold()) {
            Column {
                items.forEachIndexed { index, item -> MoreRow(item, Modifier.arriving(index)) }
                info?.let {
                    MoreRow(
                        modifier = Modifier.arriving(items.size),
                        item = TrackMenuItem(
                            icon = Icons.Rounded.Info,
                            label = stringResource(R.string.track_menu_info),
                            detail = it.summary,
                            onClick = { showingInfo = !showingInfo }
                        ),
                        expanded = showingInfo
                    )
                    AnimatedVisibility(visible = showingInfo, enter = unfold(), exit = fold()) { it.content() }
                }
            }
        }
    }
}

@Composable
private fun Expander(
    icon: ImageVector,
    label: String,
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val fill by animateColorAsState(
        targetValue = if (open) MaterialTheme.colorScheme.menuTint(OPEN_TINT) else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "moreFill"
    )
    val state = stringResource(if (open) R.string.track_menu_expanded else R.string.track_menu_collapsed)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(ExpanderHeight)
            .clip(RoundedCornerShape(18.dp))
            .background(fill)
            .clickable(onClick = onToggle)
            .semantics { stateDescription = state }
            .padding(horizontal = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = muted, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = muted,
            modifier = Modifier.weight(1f)
        )
        Chevron(open, tint = muted)
    }
}

/**
 * One folded action: icon, label, and a line saying what it will do. With [expanded] it opens
 * something in place, and carries a chevron that turns as it does.
 */
@Composable
private fun MoreRow(item: TrackMenuItem, modifier: Modifier = Modifier, expanded: Boolean? = null) {
    val colors = MaterialTheme.colorScheme
    val state = expanded?.let {
        stringResource(if (it) R.string.track_menu_expanded else R.string.track_menu_collapsed)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = item.onClick)
            .semantics { state?.let { stateDescription = it } }
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = if (item.danger) colors.error else colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (item.danger) colors.error else colors.onSurface
            )
            item.detail?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        expanded?.let { Chevron(it, tint = colors.onSurfaceVariant) }
    }
}

@Composable
private fun Chevron(open: Boolean, tint: Color) {
    val turn by animateFloatAsState(
        targetValue = if (open) HALF_TURN else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "chevronTurn"
    )
    Icon(
        imageVector = Icons.Rounded.ExpandMore,
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .size(20.dp)
            .graphicsLayer { rotationZ = turn }
    )
}

/**
 * A folded row coming into view as "More" opens: it fades in and drops the last few dp into place,
 * a beat after the one above it, so the list reads as unrolling rather than appearing whole.
 */
@Composable
private fun Modifier.arriving(index: Int): Modifier {
    val fade = remember { Animatable(0f) }
    val drop = remember { Animatable(1f) }
    val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val dropSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        delay(ARRIVE_DELAY_MS + index * ARRIVE_STAGGER_MS)
        launch { fade.animateTo(1f, fadeSpec) }
        drop.animateTo(0f, dropSpec)
    }
    return graphicsLayer {
        alpha = fade.value
        translationY = -ArriveDrop.toPx() * drop.value
    }
}

@Composable
private fun unfold(): EnterTransition =
    expandVertically(MaterialTheme.motionScheme.slowSpatialSpec(), expandFrom = Alignment.Top) +
        fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec())

@Composable
private fun fold(): ExitTransition =
    shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec(), shrinkTowards = Alignment.Top) +
        fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())

private val ExpanderHeight = 48.dp
private val ArriveDrop = 8.dp
private const val ARRIVE_DELAY_MS = 60L
private const val ARRIVE_STAGGER_MS = 40L

/** How strongly "More" fills while it is open. */
private const val OPEN_TINT = 0.06f
private const val HALF_TURN = 180f
