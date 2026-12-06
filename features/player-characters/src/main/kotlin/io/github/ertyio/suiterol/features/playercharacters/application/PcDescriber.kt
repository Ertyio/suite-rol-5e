// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters.application

import io.github.ertyio.suiterol.core.entitygraph.EntityDescriber
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import kotlin.uuid.Uuid

/** Describes PCs to the rest of the system (ADR-0009): summary (marking the inactive ones) and search document. */
class PcDescriber(
    private val repository: PcRepository,
    private val organizationNames: PcOrganizationNames,
    private val locationNames: PcLocationNames,
) : EntityDescriber {
    override val type: EntityType = EntityType.PC

    override fun summary(id: Uuid): EntitySummary? =
        repository.find(id)?.let {
            EntitySummary(
                EntityRef(EntityType.PC, it.id),
                it.name,
                it.disambiguator,
                inactive = !it.active,
                updatedAt = it.updatedAt,
            )
        }

    override fun searchDocument(id: Uuid): SearchDocument? {
        val pc = repository.find(id) ?: return null
        return pc.toSearchDocument(organizationNames.of(id), locationNames.of(id))
    }
}
