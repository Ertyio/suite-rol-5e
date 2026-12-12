// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityType

/** The fields whose matches count as a match "in the name" (FR-024): the name and its disambiguator. */
val NAME_GROUP: Set<String> = setOf("name", "disambiguator")

/**
 * The field of an information item that holds the text of its strong-emphasis spans (spec 007 FR-016). It is a
 * text field, never in the name group; a match in it makes the item a strong match and is shown as a match in `text`.
 */
const val EMPHASIS_FIELD = "emphasis"

/** The field of a source (organization, location, class) that holds the Markdown of its common knowledge block. */
const val COMMON_KNOWLEDGE_FIELD = "commonKnowledge"

/** The field of a source that holds the text of the bold spans of its block (spec 008 FR-019). */
const val COMMON_KNOWLEDGE_EMPHASIS_FIELD = "commonKnowledgeEmphasis"

/** The field of an alias found in the main text (`description`) of an entity (spec 017 FR-004). */
const val ALIAS_FIELD = "alias"

/** The field of an alias found in the secret part (`secret`) of an entity (spec 017 FR-005). */
const val SECRET_ALIAS_FIELD = "secretAlias"

/** The Markdown fields whose alias marks are indexed, and the field each one's aliases go to (spec 017 plan 2.3). */
val ALIAS_SOURCES: Map<String, String> = mapOf("description" to ALIAS_FIELD, "secret" to SECRET_ALIAS_FIELD)

/** The fields that hold one alias per row. */
val ALIAS_FIELDS: Set<String> = ALIAS_SOURCES.values.toSet()

/**
 * The emphasis fields and the field each one is shown as: a match in the spans of bold text is shown as a match in
 * the text it repeats (spec 007 FR-016, spec 008 FR-019).
 */
val EMPHASIS_FIELDS: Map<String, String> =
    mapOf(
        EMPHASIS_FIELD to "text",
        COMMON_KNOWLEDGE_EMPHASIS_FIELD to COMMON_KNOWLEDGE_FIELD,
    )

/** The field a match in [field] is shown as: the emphasis spans are part of the text they repeat. */
fun displayedField(field: String): String = EMPHASIS_FIELDS[field] ?: field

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
