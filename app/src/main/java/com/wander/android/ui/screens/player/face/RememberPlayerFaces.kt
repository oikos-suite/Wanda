package com.wander.android.ui.screens.player.face

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import com.wander.android.ui.theme.within

/** The player's faces, kept across a turn of the phone. */
@Composable
internal fun rememberPlayerFaces(): PlayerFaces {
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.motionScheme
    val motion = remember(scheme) {
        FaceMotion(
            opening = scheme.slowSpatialSpec<Float>().within(HALF_A_PIXEL),
            closing = scheme.fastSpatialSpec<Float>().within(HALF_A_PIXEL),
            turning = scheme.defaultEffectsSpec<Float>().within(HALF_A_PIXEL)
        )
    }
    val saver = remember(scope, motion) {
        Saver<PlayerFaces, String>(
            save = { it.face.name },
            restore = { PlayerFaces(PlayerFace.valueOf(it), scope, motion) }
        )
    }
    return rememberSaveable(saver = saver) { PlayerFaces(PlayerFace.COVER, scope, motion) }
}

/** Of the cover's whole way to the corner. */
private const val HALF_A_PIXEL = 0.0005f
