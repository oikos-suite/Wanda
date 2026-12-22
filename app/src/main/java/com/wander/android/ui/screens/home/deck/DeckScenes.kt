package com.wander.android.ui.screens.home.deck

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.CuteAvatar

/** A cover filling the card, running into [shade] at the foot so the words over it always read. */
@Composable
internal fun CoverScene(url: String?, shade: Color, size: Dp) {
    val fade = Brush.verticalGradient(
        0.38f to shade.copy(alpha = 0f),
        0.74f to shade.copy(alpha = 0.7f),
        1f to shade.copy(alpha = 0.95f)
    )
    Artwork(
        url = url,
        contentDescription = null,
        sizeDp = size,
        shape = RoundedCornerShape(0.dp),
        crossfade = true,
        modifier = Modifier.fillMaxSize().drawWithContent {
            drawContent()
            drawRect(fade)
        }
    )
}

/**
 * The lead shelf's first three covers, held together and spreading into a fan as the card comes to
 * the front. [focus] is how far it has: read while drawing, like every scene's.
 */
@Composable
internal fun BoxScope.FanScene(tracks: List<UnifiedTrack>, width: Dp, focus: () -> Float) {
    FanSlots.take(tracks.size).asReversed().forEach { slot ->
        val size = width * slot.size
        Artwork(
            url = tracks[FanSlots.indexOf(slot)].artworkUrl,
            contentDescription = null,
            sizeDp = size,
            shape = RoundedCornerShape(width * COVER_CORNER),
            crossfade = true,
            modifier = Modifier
                .offset(x = width * slot.x, y = width * slot.y)
                .graphicsLayer {
                    val spread = focus()
                    translationX = spread * slot.dx * width.toPx()
                    translationY = spread * slot.dy * width.toPx()
                    rotationZ = spread * slot.turn
                    shadowElevation = 6.dp.toPx()
                    shape = RoundedCornerShape((width * COVER_CORNER).toPx())
                }
                .size(size)
        )
    }
}

/** The faces of a jam in front of a cookie that turns a little as the card comes forward. */
@Composable
internal fun BoxScope.JamScene(members: List<String>, width: Dp, focus: () -> Float) {
    Box(
        Modifier
            .offset(x = width * 0.08f, y = width * -0.08f)
            .graphicsLayer { rotationZ = focus() * COOKIE_TURN }
            .size(width * 0.84f)
            .background(JamLilacDeep, MaterialShapes.Cookie9Sided.toShape())
    )
    JamSlots.take(members.size).asReversed().forEach { slot ->
        CuteAvatar(
            seed = members[JamSlots.indexOf(slot)],
            size = width * slot.size,
            shape = MaterialShapes.Cookie9Sided.toShape(),
            modifier = Modifier
                .offset(x = width * slot.x, y = width * slot.y)
                .graphicsLayer {
                    val spread = focus()
                    translationX = spread * slot.dx * width.toPx()
                    translationY = spread * slot.dy * width.toPx()
                    rotationZ = (1f - spread) * slot.turn
                }
        )
    }
}

/** The year in figures as tall as the card allows, over a bar for each month's plays. */
@Composable
internal fun BoxScope.ReplayScene(year: Int, months: List<Int>, ink: Color, width: Dp, focus: () -> Float) {
    val figures = with(LocalDensity.current) { (width * 0.4f).toSp() }
    BasicText(
        text = year.toString(),
        maxLines = 1,
        softWrap = false,
        style = MaterialTheme.typography.displayLarge.copy(
            color = ink,
            fontSize = figures,
            lineHeight = figures,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.05).em,
            textAlign = TextAlign.Center
        ),
        modifier = Modifier.align(Alignment.TopCenter).padding(top = width * 0.03f)
    )
    val most = months.maxOrNull()?.takeIf { it > 0 } ?: return
    Row(
        horizontalArrangement = Arrangement.spacedBy(width * 0.016f),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = width * 0.43f, start = width * 0.08f, end = width * 0.08f)
            .fillMaxWidth()
            .height(width * 0.17f)
    ) {
        months.forEach { plays ->
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight((plays / most.toFloat()).coerceAtLeast(MIN_BAR))
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        scaleY = MIN_BAR + (1f - MIN_BAR) * focus()
                    }
                    .background(ReplayGoldDeep, RoundedCornerShape(width * 0.02f))
            )
        }
    }
}

/** Where one thing sits, as shares of the card's width, and where [dx], [dy] and [turn] take it. */
private class Slot(
    val x: Float,
    val y: Float,
    val size: Float,
    val dx: Float,
    val dy: Float,
    val turn: Float
)

/** First to last: the middle cover, over the two that fan out behind it. */
private val FanSlots = listOf(
    Slot(x = 0.28f, y = 0.09f, size = 0.44f, dx = 0f, dy = -0.02f, turn = -2f),
    Slot(x = 0.30f, y = 0.18f, size = 0.36f, dx = -0.19f, dy = 0.02f, turn = -12f),
    Slot(x = 0.34f, y = 0.18f, size = 0.36f, dx = 0.19f, dy = 0.02f, turn = 12f)
)

private val JamSlots = listOf(
    Slot(x = 0.36f, y = 0.29f, size = 0.31f, dx = 0.01f, dy = 0.05f, turn = -50f),
    Slot(x = 0.25f, y = 0.18f, size = 0.27f, dx = -0.09f, dy = 0.06f, turn = -50f),
    Slot(x = 0.50f, y = 0.16f, size = 0.24f, dx = 0.09f, dy = 0.02f, turn = -50f)
)

private const val COVER_CORNER = 0.06f
private const val COOKIE_TURN = 40f
private const val MIN_BAR = 0.12f
