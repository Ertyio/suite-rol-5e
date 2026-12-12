// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.items.application

import io.github.ertyio.suiterol.core.entitygraph.EntityDescriber
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import kotlin.uuid.Uuid

/** Describes objects to the rest of the system (ADR-0009): summary and search document (secret marked). */
class ItemDescriber(
    private val repository: ItemRepository,
) : EntityDescriber {
    override val type: EntityType = EntityType.ITEM

    override val porting: PortableContributor = ItemPorting(repository)

    override fun summary(id: Uuid): EntitySummary? =
        repository.find(id)?.let {
            EntitySummary(
                EntityRef(EntityType.ITEM, it.id),
                it.name,
                it.disambiguator,
                updatedAt = it.updatedAt,
            )
        }

    override fun searchDocument(id: Uuid): SearchDocument? = repository.find(id)?.let { searchDocumentOf(it) }
}
