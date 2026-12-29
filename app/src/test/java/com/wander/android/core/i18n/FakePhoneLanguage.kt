package com.wander.android.core.i18n

/** A phone that remembers what it is told, as [AppLocaleStore] does. */
internal class FakePhoneLanguage(
    override var tag: String = "",
    override var agreedWithAccount: String = "",
    override var isUntold: Boolean = false
) : PhoneLanguage
