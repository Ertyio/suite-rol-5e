// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.information.application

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
 * Information items as an entity type of the campaign graph (spec 015 FR-001). [rewriteText] is read when a text is
 * rewritten, not before: the use cases are wired after the definition.
 */
class InfoItemType(
    private val repository: InfoItemRepository,
    plain: PlainText,
    private val rewriteText: () -> RewriteInfoText,
) : EntityTypeDefinition {
    override val describer: EntityDescriber = InfoItemDescriber(repository, plain)

    override val texts: MentionTexts =
        object : MentionTexts {
            override fun read(
                id: Uuid,
                field: MentionField,
            ): String? =
                when (field) {
                    MentionField.TEXT -> repository.find(id)?.text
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

            override fun refs(): List<EntityRef> =
                repository.all(draft = null, rumor = null).map { EntityRef(type, it.id) }
        }

    override val knowledgeRole: KnowledgeRole = KnowledgeRole.NONE

    override val searchTraits: SearchTraits = SearchTraits(weakFields = setOf("text"), namedBySummary = true)

    override val packaging: PackageEntry = infoItemPackaging()
}
