package com.wander.android.data.report

import androidx.compose.runtime.Immutable

/**
 * What a bug report says, shown on its page and shared as [text], word for word the same.
 *
 * Always in English, whatever the app's language: it is read by whoever fixes the bug.
 */
@Immutable
data class BugReport(
    val sections: List<Section>,
    /** Whether Wanda has crashes of its own on file, which can be deleted. */
    val hasCrashes: Boolean
) {
    @Immutable
    data class Section(val title: String, val body: String)

    val text: String = sections.joinToString("\n\n", postfix = "\n") { "${it.title}\n${it.body}" }
}
