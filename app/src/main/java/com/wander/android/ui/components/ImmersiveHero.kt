package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.player.PageFade

/**
 * A page that opens on the one picture it is about, edge to edge and up under the status bar, whose
 * foot melts into the page. [caption] starts where the last of the picture goes.
 *
 * Nothing is written on the picture itself, so the text needs no shade behind it and reads on any
 * cover: it stands on the page, which is one flat colour taken from that same cover (see
 * `CoverPageTheme`).
 */
@Composable
internal fun ImmersiveHero(
    modifier: Modifier = Modifier,
    aspect: Float = HERO_ASPECT,
    picture: @Composable (Modifier) -> Unit,
    caption: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        picture(Modifier.meltsIntoPage(rememberHeroLanding()).heroSize(aspect))
        Column(
            modifier = Modifier.fillMaxWidth().riseBy(CaptionRise).padding(horizontal = PageInset),
            content = caption
        )
    }
}

/** The cover of a record, a playlist or a person at the top of its page, for [ImmersiveHero]. */
@Composable
internal fun HeroArtwork(url: String?, contentDescription: String?, modifier: Modifier = Modifier) {
    Artwork(
        url = url,
        contentDescription = contentDescription,
        // Constant, not measured. A decode size derived from the laid-out box changes on the first
        // frame after measurement, which is a different `ImageRequest`, so Coil would decode a second
        // bitmap of the same picture and swap it in. Generous enough for a tablet.
        sizeDp = DecodeSize,
        shape = RectangleShape,
        modifier = modifier
    )
}

/**
 * Lays the page's own colour over the foot of a picture until nothing of it is left. Painted on
 * rather than cut out of the picture, which would need a layer of its own the size of the screen's
 * width on every frame the page scrolls.
 */
@Composable
private fun Modifier.meltsIntoPage(landed: () -> Float): Modifier {
    // Eased as the page under it is (see [easingBackground]), or its edge would show meanwhile.
    val page by animateColorAsState(
        MaterialTheme.colorScheme.background,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "heroFoot"
    )
    return drawWithContent {
        drawContent()
        val color = page
        val stops = PageFade.map { (at, kept) -> at to color.copy(alpha = 1f - kept) }
        drawRect(Brush.verticalGradient(colorStops = stops.toTypedArray()), alpha = landed().coerceIn(0f, 1f))
    }
}

/** The width of the page at [aspect], and never so tall that its title is out of the window. */
@Composable
internal fun Modifier.heroSize(aspect: Float): Modifier {
    val window = LocalWindowInfo.current.containerSize.height
    return layout { measurable, constraints ->
        val tallest = (window * TALLEST_HERO).toInt()
        val height = constraints.constrainHeight((constraints.maxWidth / aspect).toInt().coerceAtMost(tallest))
        val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
        layout(placeable.width, height) { placeable.place(0, 0) }
    }
}

private fun Constraints.constrainHeight(height: Int): Int = height.coerceIn(minHeight, maxHeight)

/**
 * Draws this [rise] higher *and* reports itself that much shorter, so what follows in the list moves
 * up with it. A plain `offset` would move only the drawing and leave a gap of the same size below.
 */
internal fun Modifier.riseBy(rise: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val px = rise.roundToPx()
    layout(placeable.width, (placeable.height - px).coerceAtLeast(0)) { placeable.place(0, -px) }
}

/** Where a page's text and its rows start, from the sides of the screen. */
internal val PageInset = 20.dp

/** A little wider than tall: all but a sliver of a square cover, and the title well above the fold. */
internal const val HERO_ASPECT = 1.08f

/** Of the window's height: what keeps a phone on its side, or a tablet, from being all cover. */
private const val TALLEST_HERO = 0.55f

/** How far the title reaches up into the last, all but gone, of the picture. */
private val CaptionRise = 22.dp
private val DecodeSize = 480.dp
