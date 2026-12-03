package com.wander.android.ui.screens.replay

import java.text.Normalizer

/**
 * The receipt's barcode is a real one. It is Code 39, which any phone camera or barcode app reads,
 * and it spells the year's number one song: the only place in the story that says it without
 * saying it.
 *
 * Code 39 knows capitals, digits, space and `-.$/+%`, so the title is folded to that: accents
 * dropped, letters raised, anything else left out, and cut to a length a camera can still resolve
 * across a phone screen.
 */
internal object ReplayCode39 {
    /**
     * Widths, in narrow units, of every bar and gap between the start and stop stars, bars first.
     * A wide element is [WIDE] units; each character is followed by a one-unit gap.
     */
    fun widths(message: String): List<Int> =
        (START_STOP + fold(message) + START_STOP).flatMap { char ->
            val pattern = PATTERNS.getValue(char)
            pattern.map { if (it == '1') WIDE else 1 } + 1
        }.dropLast(1)

    /** What [widths] actually encodes. */
    fun fold(message: String): String =
        Normalizer.normalize(message, Normalizer.Form.NFD)
            .replace(MARKS, "")
            .uppercase()
            .filter { it in PATTERNS && it != START_STOP }
            .trim()
            .take(MAX_CHARS)

    private val MARKS = Regex("\\p{M}+")

    private const val START_STOP = '*'
    private const val WIDE = 3

    /** Past this the narrowest bar gets too thin for a camera at arm's length. */
    private const val MAX_CHARS = 16

    /** Bar, gap, bar… nine elements, 1 for wide. Exactly three are wide in each. */
    private val PATTERNS: Map<Char, String> = mapOf(
        '0' to "000110100", '1' to "100100001", '2' to "001100001", '3' to "101100000",
        '4' to "000110001", '5' to "100110000", '6' to "001110000", '7' to "000100101",
        '8' to "100100100", '9' to "001100100", 'A' to "100001001", 'B' to "001001001",
        'C' to "101001000", 'D' to "000011001", 'E' to "100011000", 'F' to "001011000",
        'G' to "000001101", 'H' to "100001100", 'I' to "001001100", 'J' to "000011100",
        'K' to "100000011", 'L' to "001000011", 'M' to "101000010", 'N' to "000010011",
        'O' to "100010010", 'P' to "001010010", 'Q' to "000000111", 'R' to "100000110",
        'S' to "001000110", 'T' to "000010110", 'U' to "110000001", 'V' to "011000001",
        'W' to "111000000", 'X' to "010010001", 'Y' to "110010000", 'Z' to "011010000",
        '-' to "010000101", '.' to "110000100", ' ' to "011000100", '$' to "010101000",
        '/' to "010100010", '+' to "010001010", '%' to "000101010", '*' to "010010100"
    )
}
