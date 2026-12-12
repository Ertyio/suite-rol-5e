// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeRegistry
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.knowledge.application.CopiesKept
import io.github.ertyio.suiterol.features.knowledge.application.CopiesOf
import io.github.ertyio.suiterol.features.knowledge.application.CopyToPcs
import io.github.ertyio.suiterol.features.knowledge.application.GetBlock
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeDirectory
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeRepository
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeUseCases
import io.github.ertyio.suiterol.features.knowledge.application.PcCommonKnowledge
import io.github.ertyio.suiterol.features.knowledge.application.PcKnowledgeSources
import io.github.ertyio.suiterol.features.knowledge.application.PcRemoved
import io.github.ertyio.suiterol.features.knowledge.application.PcSources
import io.github.ertyio.suiterol.features.knowledge.application.RemoveCopy
import io.github.ertyio.suiterol.features.knowledge.application.RewriteBlockText
import io.github.ertyio.suiterol.features.knowledge.application.SaveBlock
import io.github.ertyio.suiterol.features.knowledge.application.SourceReindex
import io.github.ertyio.suiterol.features.knowledge.application.SourceRemoved
import io.github.ertyio.suiterol.features.knowledge.application.UpdatePcClasses
import io.github.ertyio.suiterol.features.knowledge.domain.KnowledgeRoles
import io.github.ertyio.suiterol.features.links.domain.KnowledgeSources
import kotlin.time.Clock
import io.github.ertyio.suiterol.features.knowledge.application.TextMentions as KnowledgeTextMentions

/**
 * The use cases of the common knowledge blocks and copies. A block is synchronised through [sync] as a text of its
 * source, whose type is found among the ones that can have a block; the sources of a PC come from [sources].
 */
@Suppress("LongParameterList")
internal fun knowledgeUseCases(
    repository: KnowledgeRepository,
    types: EntityTypeRegistry,
    sources: PcKnowledgeSources,
    reindex: SourceReindex,
    sync: (EntityRef, MentionField, String?) -> String?,
    transactions: TransactionRunner,
    clock: Clock,
): KnowledgeUseCases {
    val directory = types.knowledgeDirectory()
    val roles = types.knowledgeRoles()
    val sourceTypes = types.all.filter { it.knowledgeRole == KnowledgeRole.SOURCE }
    val mentions =
        KnowledgeTextMentions { id, field, text ->
            val type = sourceTypes.firstOrNull { it.describer.summary(id) != null }?.type
            if (type == null) text else sync(EntityRef(type, id), field, text)
        }
    val pcView = PcCommonKnowledge(repository, directory, sources)
    return KnowledgeUseCases(
        saveBlock = SaveBlock(repository, directory, roles, mentions, reindex, transactions, clock),
        getBlock = GetBlock(repository, directory, roles),
        copyToPcs = CopyToPcs(repository, directory, roles, transactions, clock),
        updatePcClasses = UpdatePcClasses(repository, directory, sources, pcView, transactions, clock),
        pcCommonKnowledge = pcView,
        removeCopy = RemoveCopy(repository, directory, transactions),
        rewriteBlockText = RewriteBlockText(repository, reindex, transactions),
        sourceRemoved = SourceRemoved(repository, mentions, transactions),
        pcRemoved = PcRemoved(repository, transactions),
        copiesKept = CopiesKept(repository),
        copiesOf = CopiesOf(repository),
    )
}

/** The entities as `knowledge` finds them: by id, whatever their type. */
internal fun EntityTypeRegistry.knowledgeDirectory() =
    KnowledgeDirectory { id -> EntityType.entries.firstNotNullOfOrNull { this[it].describer.summary(id) } }

/** What each type is for the common knowledge, as its owner declares it, in registration order. */
internal fun EntityTypeRegistry.knowledgeRoles() = KnowledgeRoles(all.associate { it.type to it.knowledgeRole })

/** The `links` answer as `knowledge` reads it (ADR-0002: no feature imports another). */
internal fun KnowledgeSources.toPcSources() = PcSources(organizations, locations, classes)
