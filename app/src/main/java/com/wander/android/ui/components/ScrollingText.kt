package com.wander.android.ui.components

import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.basicMarquee
import androidx.compose.ui.Modifier

/**
 * Scrolls a single-line label that does not fit, instead of cutting it off.
 *
 * Ellipsis is fine for a subtitle you can guess at, but a track title is the one thing on the
 * screen you actually need to read, and "Everything In Its Right Pl…" is not it.
 *
 * Applied to titles wherever a track, an album or a playlist is named, and to the lines under them
 * only where one thing is on show: the player, the mini player, a sheet's header. A list's second
 * lines end in an ellipsis, because twenty rows scrolling at once is a screen that never sits still.
 * It costs nothing on the rows that fit: `basicMarquee` only animates text that actually overflows,
 * so a list of short titles never starts an animation at all. What overflows fades out at its end
 * ([fadeWhenCut]), so a title at rest reads as going on rather than sliced through a letter.
 *
 * Not applied to body copy, descriptions or anything that is allowed more than one line — those
 * wrap, which is a better answer than scrolling.
 *
 * [MarqueeAnimationMode.Immediately] rather than the default `WhileFocused`: nothing in a music
 * player takes focus, so the default would never run at all.
 *
 * [SCROLL_PASSES] passes, then it rests on its start. It used to scroll forever, and a title that
 * scrolls is a screen redrawn every frame: one long title in the mini player, which is on screen the
 * whole time something plays, kept the phone drawing at its full refresh rate for as long as the
 * app was open, and since the frosted glass each of those frames also redraws the blur under the
 * dock and the mini player. A row scrolled back into view, or a new song in the mini player,
 * scrolls again.
 */
internal fun Modifier.scrollingTitle(): Modifier = fadeWhenCut().basicMarquee(
    iterations = SCROLL_PASSES,
    animationMode = MarqueeAnimationMode.Immediately,
    repeatDelayMillis = REPEAT_DELAY_MS,
    initialDelayMillis = INITIAL_DELAY_MS
)

/** Twice: enough to read a title through, and then the screen is still again. */
private const val SCROLL_PASSES = 2

/** Long enough to read the start of the title before it moves. */
private const val INITIAL_DELAY_MS = 1_500

/** And long enough to read it again at the end of each pass. */
private const val REPEAT_DELAY_MS = 2_000
