// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** An organization; only [name] is required, [types] are free tags and [secret] is its secret part (FR-012, FR-017). */
data class Organization(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
    val description: String?,
    val types: List<String>,
    val secret: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    fun toRef(): OrganizationRef = OrganizationRef(id, name, disambiguator)

    /**
     * The search document: name, disambiguator, description, tags and the secret part, and, when the organization has a
     * block, its Markdown [commonKnowledge] and the plain text of its bold spans [commonKnowledgeEmphasis]
     * (spec 008 FR-019).
     */
    fun toSearchDocument(
        commonKnowledge: String? = null,
        commonKnowledgeEmphasis: String? = null,
    ): SearchDocument =
        SearchDocument(
            EntityRef(EntityType.ORGANIZATION, id),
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

/** An organization as it is listed: its id, name and disambiguator. */
data class OrganizationRef(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
)

/** Orders organizations alphabetically ignoring case and accents, then by disambiguator (FR-012). */
val organizationOrder: Comparator<OrganizationRef> =
    compareBy<OrganizationRef>(
        { NameKey.of(it.name).value },
        { NameKey.of(it.disambiguator.orEmpty()).value },
    ).thenBy { it.id.toString() }

/** The suggestion limit of types. */
const val MAX_SUGGESTIONS = 20
