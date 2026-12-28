package com.wander.android.core.audio.fingerprint

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager

/**
 * How many tracks the library analysis works on at once, on this device, right now.
 *
 * One, unless the phone is charging with Wander off screen (or the person pressed "measure now").
 * Charging alone is not enough: a phone plugged into a car or a computer is often in use, and
 * four lanes of decode and inference then starve the screen. Then as many as the
 * device can carry: half its cores — the other half decode, fetch and keep the phone responsive —
 * and no more than its free memory allows, since every lane holds an interpreter of about 120 MB
 * (see [InterpreterPool]) and up to twelve minutes of decoded audio. A low-RAM device stays at one.
 *
 * Pure arithmetic in [lanesFor], so the rule is testable without a phone.
 */
internal object AnalysisLanes {

    /** Working memory one lane may use: an interpreter plus a long track's samples. */
    const val BYTES_PER_LANE = 150L * 1024 * 1024

    /** Never more than this, whatever the device: past it the network, not the CPU, is the limit. */
    const val MAX_LANES = 4

    fun current(context: Context, explicit: Boolean): Int {
        val charging = context.getSystemService(BatteryManager::class.java)?.isCharging == true
        val activity = context.getSystemService(ActivityManager::class.java)
        val memory = ActivityManager.MemoryInfo().also { activity?.getMemoryInfo(it) }
        return lanesFor(
            fast = isFast(charging = charging, explicit = explicit, onScreen = onScreen()),
            cores = Runtime.getRuntime().availableProcessors(),
            availableBytes = memory.availMem,
            lowRam = activity?.isLowRamDevice ?: true
        )
    }

    /** Whether the analysis may run wide: asked for by hand, or charging while nobody watches. */
    fun isFast(charging: Boolean, explicit: Boolean, onScreen: Boolean): Boolean =
        explicit || (charging && !onScreen)

    /** Whether this process has a visible activity; a foreground service alone does not count. */
    private fun onScreen(): Boolean {
        val state = ActivityManager.RunningAppProcessInfo().also(ActivityManager::getMyMemoryState)
        return state.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
    }

    /**
     * The lane count for a device with [cores] cores and [availableBytes] free.
     *
     * A quarter of the free memory is the most the analysis takes: the rest belongs to whatever
     * the person is doing, and to the player, which must never be the thing that gets killed.
     */
    fun lanesFor(fast: Boolean, cores: Int, availableBytes: Long, lowRam: Boolean): Int {
        if (!fast || lowRam) return 1
        val byCores = cores / 2
        val byMemory = (availableBytes / 4 / BYTES_PER_LANE).toInt()
        return minOf(MAX_LANES, byCores, byMemory).coerceAtLeast(1)
    }
}
