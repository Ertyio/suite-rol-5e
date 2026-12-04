// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.domain

private const val MIN_FUZZY_LENGTH = 4
private const val LONG_WORD_LENGTH = 8
private const val SHORT_WORD_EDITS = 1
private const val LONG_WORD_EDITS = 2

/** Edits allowed for a searched word of [length] characters: 0 below 4, 1 for 4-7, 2 from 8 (FR-029). */
fun allowedEdits(length: Int): Int =
    when {
        length < MIN_FUZZY_LENGTH -> 0
        length < LONG_WORD_LENGTH -> SHORT_WORD_EDITS
        else -> LONG_WORD_EDITS
    }

/** Smallest length an indexed term may have to be a candidate for [word]. */
fun minimumTermLength(word: String): Int = maxOf(1, word.length - allowedEdits(word.length))

/**
 * The [vocabulary] terms that approximate [word] (already folded): terms with a beginning, of a length that
 * differs from the word's by at most the allowed edits, within the allowed distance of the word. A word
 * shorter than 4 characters has no candidates. Terms that already start with [word] are left out, because
 * the prefix match finds them.
 */
fun fuzzyCandidates(
    word: String,
    vocabulary: Collection<String>,
): List<String> {
    val edits = allowedEdits(word.length)
    if (edits == 0) return emptyList()
    val shortest = word.length - edits
    val longest = word.length + edits
    return vocabulary.filter { term ->
        !term.startsWith(word) &&
            term.length >= shortest &&
            (shortest..minOf(longest, term.length)).any { length ->
                optimalStringAlignment(word, term.substring(0, length)) <= edits
            }
    }
}
