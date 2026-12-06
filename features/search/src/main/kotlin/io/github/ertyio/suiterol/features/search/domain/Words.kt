// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey

/** The fields whose matches count as a match "in the name" (FR-024): the name and its disambiguator. */
val NAME_GROUP: Set<String> = setOf("name", "disambiguator")

/**
 * The field of an information item that holds the text of its strong-emphasis spans (spec 007 FR-016). It is a
 * text field, never in the name group; a match in it makes the item a strong match and is shown as a match in `text`.
 */
const val EMPHASIS_FIELD = "emphasis"

/** The field a match in [field] is shown as: the emphasis spans are part of the text. */
fun displayedField(field: String): String = if (field == EMPHASIS_FIELD) "text" else field

private val NOT_WORD = Regex("[^\\p{L}\\p{N}]+")

/**
 * The searched words of [text]: split on anything that is not a letter or digit, lowercased and without
 * diacritics (the same folding as the index), without repeats, in order of appearance.
 */
fun searchedWords(text: String): List<String> =
    text
        .split(NOT_WORD)
        .filter { it.isNotEmpty() }
        .map { NameKey.of(it).value }
        .distinct()

/**
 * Very common Spanish words that are ignored in a query that has other words (FR-030): articles,
 * prepositions and contractions, conjunctions. Folded (lowercase, no diacritics) like the searched words.
 */
val STOP_WORDS: Set<String> =
    (
        "el la los las lo un una unos unas " +
            "a al de del en con por para sin sobre entre hacia desde hasta " +
            "y e o u ni que"
    ).split(" ").toSet()

/**
 * [words] (already folded) without the stop words, unless every word is one: then they are searched as usual.
 */
fun withoutStopWords(words: List<String>): List<String> {
    val rest = words.filter { it !in STOP_WORDS }
    return rest.ifEmpty { words }
}
