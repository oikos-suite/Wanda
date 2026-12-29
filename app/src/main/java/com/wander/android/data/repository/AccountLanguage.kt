package com.wander.android.data.repository

import android.util.Log
import com.wander.android.core.i18n.AppLocaleStore
import com.wander.android.core.i18n.PhoneLanguage
import com.wander.android.core.i18n.supportedAppLocales
import com.wander.android.core.network.loggableMessage
import com.wander.android.data.sources.agro.KolbxyzApi
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps Wanda in the language of the kolbxyz account, which is the same in every service.
 *
 * The account's language wins when somebody signs in. From then on the last choice does, wherever it
 * was made: in Wanda, in the phone's own settings, or in another service. "System default" is a
 * choice for this phone alone, since it names no language, and lasts until the account's changes.
 *
 * Asked once each time the app comes to the front, never in the background. Without a network the
 * choice stays on the phone and is told the next time.
 */
@Singleton
internal class AccountLanguage(
    private val api: KolbxyzApi,
    private val phone: PhoneLanguage,
    private val scope: CoroutineScope
) {
    @Inject
    constructor(api: KolbxyzApi, store: AppLocaleStore) :
        this(api, store, CoroutineScope(Dispatchers.IO + SupervisorJob()))

    private val oneAtATime = Mutex()

    private val _followed = MutableStateFlow("")

    /** The last language taken from the account since the app started, for whoever has to redraw. */
    val followed: StateFlow<String> = _followed.asStateFlow()

    /** Whether a choice made here is one for every service. */
    val isShared: Boolean get() = api.isSignedIn && phone.agreedWithAccount.isNotEmpty()

    /** Somebody chose [tag] in Wanda's settings: at once here, and everywhere else after. */
    fun choose(tag: String) {
        phone.tag = tag
        phone.isUntold = api.isSignedIn && languageOf(tag).isNotEmpty()
        keepUp()
    }

    /** Somebody has just signed in: whatever was agreed was with the account before. */
    fun arrived() {
        phone.agreedWithAccount = ""
        phone.isUntold = false
        keepUp()
    }

    fun keepUp(): Job = scope.launch {
        if (!api.isSignedIn) return@launch
        oneAtATime.withLock {
            api.language()
                .onSuccess { account -> if (account.isKept) settle(account.language) }
                .onFailure { log("asked", it) }
        }
    }

    /** What the phone says is read here, after the account has answered: it may have changed. */
    private suspend fun settle(account: String?) {
        val here = languageOf(phone.tag)
        val agreed = phone.agreedWithAccount
        val chosenHere = here.isNotEmpty() && here != agreed
        when {
            chosenHere && (phone.isUntold || agreed.isNotEmpty() || account == null) -> tell(here)
            account != null && account != agreed && isShipped(account) -> follow(account)
        }
    }

    private suspend fun tell(language: String) {
        api.chooseLanguage(language)
            .onSuccess { taken ->
                // Nothing to tell again when it was not taken: an older account keeps no language.
                phone.isUntold = false
                if (taken) phone.agreedWithAccount = language
            }
            .onFailure { log("told", it) }
    }

    private fun follow(language: String) {
        phone.agreedWithAccount = language
        if (languageOf(phone.tag) == language) return
        phone.tag = language
        _followed.value = language
    }

    /** `fr` for `fr-CA`: the account keeps a language, and the phone may name a country with it. */
    private fun languageOf(tag: String): String = Locale.forLanguageTag(tag).language

    private fun isShipped(language: String): Boolean =
        supportedAppLocales().any { it.locale.language == language && !it.isSystemDefault }

    private fun log(what: String, error: Throwable) {
        Log.w(TAG, "The account's language could not be $what: ${error.loggableMessage()}")
    }

    private companion object {
        const val TAG = "AccountLanguage"
    }
}
