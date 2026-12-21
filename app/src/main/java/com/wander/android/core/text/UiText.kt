package com.wander.android.core.text

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

/**
 * Something to tell the listener, resolved against resources only where it is shown, so it follows
 * the app's language and can be raised by code that has no business holding a Context.
 */
sealed interface UiText {

    fun resolve(context: Context): String

    /** A string resource and its format arguments, any of which can itself be a [UiText]. */
    data class Resource(@param:StringRes val id: Int, val args: List<Any> = emptyList()) : UiText {
        override fun resolve(context: Context): String = context.getString(id, *args.resolved(context))
    }

    /** A counted string: [quantity] picks the form and is its first argument. */
    data class Plural(@param:PluralsRes val id: Int, val quantity: Int, val args: List<Any> = emptyList()) : UiText {
        override fun resolve(context: Context): String =
            context.resources.getQuantityString(id, quantity, quantity, *args.resolved(context))
    }

    /** Text already in the listener's language: localized by whoever raised it. */
    data class Verbatim(val text: String) : UiText {
        override fun resolve(context: Context): String = text
    }
}

/** A [UiText.Resource] with its arguments inline. */
fun uiText(@StringRes id: Int, vararg args: Any): UiText = UiText.Resource(id, args.toList())

private fun List<Any>.resolved(context: Context): Array<Any> =
    map { if (it is UiText) it.resolve(context) else it }.toTypedArray()
