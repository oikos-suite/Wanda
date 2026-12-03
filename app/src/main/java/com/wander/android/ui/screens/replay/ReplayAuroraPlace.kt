package com.wander.android.ui.screens.replay

import androidx.compose.ui.geometry.Offset

/** Where on the card the aurora rises. */
internal enum class ReplayAuroraPlace {
    /** A wave across the top edge. */
    Crown,

    /** A big swell over the upper half, for the opening and the poster. */
    Swell,

    /** A low glow at the top centre and a faint one at the foot. */
    Halo,

    /** The top right corner, and a little at the bottom left. */
    Corner;

    /** Centres of the glows, as fractions of the card's width and height. */
    val anchors: List<Offset>
        get() = when (this) {
            Crown -> CrownAnchors
            Swell -> SwellAnchors
            Halo -> HaloAnchors
            Corner -> CornerAnchors
        }

    /** Each glow's radius, as a fraction of the card's shorter side. */
    val radius: Float
        get() = when (this) {
            Crown -> CROWN_RADIUS
            Swell -> SWELL_RADIUS
            Halo -> HALO_RADIUS
            Corner -> CORNER_RADIUS
        }
}

private val CrownAnchors = listOf(Offset(-0.05f, 0.1f), Offset(0.35f, 0.02f), Offset(0.75f, 0.12f), Offset(1.1f, 0.04f))
private val SwellAnchors = listOf(Offset(0.05f, 0.22f), Offset(0.55f, 0.08f), Offset(1.0f, 0.3f))
private val HaloAnchors = listOf(Offset(0.5f, -0.04f), Offset(0.85f, 1.04f))
private val CornerAnchors = listOf(Offset(1.02f, 0.0f), Offset(0.7f, -0.04f), Offset(-0.06f, 1.02f))
private const val CROWN_RADIUS = 0.42f
private const val SWELL_RADIUS = 0.62f
private const val HALO_RADIUS = 0.4f
private const val CORNER_RADIUS = 0.38f
