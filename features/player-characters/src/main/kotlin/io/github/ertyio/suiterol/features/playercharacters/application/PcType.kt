// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters.application

import io.github.ertyio.suiterol.core.entitygraph.Classification
import io.github.ertyio.suiterol.core.entitygraph.EntityCensus
import io.github.ertyio.suiterol.core.entitygraph.EntityDescriber
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.MentionTexts
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.SearchTraits
import kotlin.uuid.Uuid

/**
 * PCs as an entity type of the campaign graph (spec 015 FR-001). [rewriteText] is read when a text is
 * rewritten, not before: the use cases are wired after the definition.
 */
class PcType(
    private val repository: PcRepository,
    organizationNames: PcOrganizationNames,
    locationNames: PcLocationNames,
    /**
     * The roles filter (spec 017 FR-020): the text roles and the names of the classes the composition root adds from
     * `links` and `character-classes`, which this feature does not import (ADR-0002). Null where it is not wired.
     */
    override val classification: Classification? = null,
    private val rewriteText: () -> RewritePcText,
) : EntityTypeDefinition {
    override val describer: EntityDescriber = PcDescriber(repository, organizationNames, locationNames)

    override val texts: MentionTexts =
        object : MentionTexts {
            override fun read(
                id: Uuid,
                field: MentionField,
            ): String? =
                when (field) {
                    MentionField.DESCRIPTION -> repository.find(id)?.description
                    MentionField.BONDS -> repository.find(id)?.bonds
                    else -> null
                }

            override fun rewrite(
                id: Uuid,
                field: MentionField,
                markdown: String,
            ) = rewriteText()(id, field, markdown)
        }

    override val census: EntityCensus =
        object : EntityCensus {
            override fun count(): Int = repository.count()

            override fun refs(): List<EntityRef> = repository.all().map { EntityRef(type, it.id) }
        }

    override val knowledgeRole: KnowledgeRole = KnowledgeRole.HOLDER

    override val searchTraits: SearchTraits = SearchTraits()

    override val packaging: PackageEntry = pcPackaging()
}
