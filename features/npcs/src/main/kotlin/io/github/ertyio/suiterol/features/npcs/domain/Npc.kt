// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** A non-player character of the campaign; only [name] is required and [roles] are free tags (FR-010, FR-011). */
data class Npc(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
    val description: String?,
    val motivations: String?,
    val roles: List<String>,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    /** The reference shown in lists and in `duplicate-name` problems (FR-014). */
    fun toRef(): NpcRef = NpcRef(id, name, disambiguator)

    /** The search document: name, disambiguator, description, motivations and tags (FR-026). */
    fun toSearchDocument(locationNames: List<String> = emptyList()): SearchDocument =
        SearchDocument(
            EntityRef(EntityType.NPC, id),
            buildList {
                add(SearchField("name", name, secret = false))
                disambiguator?.let { add(SearchField("disambiguator", it, secret = false)) }
                description?.let { add(SearchField("description", it, secret = false)) }
                motivations?.let { add(SearchField("motivations", it, secret = false)) }
                if (roles.isNotEmpty()) add(SearchField("tags", roles.joinToString(", "), secret = false))
                if (locationNames.isNotEmpty()) {
                    add(SearchField("locations", locationNames.joinToString(", "), secret = false))
                }
            },
        )
}

/** An NPC as it is listed: its id, name and disambiguator. */
data class NpcRef(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
)

/** Orders NPCs alphabetically ignoring case and accents, then by disambiguator (FR-014). */
val npcOrder: Comparator<NpcRef> =
    compareBy<NpcRef>(
        { NameKey.of(it.name).value },
        { NameKey.of(it.disambiguator.orEmpty()).value },
    ).thenBy { it.id.toString() }

/** The suggestion limit of roles (plan 004 section 2.6). */
const val MAX_SUGGESTIONS = 20
