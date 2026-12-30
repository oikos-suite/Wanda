package com.wander.android.data.report

import android.app.ActivityManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.StatFs
import com.wander.android.core.crash.AppVersion
import com.wander.android.core.i18n.AppLocaleStore
import com.wander.android.core.security.SecureStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** The app's build and the phone it runs on, for a [BugReport]. Never the phone's own name, which people choose. */
internal class PhoneFacts @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val language: AppLocaleStore,
    private val storage: SecureStorage
) {
    fun lines(): List<String> {
        val screen = context.resources.configuration
        val memory = context.getSystemService(ActivityManager::class.java)
        val disk = StatFs(context.filesDir.path)
        val isDark = screen.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        return listOf(
            "Wanda: ${AppVersion.text()}",
            "Installed by: ${installer()?.let(::plain) ?: "not recorded"}",
            "Android: ${plain(Build.VERSION.RELEASE)} (API ${Build.VERSION.SDK_INT})",
            "Phone: ${plain(Build.MANUFACTURER)} ${plain(Build.MODEL)}",
            "Language: ${plain(screen.locales[0].stripExtensions().toLanguageTag())}, " +
                "chosen in Wanda: ${language.tag.ifEmpty { null }?.let(::plain) ?: "none"}",
            "Text size: ${screen.fontScale}",
            "Dark mode: ${onOff(isDark)}, theme in Wanda: ${storage.displayPrefs.themeMode.value.ifEmpty { "SYSTEM" }}",
            "Free storage: ${disk.availableBytes / BYTES_PER_MB} MB",
            "Memory for the app: ${memory.memoryClass} MB" + if (memory.isLowRamDevice) ", low-memory phone" else ""
        )
    }

    private fun installer(): String? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getInstallerPackageName(context.packageName)
    }

    private companion object {
        const val BYTES_PER_MB = 1024L * 1024
    }
}

internal fun onOff(on: Boolean): String = if (on) "on" else "off"

/** What the maker of the phone or another app wrote, held to what a model, a version or a package name needs. */
internal fun plain(value: String): String = value.filter { it in PlainCharacters }.take(MAX_PLAIN)

private val PlainCharacters = (('a'..'z') + ('A'..'Z') + ('0'..'9') + " ._()+-".toList()).toSet()
private const val MAX_PLAIN = 60
