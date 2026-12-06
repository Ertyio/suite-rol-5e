// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** A player character; only [name] is required and a new one is [active] (FR-001, FR-003). */
data class PlayerCharacter(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
    val player: String?,
    val description: String?,
    val bonds: String?,
    val active: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    /** Free tags such as "mercenario" (spec 008 FR-005); the classes and trades are links, not roles. */
    val roles: List<String> = emptyList(),
) {
    /** The reference shown in lists and in `duplicate-name` problems. */
    fun toRef(): PcRef = PcRef(id, name, disambiguator, player, active)

    /**
     * The search document: name, disambiguator, player, description, bonds, roles, known locations and organizations
     * (FR-019, FR-022; spec 008 FR-005, FR-007).
     */
    fun toSearchDocument(
        organizationNames: List<String> = emptyList(),
        locationNames: List<String> = emptyList(),
    ): SearchDocument =
        SearchDocument(
            EntityRef(EntityType.PC, id),
            buildList {
                add(SearchField("name", name, secret = false))
                disambiguator?.let { add(SearchField("disambiguator", it, secret = false)) }
                player?.let { add(SearchField("player", it, secret = false)) }
                description?.let { add(SearchField("description", it, secret = false, markdown = true)) }
                bonds?.let { add(SearchField("bonds", it, secret = false, markdown = true)) }
                if (roles.isNotEmpty()) add(SearchField("tags", roles.joinToString(", "), secret = false))
                if (locationNames.isNotEmpty()) {
                    add(SearchField("locations", locationNames.joinToString(", "), secret = false))
                }
                if (organizationNames.isNotEmpty()) {
                    add(SearchField("organizations", organizationNames.joinToString(", "), secret = false))
                }
            },
        )
}

/** A PC as it is listed. */
data class PcRef(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
    val player: String?,
    val active: Boolean,
)

/** Orders PCs alphabetically ignoring case and accents, then by disambiguator (FR-002); the web groups by `active`. */
val pcOrder: Comparator<PcRef> =
    compareBy<PcRef>(
        { NameKey.of(it.name).value },
        { NameKey.of(it.disambiguator.orEmpty()).value },
    ).thenBy { it.id.toString() }
