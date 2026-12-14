package com.wander.android.core.audio.fingerprint

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Runs [work] over [items] on [lanes] coroutines at once, each taking the next item as soon as it
 * is free, so a track that is slow to fetch does not hold up the ones behind it.
 *
 * A lane stops taking new items once [stop] says so; the item it is on still finishes. Items are
 * taken in order, so whatever is left when it stops is the tail of [items].
 */
internal suspend fun <T> forEachOnLanes(
    items: List<T>,
    lanes: Int,
    stop: () -> Boolean,
    work: suspend (T) -> Unit
) = coroutineScope {
    val queue = Channel<T>(Channel.UNLIMITED)
    items.forEach { queue.trySend(it) }
    queue.close()
    repeat(lanes.coerceAtLeast(1)) {
        launch(Dispatchers.IO) {
            for (item in queue) {
                if (stop()) break
                work(item)
            }
        }
    }
}
