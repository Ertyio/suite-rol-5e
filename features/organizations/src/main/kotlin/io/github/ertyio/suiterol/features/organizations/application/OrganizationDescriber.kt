// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations.application

import io.github.ertyio.suiterol.core.entitygraph.EntityDescriber
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import kotlin.uuid.Uuid

/** Describes organizations to the rest of the system (ADR-0009): summary and search document (secret marked). */
class OrganizationDescriber(
    private val repository: OrganizationRepository,
    private val knowledge: OrganizationCommonKnowledge,
) : EntityDescriber {
    override val type: EntityType = EntityType.ORGANIZATION

    override val porting: PortableContributor = OrganizationPorting(repository)

    override fun summary(id: Uuid): EntitySummary? =
        repository.find(id)?.let {
            EntitySummary(
                EntityRef(EntityType.ORGANIZATION, it.id),
                it.name,
                it.disambiguator,
                updatedAt = it.updatedAt,
            )
        }

    override fun searchDocument(id: Uuid): SearchDocument? =
        repository.find(id)?.let { searchDocumentOf(it, knowledge) }
}
