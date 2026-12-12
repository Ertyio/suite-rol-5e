// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.concepts.application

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
 * World concepts as an entity type of the campaign graph (spec 015 FR-001). [rewriteText] is read when a text is
 * rewritten, not before: the use cases are wired after the definition.
 */
class WorldConceptType(
    private val repository: WorldConceptRepository,
    knowledge: WorldConceptCommonKnowledge,
    private val rewriteText: () -> RewriteWorldConceptText,
) : EntityTypeDefinition {
    override val describer: EntityDescriber = WorldConceptDescriber(repository, knowledge)

    override val texts: MentionTexts =
        object : MentionTexts {
            override fun read(
                id: Uuid,
                field: MentionField,
            ): String? =
                when (field) {
                    MentionField.DESCRIPTION -> repository.find(id)?.description
                    MentionField.SECRET -> repository.find(id)?.secret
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

    override val knowledgeRole: KnowledgeRole = KnowledgeRole.SOURCE

    override val searchTraits: SearchTraits = SearchTraits()

    override val packaging: PackageEntry = worldConceptPackaging()
}
