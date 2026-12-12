// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.items.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * An object of the story; only [name] is required, [types] are free tags and [secret] is its secret part (spec 016
 * FR-001, FR-004).
 */
data class Item(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
    val description: String?,
    val types: List<String>,
    val secret: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    fun toRef(): ItemRef = ItemRef(id, name, disambiguator, types)

    /**
     * The search document: name, disambiguator, description, tags (the types) and the secret part (spec 016
     * FR-006).
     */
    fun toSearchDocument(): SearchDocument =
        SearchDocument(
            EntityRef(EntityType.ITEM, id),
            buildList {
                add(SearchField("name", name, secret = false))
                disambiguator?.let { add(SearchField("disambiguator", it, secret = false)) }
                description?.let { add(SearchField("description", it, secret = false, markdown = true)) }
                if (types.isNotEmpty()) add(SearchField("tags", types.joinToString(", "), secret = false))
                secret?.let { add(SearchField("secret", it, secret = true, markdown = true)) }
            },
        )
}

/** An object as it is listed: its id, name, disambiguator and types. */
data class ItemRef(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
    val types: List<String>,
)

/** Orders objects alphabetically ignoring case and accents, then by disambiguator (spec 016 FR-002). */
val itemOrder: Comparator<ItemRef> =
    compareBy<ItemRef>(
        { NameKey.of(it.name).value },
        { NameKey.of(it.disambiguator.orEmpty()).value },
    ).thenBy { it.id.toString() }

/** The suggestion limit of types. */
const val MAX_SUGGESTIONS = 20

/** The types every campaign starts with, always suggested first and in this order (spec 016 FR-003). */
val STARTING_TYPES: List<String> =
    listOf(
        "reliquia",
        "mágico",
        "mundano",
        "material",
        "arma",
        "documento",
        "tesoro",
    )
