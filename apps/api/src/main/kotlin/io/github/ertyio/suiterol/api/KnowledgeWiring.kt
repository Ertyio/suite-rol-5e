// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.core.entitygraph.EntityDescriber
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDeletionImpact
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDeletionLinks
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDocumentRemover
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassLinkTies
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassRepository
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassSearchIndexer
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassUseCases
import io.github.ertyio.suiterol.features.characterclasses.application.CreateCharacterClass
import io.github.ertyio.suiterol.features.characterclasses.application.DeleteCharacterClass
import io.github.ertyio.suiterol.features.characterclasses.application.GetCharacterClass
import io.github.ertyio.suiterol.features.characterclasses.application.ListCharacterClasses
import io.github.ertyio.suiterol.features.characterclasses.application.RewriteCharacterClassText
import io.github.ertyio.suiterol.features.characterclasses.application.UpdateCharacterClass
import io.github.ertyio.suiterol.features.knowledge.application.BlockStore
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
import io.github.ertyio.suiterol.features.knowledge.domain.BLOCK_SOURCE_TYPES
import io.github.ertyio.suiterol.features.links.domain.KnowledgeSources
import kotlin.time.Clock
import kotlin.uuid.Uuid
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassCommonKnowledge as ClassBlockText
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassKnowledge as ClassKnowledge
import io.github.ertyio.suiterol.features.characterclasses.application.EntityRenamed as ClassEntityRenamed
import io.github.ertyio.suiterol.features.characterclasses.application.TextMentions as ClassTextMentions
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptCommonKnowledge as ConceptBlockText
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptKnowledge as ConceptKnowledgeCalls
import io.github.ertyio.suiterol.features.knowledge.application.TextMentions as KnowledgeTextMentions
import io.github.ertyio.suiterol.features.locations.application.LocationCommonKnowledge as LocationBlockText
import io.github.ertyio.suiterol.features.locations.application.LocationKnowledge as LocationKnowledgeCalls
import io.github.ertyio.suiterol.features.organizations.application.OrganizationCommonKnowledge as OrganizationBlockText
import io.github.ertyio.suiterol.features.organizations.application.OrganizationKnowledge as OrganizationKnowledgeCalls
import io.github.ertyio.suiterol.features.playercharacters.application.PcKnowledge as PcKnowledgeCalls

/**
 * The block of a source as its search document reads it (spec 008 FR-019): the Markdown and the plain text of its bold
 * spans. One class serves the four sources, which each declare the same port (ADR-0002: no feature imports another).
 */
internal class BlockSearchText(
    private val blocks: BlockStore,
    private val plainText: MarkdownPlainText,
) : OrganizationBlockText,
    LocationBlockText,
    ClassBlockText,
    ConceptBlockText {
    override fun text(id: Uuid): String? = blocks.findBlock(id)?.text

    override fun emphasis(id: Uuid): String? = text(id)?.let(plainText::emphasis)?.takeIf { it.isNotBlank() }
}

/**
 * What the deletion of a source does to its block and copies (spec 008 FR-010, FR-020), over the `knowledge` use cases,
 * read lazily because they are built after the owners.
 */
internal class SourceKnowledge(
    private val knowledgeProvider: () -> KnowledgeUseCases,
) : OrganizationKnowledgeCalls,
    LocationKnowledgeCalls,
    ClassKnowledge,
    ConceptKnowledgeCalls {
    private val knowledge get() = knowledgeProvider()

    override fun copiesKept(id: Uuid): Int = knowledge.copiesKept(id)

    override fun sourceRemoved(
        id: Uuid,
        lastName: String,
    ) = knowledge.sourceRemoved(id, lastName)
}

/** What the deletion of a PC does to its copies (spec 008 FR-020), over the `knowledge` use cases. */
internal class PcCopies(
    private val knowledgeProvider: () -> KnowledgeUseCases,
) : PcKnowledgeCalls {
    private val knowledge get() = knowledgeProvider()

    override fun copiesOf(pcId: Uuid): Int = knowledge.copiesOf(pcId)

    override fun pcRemoved(pcId: Uuid) = knowledge.pcRemoved(pcId)
}

/** The use cases of the classes and trades, with the ports of `links` and `knowledge` already adapted. */
@Suppress("LongParameterList")
internal fun classUseCases(
    repository: CharacterClassRepository,
    blockText: BlockSearchText,
    knowledge: SourceKnowledge,
    indexer: CharacterClassSearchIndexer,
    entityRenamed: ClassEntityRenamed,
    mentions: ClassTextMentions,
    links: EntityDeletion,
    documents: CharacterClassDocumentRemover,
    transactions: TransactionRunner,
    clock: Clock,
): CharacterClassUseCases {
    val deletionLinks =
        object : CharacterClassDeletionLinks {
            override fun ties(entityId: Uuid) =
                links.impact(entityId).run {
                    CharacterClassLinkTies(roles, mentionedIn, specializations, informationItems = about)
                }

            override fun removeAll(entityId: Uuid) = links.removeAll(entityId)
        }
    return CharacterClassUseCases(
        create = CreateCharacterClass(repository, indexer, blockText, transactions, clock),
        get = GetCharacterClass(repository),
        list = ListCharacterClasses(repository),
        update = UpdateCharacterClass(repository, indexer, blockText, mentions, entityRenamed, transactions, clock),
        rewriteText = RewriteCharacterClassText(repository, indexer, blockText, transactions),
        delete = DeleteCharacterClass(repository, deletionLinks, knowledge, documents, transactions),
        deletionImpact = CharacterClassDeletionImpact(repository, deletionLinks, knowledge),
    )
}

/**
 * The use cases of the common knowledge blocks and copies. A block is synchronised through [sync] as a text of its
 * source, whose type is found among the types that can have one; the sources of a PC come from [sources].
 */
@Suppress("LongParameterList")
internal fun knowledgeUseCases(
    repository: KnowledgeRepository,
    describers: Map<EntityType, EntityDescriber>,
    sources: PcKnowledgeSources,
    reindex: SourceReindex,
    sync: (EntityType, Uuid, MentionField, String?) -> String?,
    transactions: TransactionRunner,
    clock: Clock,
): KnowledgeUseCases {
    val directory = KnowledgeDirectory { id -> EntityType.entries.firstNotNullOfOrNull { describers[it]?.summary(id) } }
    val mentions =
        KnowledgeTextMentions { id, field, text ->
            val type = BLOCK_SOURCE_TYPES.firstOrNull { describers[it]?.summary(id) != null }
            if (type == null) text else sync(type, id, field, text)
        }
    val pcView = PcCommonKnowledge(repository, directory, sources)
    return KnowledgeUseCases(
        saveBlock = SaveBlock(repository, directory, mentions, reindex, transactions, clock),
        getBlock = GetBlock(repository, directory),
        copyToPcs = CopyToPcs(repository, directory, transactions, clock),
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

/** The `links` answer as `knowledge` reads it (ADR-0002: no feature imports another). */
internal fun KnowledgeSources.toPcSources() = PcSources(organizations, locations, classes)
