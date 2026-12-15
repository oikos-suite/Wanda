package com.wander.android.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.ui.theme.heroOverline

/**
 * A page that opens on the one picture it is about, with its title on a sheet that rises over the
 * foot of it.
 *
 * Every detail page in the app used to lead with a thumbnail: a 96 dp circle for an artist, a
 * 260 dp square for a record. Each was the smallest possible version of the single image that page
 * exists to show. This is the shape they share instead — full width, running to the top of the
 * window under the status bar — and the one the statistics screen opens on too.
 *
 * **The sheet is why the caption needs no scrim.** The text sits on `surface`, not on the
 * artwork, so it can use `onSurface` and stay legible over any picture at all. A translucent scrim
 * tuned to darken a pale cover washes out a dark one; there is no single value that works. The
 * sheet's rounded top edge is also what makes the hand-off read as a page laid over the picture
 * rather than a picture that fades away.
 *
 * [overlay] is for controls that float on the picture itself — a back arrow, a menu — and is
 * placed in the picture's own `Box`, so callers align it with `Modifier.align`.
 *
 * **The overlay is inset off the status bar and the cutout here, not by its callers.** The picture
 * runs to the top of the window, underneath the system bars; anything drawn on top of it therefore
 * starts underneath them too, and a caller who forgets lands a back arrow in the status bar. Top
 * and sides only: the bottom of the picture is in the middle of the page, nowhere near the
 * navigation bar.
 */
@Composable
fun ImmersiveHero(
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    aspect: Float = DEFAULT_HERO_ASPECT,
    horizontalPadding: Dp = 24.dp,
    captionAlignment: Alignment.Horizontal = Alignment.Start,
    overlay: @Composable BoxScope.() -> Unit = {},
    /** Carries the picture in from the card that opened the page; see [sharedArtwork]. */
    sharedKey: String? = null,
    /** The picture's colour, glowing softly at the sheet's top edge; null for a plain sheet. */
    glow: Color? = null,
    caption: @Composable ColumnScope.() -> Unit
) {
    ImmersiveHero(
        modifier = modifier,
        glow = glow,
        aspect = aspect,
        horizontalPadding = horizontalPadding,
        captionAlignment = captionAlignment,
        overlay = overlay,
        caption = caption,
        backdrop = {
            Artwork(
                url = imageUrl,
                contentDescription = contentDescription,
                // Constant, not measured. A decode size derived from the laid-out box changes on
                // the first frame after measurement, which is a different `ImageRequest` — so Coil
                // decodes a second bitmap of the same picture and swaps it in. Generous enough for
                // a tablet.
                sizeDp = DecodeSize,
                shape = RectangleShape,
                modifier = Modifier
                    .sharedArtwork(sharedKey, HERO_ARTWORK_CORNER, CARD_ARTWORK_CORNER)
                    .fillMaxWidth()
                    .aspectRatio(aspect)
            )
        }
    )
}

/**
 * The same shape, for a page whose subject is not a picture.
 *
 * The social side of the app has nothing to open on: Wanda hosts no uploads, so a person has an
 * avatar and a circle has a handful of them, and stretching either into a banner is a blur. What
 * carries over is not the photograph but the silhouette — full width, running under the status
 * bar, with the caption on a sheet rising over its foot. [backdrop] fills the picture's place
 * with whatever the page does have.
 */
@Composable
fun ImmersiveHero(
    modifier: Modifier = Modifier,
    aspect: Float = DEFAULT_HERO_ASPECT,
    horizontalPadding: Dp = 24.dp,
    captionAlignment: Alignment.Horizontal = Alignment.Start,
    overlay: @Composable BoxScope.() -> Unit = {},
    /** The long-press menu's glow, in the picture's colour, at the sheet's top; see [sheetGlow]. */
    glow: Color? = null,
    backdrop: @Composable BoxScope.() -> Unit,
    caption: @Composable ColumnScope.() -> Unit
) {
    val padBase = MaterialTheme.colorScheme.surfaceContainerHigh
    val pad = glow?.let { lerp(padBase, it.copy(alpha = 1f), PAD_TINT) } ?: padBase
    Column(modifier = modifier.fillMaxWidth()) {
        // The picture's place is filled in the picture's colour: while a cover flies in (or out) it
        // is drawn elsewhere, and the sheet's rounded top sat on bare page, the sheet's own colour,
        // so its corners vanished. This reads as the frame the cover is about to fill.
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(aspect).background(pad)) {
            backdrop()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
            ) {
                overlay()
            }
        }
        val surface = MaterialTheme.colorScheme.surface
        Surface(
            shape = HeroSheetShape,
            // With a glow, the glow draws the sheet's surface itself, under the glow.
            color = if (glow != null) Color.Transparent else surface,
            // With its page, not over a flying cover: the cover's flight leaves room for it.
            modifier = Modifier
                .fillMaxWidth()
                .riseBy(HeroSheetOverlap)
                .then(
                    if (glow != null) {
                        Modifier.sheetGlow(container = surface, glow = glow, shape = HeroSheetShape, top = { 0f })
                    } else {
                        Modifier
                    }
                )
        ) {
            Column(
                horizontalAlignment = captionAlignment,
                modifier = Modifier.padding(start = horizontalPadding, end = horizontalPadding, top = 24.dp),
                content = caption
            )
        }
    }
}

/** The small coloured line above a hero's title that says what kind of thing the page is about. */
@Composable
fun HeroOverline(@StringRes text: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.heroOverline,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(bottom = 6.dp)
    )
}

/**
 * Draws this [rise] higher *and* reports itself that much shorter, so what follows in the list moves
 * up with it. A plain `offset` would move only the drawing and leave a gap of the same size below.
 */
fun Modifier.riseBy(rise: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val px = rise.roundToPx()
    layout(placeable.width, (placeable.height - px).coerceAtLeast(0)) { placeable.place(0, -px) }
}

/** The title sheet's rounded top — M3 Expressive's extra-large-increased corner. */
val HeroSheetCorner = 36.dp

/** The title sheet's shape: [HeroSheetCorner] at the top. */
val HeroSheetShape = RoundedCornerShape(topStart = HeroSheetCorner, topEnd = HeroSheetCorner)

/** How far the title sheet rises over the picture. */
val HeroSheetOverlap = 40.dp

/** Slightly taller than wide: a square crop of a publicity photo usually cuts the chin off. */
const val DEFAULT_HERO_ASPECT = 0.9f

private val DecodeSize = 480.dp

/** How much of the cover's colour the landing frame under a flying cover takes. */
private const val PAD_TINT = 0.45f
