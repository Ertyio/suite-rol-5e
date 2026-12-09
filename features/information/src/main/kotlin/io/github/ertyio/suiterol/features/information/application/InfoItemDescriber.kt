// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.information.application

import io.github.ertyio.suiterol.core.entitygraph.EntityDescriber
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import kotlin.uuid.Uuid

/** Describes information items to the rest of the system (ADR-0009): the display name, its marks and the text. */
class InfoItemDescriber(
    private val repository: InfoItemRepository,
    private val plain: PlainText,
) : EntityDescriber {
    override val type: EntityType = EntityType.INFORMATION

    override val porting: PortableContributor = InfoItemPorting(repository, plain)

    override fun summary(id: Uuid): EntitySummary? =
        repository.find(id)?.let {
            EntitySummary(
                it.ref,
                it.displayName(plain::convert),
                draft = it.draft,
                rumor = it.rumor,
                updatedAt = it.updatedAt,
            )
        }

    override fun searchDocument(id: Uuid): SearchDocument? = repository.find(id)?.toSearchDocument(plain::emphasis)
}
