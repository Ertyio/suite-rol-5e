// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.domain

/**
 * The comparison key of a name: two names are "the same" when their keys are equal (spec 004 §4).
 *
 * The key is the text trimmed, with inner runs of whitespace collapsed to one space, lowercased and
 * with diacritics removed. Folding is a pure Kotlin table covering the Latin-1 Supplement and
 * Latin Extended-A letters that decompose into a base letter plus a mark (the same ones the FTS5
 * `unicode61 remove_diacritics 2` tokenizer folds), plus any combining mark (U+0300..U+036F).
 * Letters without a decomposition (ß, æ, œ, ø, đ, ł, ð, þ) are only lowercased.
 */
@JvmInline
value class NameKey private constructor(
    val value: String,
) {
    companion object {
        /** Builds the key of [text]. */
        fun of(text: String): NameKey {
            val collapsed =
                text
                    .trim()
                    .split(WHITESPACE)
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
            val folded = StringBuilder(collapsed.length)
            for (char in collapsed.lowercase()) {
                if (char in COMBINING_MARKS) continue
                folded.append(FOLD[char] ?: char)
            }
            return NameKey(folded.toString())
        }

        private val WHITESPACE = Regex("\\s+")
        private val COMBINING_MARKS = '\u0300'..'\u036F'

        private val FOLD: Map<Char, Char> =
            buildMap {
                val groups =
                    mapOf(
                        'a' to "àáâãäåāăą",
                        'c' to "çćĉċč",
                        'd' to "ď",
                        'e' to "èéêëēĕėęě",
                        'g' to "ĝğġģ",
                        'h' to "ĥ",
                        'i' to "ìíîïĩīĭįİ",
                        'j' to "ĵ",
                        'k' to "ķ",
                        'l' to "ĺļľ",
                        'n' to "ñńņň",
                        'o' to "òóôõöōŏő",
                        'r' to "ŕŗř",
                        's' to "śŝşš",
                        't' to "ţť",
                        'u' to "ùúûüũūŭůűų",
                        'w' to "ŵ",
                        'y' to "ýÿŷ",
                        'z' to "źżž",
                    )
                for ((base, accented) in groups) {
                    for (char in accented) put(char, base)
                }
            }
    }
}
