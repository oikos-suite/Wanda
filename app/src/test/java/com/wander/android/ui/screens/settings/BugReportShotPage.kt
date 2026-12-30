package com.wander.android.ui.screens.settings

import androidx.compose.runtime.Composable
import com.wander.android.data.report.BugReport

/** The bug report's page in its real frame, on a phone that froze once and crashed once. */
@Composable
internal fun BugReportShotPage(
    dark: Boolean,
    state: BugReportUiState = BugReportUiState(SampleReport),
    onShare: () -> Unit = {},
    onDeleteCrashes: () -> Unit = {}
) = ShotFrame(dark) {
    BugReportPage(state, ShotInsets, onBack = {}, onShare = onShare, onDeleteCrashes = onDeleteCrashes)
}

private const val MAP = "b4d586142a372c05eb519b57bdb39732ce75a5c60531fb90cf2a2ee62dd4684d"

internal val SampleReport = BugReport(
    sections = listOf(
        BugReport.Section(
            "Wanda and the phone",
            """
            Wanda: 1.11.1 (11101), release, map $MAP
            Installed by: dev.imranr.obtainium
            Android: 16 (API 36)
            Phone: Google Pixel 8 Pro
            Language: fr-FR, chosen in Wanda: none
            Text size: 1.0
            Dark mode: on, theme in Wanda: SYSTEM
            Free storage: 48213 MB
            Memory for the app: 256 MB
            """.trimIndent()
        ),
        BugReport.Section(
            "Music and playback",
            """
            Connected: On this device, Subsonic, YouTube Music
            Library: 8412 tracks (6120 Subsonic, 1904 YouTube Music, 388 On this device), 702 albums, 31 playlists, 12904 plays
            Audio offload for songs: on, Bluetooth output: off
            Speed: 1.0, pitch: 1.0
            Subsonic quality: ORIGINAL on Wi-Fi, KBPS_192 on mobile data
            Deezer quality: AUTO
            Loudness: AUTO, 0 dB
            Ready the next track: on, skip silence: off, offline mode: off
            """.trimIndent()
        ),
        BugReport.Section(
            "The last times Wanda stopped, by Android's record",
            """
            2026-12-30T09:35:12Z crashed, on screen, status 0
            2026-12-29T21:04:55Z froze (ANR), on screen, status 6
            2026-12-28T07:12:40Z the app was updated, in the background, status 0
            """.trimIndent()
        ),
        BugReport.Section(
            "Freeze, 2026-12-29T21:04:55Z froze (ANR), on screen, status 6",
            """
            Main thread: Blocked
                at ks1.c(SourceFile:51)
                - waiting to lock ks1, held by thread 23
                at android.os.Handler.dispatchMessage(Handler.java:106)
            Thread 23: Native
                native libc.so (read)
                at libcore.io.Linux.readBytes(Native Method)
                - locked ks1
            """.trimIndent()
        ),
        BugReport.Section(
            "Crash 1 of 1",
            """
            When: 2026-12-30T09:35:12Z
            Version: 1.11.1 (11101), release, map $MAP
            Thread: main
            java.lang.IllegalStateException
                at a0.b(SourceFile:12)
                at ks1.invokeSuspend(SourceFile:204)
                at android.os.Looper.loop(Looper.java:288)
            Caused by: java.lang.NullPointerException: Attempt to invoke virtual method 'int java.lang.String.length()' on a null object reference
                at mv0.a(SourceFile:33)
                ... 14 more left out
            """.trimIndent()
        )
    ),
    hasCrashes = true
)
