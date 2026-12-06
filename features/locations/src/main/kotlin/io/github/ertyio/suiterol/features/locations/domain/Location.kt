// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** A place of the campaign, optionally inside another one ([parentId]); [types] are free tags (FR-018). */
data class Location(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
    val description: String?,
    val types: List<String>,
    val parentId: Uuid?,
    val createdAt: Instant,
    val updatedAt: Instant,
    /** The secret part, stored apart from the description (FR-017). */
    val secret: String? = null,
) {
    /** The reference shown in paths, children and the tree (FR-014). */
    fun toRef(): LocationRef = LocationRef(id, name, disambiguator)

    /**
     * The search document: name, disambiguator, description, tags and the secret part, and, when the location has a
     * block, its Markdown [commonKnowledge] and the plain text of its bold spans [commonKnowledgeEmphasis]
     * (spec 008 FR-019).
     */
    fun toSearchDocument(
        commonKnowledge: String? = null,
        commonKnowledgeEmphasis: String? = null,
    ): SearchDocument =
        SearchDocument(
            EntityRef(EntityType.LOCATION, id),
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

/** A location as it is listed: its id, name and disambiguator. */
data class LocationRef(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
)

/** A node of the location tree; [children] are ordered like every level (FR-020). */
data class LocationNode(
    val ref: LocationRef,
    val children: List<LocationNode>,
)

/** Orders locations alphabetically ignoring case and accents, then by disambiguator (FR-020). */
val locationOrder: Comparator<LocationRef> =
    compareBy<LocationRef>(
        { NameKey.of(it.name).value },
        { NameKey.of(it.disambiguator.orEmpty()).value },
    ).thenBy { it.id.toString() }

/** The suggestion limit of type tags (plan 004 section 2.6). */
const val MAX_SUGGESTIONS = 20
