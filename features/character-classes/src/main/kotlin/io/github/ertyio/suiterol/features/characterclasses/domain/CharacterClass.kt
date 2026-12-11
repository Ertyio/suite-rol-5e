// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** The search field that holds the Markdown of the common knowledge block (spec 008 FR-019). */
const val COMMON_KNOWLEDGE_FIELD = "commonKnowledge"

/** The search field that holds the plain text of the bold spans of the block (spec 008 FR-019). */
const val COMMON_KNOWLEDGE_EMPHASIS_FIELD = "commonKnowledgeEmphasis"

/**
 * A class or a trade (spec 008 FR-001): a [name], unique in the campaign ignoring case and accents, and an optional
 * [description] (spec 014 FR-015, Markdown with mentions). It has no disambiguator and no secret part; its common
 * knowledge block belongs to `features/knowledge`.
 */
data class CharacterClass(
    val id: Uuid,
    val name: String,
    val createdAt: Instant,
    val updatedAt: Instant,
    val description: String? = null,
) {
    fun toRef(): CharacterClassRef = CharacterClassRef(id, name)

    /**
     * The search document (FR-003): the name, the description (spec 014 FR-015) and, when the class has a block, its
     * Markdown [commonKnowledge] and the plain text of its bold spans [commonKnowledgeEmphasis] (FR-019).
     */
    fun toSearchDocument(
        commonKnowledge: String?,
        commonKnowledgeEmphasis: String?,
    ): SearchDocument =
        SearchDocument(
            EntityRef(EntityType.CHARACTER_CLASS, id),
            buildList {
                add(SearchField("name", name, secret = false))
                description?.takeIf { it.isNotBlank() }?.let {
                    add(SearchField("description", it, secret = false, markdown = true))
                }
                commonKnowledge?.takeIf { it.isNotBlank() }?.let {
                    add(SearchField(COMMON_KNOWLEDGE_FIELD, it, secret = false, markdown = true))
                }
                commonKnowledgeEmphasis?.takeIf { it.isNotBlank() }?.let {
                    add(SearchField(COMMON_KNOWLEDGE_EMPHASIS_FIELD, it, secret = false))
                }
            },
        )
}

/** A class as it is listed: its id and name. */
data class CharacterClassRef(
    val id: Uuid,
    val name: String,
)

/** Orders classes alphabetically ignoring case and accents (FR-001). */
val characterClassOrder: Comparator<CharacterClassRef> =
    compareBy<CharacterClassRef> { NameKey.of(it.name).value }.thenBy { it.id.toString() }
