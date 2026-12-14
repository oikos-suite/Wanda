package com.wander.android.ui.components

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.ui.geometry.Offset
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
internal fun dialogTextBounds(text: String): Rect? = openDialog()?.window?.decorView?.let { textBounds(it, text) }

/** Where [activity]'s own window shows [text], as [dialogTextBounds] finds it in a dialog. */
internal fun windowTextBounds(activity: Activity, text: String): Rect? = textBounds(activity.window.decorView, text)

/**
 * Where an open popup, such as the dock's shortcuts, shows [text], in the activity's window: a
 * popup is a window of its own placed at its layout's x and y, which a finger in the activity's
 * window has to add.
 */
internal fun popupTextBounds(activity: Activity, text: String): Rect? =
    openPopups(activity.windowManager)
        .firstNotNullOfOrNull { popup ->
            val params = popup.layoutParams as WindowManager.LayoutParams
            textBounds(popup, text)?.translate(Offset(params.x.toFloat(), params.y.toFloat()))
        }

private fun textBounds(view: View, text: String): Rect? {
    val root = composeRoot(view) ?: return null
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
