package com.wander.android.core.backup

import java.security.SecureRandom

/**
 * What opens the vault for somebody who has no passphrase: they sign in with a passkey, and that
 * proves who they are without giving anything to decrypt with.
 *
 * Twenty of the thirty-two characters of Crockford's base32, a hundred bits, in groups to copy onto
 * paper. That alphabet leaves out I, L, O and U, so nothing in a code can be read two ways, and
 * [read] takes what people type for them anyway.
 */
internal object VaultCode {
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private const val LENGTH = 20
    private const val GROUP = 4
    private val random = SecureRandom()

    fun new(): String = grouped(String(CharArray(LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] }))

    /** [typed] as [new] wrote it, or null when it is not a code. */
    fun read(typed: String): String? {
        val characters = typed.uppercase()
            .filterNot { it.isWhitespace() || it in DASHES }
            .replace('O', '0').replace('I', '1').replace('L', '1')
        return characters.takeIf { it.length == LENGTH && it.all(ALPHABET::contains) }?.let(::grouped)
    }

    private fun grouped(characters: String): String = characters.chunked(GROUP).joinToString("-")

    /** The hyphen, and what keyboards turn it into. */
    private const val DASHES = "-\u2010\u2011\u2012\u2013\u2014\u2212"
}
