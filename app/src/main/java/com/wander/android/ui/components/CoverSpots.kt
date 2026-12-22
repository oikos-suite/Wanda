package com.wander.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced

/**
 * Where the covers of a screen are, by the key each travels under ([sharedArtwork]), for a page laid
 * over that screen whose own covers set out from there. Nothing is measured until it is asked for.
 */
class CoverSpots {
    private val spots = HashMap<String, Spot>()

    /** Where the cover under [key] is, seen from [page], or null when it isn't on the screen. */
    fun find(key: String, page: LayoutCoordinates): Rect? {
        val spot = spots[key]?.coordinates?.takeIf { it.isAttached && page.isAttached } ?: return null
        return page.localBoundingBoxOf(spot, clipBounds = false)
    }

    internal fun put(key: String, spot: Spot) {
        spots[key] = spot
    }

    internal fun remove(key: String, spot: Spot) {
        spots.remove(key, spot)
    }

    internal class Spot {
        var coordinates: LayoutCoordinates? = null
    }
}

/** Given around a screen whose covers a page over it may borrow; null everywhere else. */
val LocalCoverSpots = staticCompositionLocalOf<CoverSpots?> { null }

/** Lets a page over this screen find this cover under [key]. */
@Composable
internal fun Modifier.coverSpot(key: String?): Modifier {
    val spots = LocalCoverSpots.current
    if (spots == null || key == null) return this
    val spot = remember { CoverSpots.Spot() }
    DisposableEffect(spots, key) {
        spots.put(key, spot)
        onDispose { spots.remove(key, spot) }
    }
    return onPlaced { spot.coordinates = it }
}
