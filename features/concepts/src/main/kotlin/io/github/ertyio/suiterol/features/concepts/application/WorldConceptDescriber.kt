// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.concepts.application

import io.github.ertyio.suiterol.core.entitygraph.EntityDescriber
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import kotlin.uuid.Uuid

/** Describes concepts to the rest of the system (ADR-0009): summary and search document (secret marked). */
class WorldConceptDescriber(
    private val repository: WorldConceptRepository,
    private val knowledge: WorldConceptCommonKnowledge,
) : EntityDescriber {
    override val type: EntityType = EntityType.WORLD_CONCEPT

    override val porting: PortableContributor = WorldConceptPorting(repository)

    override fun summary(id: Uuid): EntitySummary? =
        repository.find(id)?.let {
            EntitySummary(
                EntityRef(EntityType.WORLD_CONCEPT, it.id),
                it.name,
                it.disambiguator,
                updatedAt = it.updatedAt,
            )
        }

    override fun searchDocument(id: Uuid): SearchDocument? =
        repository.find(id)?.let { searchDocumentOf(it, knowledge) }
}
