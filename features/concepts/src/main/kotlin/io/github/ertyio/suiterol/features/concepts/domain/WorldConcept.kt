// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.concepts.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * A world concept; only [name] is required, [types] are free tags and [secret] is its secret part (spec 014 FR-001,
 * FR-004).
 */
data class WorldConcept(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
    val description: String?,
    val types: List<String>,
    val secret: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    fun toRef(): WorldConceptRef = WorldConceptRef(id, name, disambiguator, types)

    /**
     * The search document: name, disambiguator, description, tags (the types) and the secret part, and, when the
     * concept has a block, its Markdown [commonKnowledge] and the plain text of its bold spans [commonKnowledgeEmphasis]
     * (spec 008 FR-019).
     */
    fun toSearchDocument(
        commonKnowledge: String?,
        commonKnowledgeEmphasis: String?,
    ): SearchDocument =
        SearchDocument(
            EntityRef(EntityType.WORLD_CONCEPT, id),
            buildList {
                add(SearchField("name", name, secret = false))
                disambiguator?.let { add(SearchField("disambiguator", it, secret = false)) }
                description?.let { add(SearchField("description", it, secret = false, markdown = true)) }
                if (types.isNotEmpty()) add(SearchField("tags", types.joinToString(", "), secret = false))
                secret?.let { add(SearchField("secret", it, secret = true, markdown = true)) }
                commonKnowledge?.takeIf { it.isNotBlank() }?.let {
                    add(SearchField("commonKnowledge", it, secret = false, markdown = true))
                }
                commonKnowledgeEmphasis?.takeIf { it.isNotBlank() }?.let {
                    add(SearchField("commonKnowledgeEmphasis", it, secret = false))
                }
            },
        )
}

/** A concept as it is listed: its id, name, disambiguator and types. */
data class WorldConceptRef(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
    val types: List<String>,
)

/** Orders concepts alphabetically ignoring case and accents, then by disambiguator (spec 014 FR-002). */
val worldConceptOrder: Comparator<WorldConceptRef> =
    compareBy<WorldConceptRef>(
        { NameKey.of(it.name).value },
        { NameKey.of(it.disambiguator.orEmpty()).value },
    ).thenBy { it.id.toString() }

/** The suggestion limit of types. */
const val MAX_SUGGESTIONS = 20

/** The types every campaign starts with, always suggested first and in this order (spec 014 FR-003). */
val STARTING_TYPES: List<String> =
    listOf(
        "idioma",
        "cultura",
        "pueblo",
        "material",
        "doctrina",
        "tradición",
        "tecnología",
        "historia",
        "criatura",
        "fenómeno",
    )
