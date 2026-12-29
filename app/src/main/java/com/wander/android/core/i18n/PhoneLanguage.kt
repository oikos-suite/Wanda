package com.wander.android.core.i18n

/** The language Wanda is shown in on this phone, and what the kolbxyz account last knew of it. */
interface PhoneLanguage {
    /** The chosen language tag, or empty when the app follows the system. */
    var tag: String

    /** The language this phone and the account last agreed on, or empty when they never have. */
    var agreedWithAccount: String

    /** True from a choice made in Wanda until the account has heard of it. */
    var isUntold: Boolean
}
