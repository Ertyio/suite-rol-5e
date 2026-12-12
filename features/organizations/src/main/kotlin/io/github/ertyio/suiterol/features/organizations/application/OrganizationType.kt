// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations.application

import io.github.ertyio.suiterol.core.entitygraph.ClassLabel
import io.github.ertyio.suiterol.core.entitygraph.Classification
import io.github.ertyio.suiterol.core.entitygraph.ClassificationKind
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
 * Organizations as an entity type of the campaign graph (spec 015 FR-001). [rewriteText] is read when a text is
 * rewritten, not before: the use cases are wired after the definition.
 */
class OrganizationType(
    private val repository: OrganizationRepository,
    knowledge: OrganizationCommonKnowledge,
    private val rewriteText: () -> RewriteOrganizationText,
) : EntityTypeDefinition {
    override val describer: EntityDescriber = OrganizationDescriber(repository, knowledge)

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

    /** The free types of the entities, for the filter "Tipo" (spec 017 FR-019). */
    override val classification: Classification =
        object : Classification {
            override val kind: ClassificationKind = ClassificationKind.TYPE

            override fun labels(): List<ClassLabel> =
                repository.all().flatMap { entity -> entity.types.map { ClassLabel(entity.id, it, entity.createdAt) } }
        }

    override val packaging: PackageEntry = organizationPackaging()
}
