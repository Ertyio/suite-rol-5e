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

/**
 * The field of the labels of an entity's free relations (spec 009 FR-018). A match in it is shown as such, is not weak
 * and is only exact or by prefix: a label that merely looks like the query ("hermano" for "hermana") finds nothing.
 */
const val RELATIONS_FIELD = "relations"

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

/**
 * The weak-field rule (spec 008 plan section 2.3, replacing the information-only rule of spec 007 FR-016): a field
 * is weak when a match in it says little about what the entity is, the text of an information item or a common
 * knowledge block. A result is weak when every field it matches in is weak.
 */
fun isWeakField(
    type: EntityType,
    field: String,
): Boolean = (type == EntityType.INFORMATION && field == "text") || field == COMMON_KNOWLEDGE_FIELD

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
