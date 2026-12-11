// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.knowledge.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.knowledge.domain.BLOCK_TEXT_MAX
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeBlock
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeCopy
import io.github.ertyio.suiterol.features.knowledge.domain.CopyState
import io.github.ertyio.suiterol.features.knowledge.domain.KnowledgeRoles
import io.github.ertyio.suiterol.features.knowledge.domain.KnowledgeText
import io.github.ertyio.suiterol.features.knowledge.domain.copyStateOf
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer and the other features' ports receive. */
@Suppress("LongParameterList")
class KnowledgeUseCases(
    val saveBlock: SaveBlock,
    val getBlock: GetBlock,
    val copyToPcs: CopyToPcs,
    val updatePcClasses: UpdatePcClasses,
    val pcCommonKnowledge: PcCommonKnowledge,
    val removeCopy: RemoveCopy,
    val rewriteBlockText: RewriteBlockText,
    val sourceRemoved: SourceRemoved,
    val pcRemoved: PcRemoved,
    val copiesKept: CopiesKept,
    val copiesOf: CopiesOf,
)

/** The source [id] when it exists and can have a block: throws [SourceNotFound] or [UnsupportedSourceType]. */
private fun KnowledgeDirectory.requireSource(
    id: Uuid,
    roles: KnowledgeRoles,
): EntitySummary {
    val summary = find(id) ?: throw SourceNotFound(id)
    if (summary.ref.type !in roles.sources) throw UnsupportedSourceType(summary.ref.type)
    return summary
}

private fun KnowledgeDirectory.requirePc(id: Uuid) {
    if (find(id)?.ref?.type != EntityType.PC) throw PcNotFound(id)
}

private fun nameOrder(name: String): String = NameKey.of(name).value

/** FR-009: the block of [source] with the PCs that hold a copy and the state of each copy. */
private fun viewOf(
    source: EntitySummary,
    repository: KnowledgeRepository,
    directory: KnowledgeDirectory,
): BlockView {
    val block = repository.findBlock(source.ref.id)
    val assignees =
        repository
            .copiesOfSource(source.ref.id)
            .mapNotNull { copy ->
                directory.find(copy.pc)?.let { BlockAssignee(copy.pc, it.name, copyStateOf(copy, block)) }
            }.sortedWith(compareBy({ nameOrder(it.name) }, { it.pcId.toString() }))
    return BlockView(source.ref, source.name, block?.text, block?.updatedAt, assignees)
}

/** FR-009: the block of a source and its assignees. */
class GetBlock(
    private val repository: KnowledgeRepository,
    private val directory: KnowledgeDirectory,
    private val roles: KnowledgeRoles,
) {
    /** Throws [SourceNotFound] or [UnsupportedSourceType]. */
    operator fun invoke(sourceId: Uuid): BlockView =
        viewOf(directory.requireSource(sourceId, roles), repository, directory)
}

/** FR-008, FR-019: writes, replaces or removes (a blank text) the block of a source. */
@Suppress("LongParameterList")
class SaveBlock(
    private val repository: KnowledgeRepository,
    private val directory: KnowledgeDirectory,
    private val roles: KnowledgeRoles,
    private val mentions: TextMentions,
    private val reindex: SourceReindex,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws [SourceNotFound], [UnsupportedSourceType] or `InvalidFields`; nothing changes then. A blank [markdown]
     * deletes the block. The mentions are synchronised, the canonical text is stored and the source is reindexed
     * in the same transaction. No copy changes (FR-010).
     */
    operator fun invoke(
        sourceId: Uuid,
        markdown: String?,
    ): BlockView =
        transactions.inTransaction {
            val source = directory.requireSource(sourceId, roles)
            val valid = TextRules.validate { optional("text", markdown, BLOCK_TEXT_MAX) }
            val canonical = mentions.sync(sourceId, MentionField.COMMON_KNOWLEDGE, valid)?.takeIf { it.isNotBlank() }
            if (canonical == null) {
                repository.deleteBlock(sourceId)
            } else {
                repository.saveBlock(CommonKnowledgeBlock(source.ref, canonical, clock.now()))
            }
            reindex.reindex(source.ref)
            viewOf(source, repository, directory)
        }
}

private fun copyOf(
    pcId: Uuid,
    source: EntitySummary,
    block: CommonKnowledgeBlock,
    clock: Clock,
) = CommonKnowledgeCopy(pcId, source.ref, source.name, block.text, clock.now())

/** Adds or updates the copy of [pcId] unless it is already up to date; true when it wrote one (FR-011). */
private fun KnowledgeRepository.copyIfNeeded(
    pcId: Uuid,
    source: EntitySummary,
    block: CommonKnowledgeBlock,
    clock: Clock,
): Boolean {
    val existing = findCopy(pcId, source.ref.id)
    if (existing != null && KnowledgeText.sameKnowledge(existing.text, block.text)) return false
    saveCopy(copyOf(pcId, source, block, clock))
    return true
}

/** FR-011, FR-014: adds or updates the copies of several PCs, in one transaction. */
class CopyToPcs(
    private val repository: KnowledgeRepository,
    private val directory: KnowledgeDirectory,
    private val roles: KnowledgeRoles,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws [SourceNotFound], [UnsupportedSourceType], [PcNotFound] (any unknown PC) or [NoCommonKnowledge]; nothing
     * changes then. A PC whose copy is up to date is left as it is.
     */
    operator fun invoke(
        sourceId: Uuid,
        pcIds: List<Uuid>,
    ): BlockView =
        transactions.inTransaction {
            val source = directory.requireSource(sourceId, roles)
            val pcs = pcIds.distinct()
            pcs.forEach(directory::requirePc)
            val block = repository.findBlock(sourceId) ?: throw NoCommonKnowledge(sourceId)
            pcs.forEach { repository.copyIfNeeded(it, source, block, clock) }
            viewOf(source, repository, directory)
        }
}

/** FR-015, FR-017: the copies of a PC and the state of every related source that has a block. */
class PcCommonKnowledge(
    private val repository: KnowledgeRepository,
    private val directory: KnowledgeDirectory,
    private val sources: PcKnowledgeSources,
) {
    /** Throws [PcNotFound]. */
    operator fun invoke(pcId: Uuid): PcCommonKnowledgeView {
        directory.requirePc(pcId)
        val copies = repository.copiesOfPc(pcId)
        val related = sources.sourcesOf(pcId).let { (it.organizations + it.locations + it.classes).distinct() }
        val blocks =
            repository
                .findBlocks(
                    (copies.map { it.source.id } + related).distinct(),
                ).associateBy { it.source.id }
        val copyViews =
            copies
                .map { copy ->
                    val current = directory.find(copy.source.id)
                    val exists = current != null
                    CopySource(copy.source, current?.name ?: copy.sourceName, exists)
                        .let {
                            CopyView(
                                it,
                                KnowledgeText.withCurrentNames(copy.text) { id -> directory.find(id)?.name },
                                copy.copiedAt,
                                copyStateOf(copy, blocks[copy.source.id]) == CopyState.OUTDATED,
                            )
                        }
                }.sortedWith(
                    compareBy({ nameOrder(it.source.name) }, {
                        it.source.ref.id
                            .toString()
                    }),
                )
        val byId = copies.associateBy { it.source.id }
        val states =
            related.mapNotNull { id ->
                val block = blocks[id] ?: return@mapNotNull null
                SourceStateView(block.source, copyStateOf(byId[id], block))
            }
        return PcCommonKnowledgeView(copyViews, states)
    }
}

/** FR-013: adds or updates, in one transaction, the copies of every class of a PC that has a block. */
class UpdatePcClasses(
    private val repository: KnowledgeRepository,
    private val directory: KnowledgeDirectory,
    private val sources: PcKnowledgeSources,
    private val view: PcCommonKnowledge,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws [PcNotFound]. Classes without a block, and copies that are up to date, are left as they are. */
    operator fun invoke(pcId: Uuid): PcCommonKnowledgeView =
        transactions.inTransaction {
            directory.requirePc(pcId)
            for (classId in sources.sourcesOf(pcId).classes.distinct()) {
                val block = repository.findBlock(classId)
                val source = directory.find(classId)
                if (block != null && source != null) repository.copyIfNeeded(pcId, source, block, clock)
            }
            view(pcId)
        }
}

/** FR-016: removes one copy by hand. */
class RemoveCopy(
    private val repository: KnowledgeRepository,
    private val directory: KnowledgeDirectory,
    private val transactions: TransactionRunner,
) {
    /** Throws [PcNotFound] or [CopyNotFound]. */
    operator fun invoke(
        pcId: Uuid,
        sourceId: Uuid,
    ) {
        transactions.inTransaction {
            directory.requirePc(pcId)
            if (!repository.deleteCopy(pcId, sourceId)) throw CopyNotFound(pcId, sourceId)
        }
    }
}

/**
 * Spec 007 FR-013 for blocks: stores a text rewritten because a mention changed (a rename or a deletion), without
 * touching `updatedAt`, and reindexes the source. The links do not change.
 */
class RewriteBlockText(
    private val repository: KnowledgeRepository,
    private val reindex: SourceReindex,
    private val transactions: TransactionRunner,
) {
    /** Throws [NoCommonKnowledge] when the source has no block. */
    operator fun invoke(
        sourceId: Uuid,
        markdown: String,
    ) {
        transactions.inTransaction {
            val block = repository.findBlock(sourceId) ?: throw NoCommonKnowledge(sourceId)
            repository.saveBlock(block.copy(text = markdown))
            reindex.reindex(block.source)
        }
    }
}

/** FR-010, FR-016: the source is being deleted; its block and mentions go and its copies keep its last name. */
class SourceRemoved(
    private val repository: KnowledgeRepository,
    private val mentions: TextMentions,
    private val transactions: TransactionRunner,
) {
    operator fun invoke(
        sourceId: Uuid,
        lastName: String,
    ) {
        transactions.inTransaction {
            mentions.sync(sourceId, MentionField.COMMON_KNOWLEDGE, null)
            repository.deleteBlock(sourceId)
            repository.renameSourceInCopies(sourceId, lastName)
        }
    }
}

/** FR-020: the PC is being deleted; its copies go with it. */
class PcRemoved(
    private val repository: KnowledgeRepository,
    private val transactions: TransactionRunner,
) {
    operator fun invoke(pcId: Uuid) {
        transactions.inTransaction { repository.deleteCopiesOfPc(pcId) }
    }
}

/** FR-004, FR-020: how many PCs keep a copy of the source. */
class CopiesKept(
    private val repository: KnowledgeRepository,
) {
    operator fun invoke(sourceId: Uuid): Int = repository.countCopiesOfSource(sourceId)
}

/** FR-020: how many copies a PC holds. */
class CopiesOf(
    private val repository: KnowledgeRepository,
) {
    operator fun invoke(pcId: Uuid): Int = repository.countCopiesOfPc(pcId)
}
