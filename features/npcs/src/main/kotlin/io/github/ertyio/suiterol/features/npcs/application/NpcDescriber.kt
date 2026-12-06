// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs.application

import io.github.ertyio.suiterol.core.entitygraph.EntityDescriber
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import kotlin.uuid.Uuid

/** Describes NPCs to the rest of the system (ADR-0009): summary for lists and the search document. */
class NpcDescriber(
    private val repository: NpcRepository,
    private val locationNames: FrequentedLocationNames,
    private val organizationNames: MemberOrganizationNames,
) : EntityDescriber {
    override val type: EntityType = EntityType.NPC

    override fun summary(id: Uuid): EntitySummary? =
        repository.find(id)?.let {
            EntitySummary(
                EntityRef(EntityType.NPC, it.id),
                it.name,
                it.disambiguator,
                updatedAt = it.updatedAt,
            )
        }

    override fun searchDocument(id: Uuid): SearchDocument? =
        repository.find(id)?.toSearchDocument(locationNames.of(id), organizationNames.of(id))
}
