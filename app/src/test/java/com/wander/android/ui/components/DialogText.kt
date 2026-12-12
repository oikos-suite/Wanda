package com.wander.android.ui.components

import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.children

/**
 * Where the open dialog shows [text], in its window, to aim a finger at: the bounds of the
 * clickable thing that says it, or reads it out as an icon's description, since a click merges its
 * children's text into itself. Null when no dialog is open or nothing in it says [text].
 */
internal fun dialogTextBounds(text: String): Rect? {
    val root = openDialog()?.window?.decorView?.let(::composeRoot) ?: return null
    return root.semanticsOwner.getAllSemanticsNodes(mergingEnabled = true)
        .firstOrNull { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true ||
                node.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(text) == true
        }
        ?.boundsInWindow
}

private fun composeRoot(view: View): ViewRootForTest? = when (view) {
    is ViewRootForTest -> view
    is ViewGroup -> view.children.firstNotNullOfOrNull(::composeRoot)
    else -> null
}
