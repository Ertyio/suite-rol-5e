// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.knowledge.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeBlock
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeCopy
import kotlin.uuid.Uuid

/** Persistence of blocks and copies of the open campaign. Implemented by the persistence adapter. */
interface KnowledgeRepository :
    BlockStore,
    CopyStore

/** The blocks of the open campaign. */
interface BlockStore {
    fun findBlock(sourceId: Uuid): CommonKnowledgeBlock?

    /** Every block of the campaign, in no particular order (spec 013 export). */
    fun allBlocks(): List<CommonKnowledgeBlock>

    /** The blocks that exist among [sourceIds], in no particular order. */
    fun findBlocks(sourceIds: Collection<Uuid>): List<CommonKnowledgeBlock>

    /** Inserts the block or replaces the one of the same source. */
    fun saveBlock(block: CommonKnowledgeBlock)

    fun deleteBlock(sourceId: Uuid)
}

/** The copies of the open campaign. */
interface CopyStore {
    fun findCopy(
        pcId: Uuid,
        sourceId: Uuid,
    ): CommonKnowledgeCopy?

    /** Every copy of the PC, in no particular order. */
    fun copiesOfPc(pcId: Uuid): List<CommonKnowledgeCopy>

    /** Every copy of the campaign, in no particular order (spec 013 export). */
    fun allCopies(): List<CommonKnowledgeCopy>

    /** Every copy of the source, in no particular order. */
    fun copiesOfSource(sourceId: Uuid): List<CommonKnowledgeCopy>

    /** Inserts the copy or replaces the one of the same PC and source. */
    fun saveCopy(copy: CommonKnowledgeCopy)

    /** Removes the copy; true when there was one. */
    fun deleteCopy(
        pcId: Uuid,
        sourceId: Uuid,
    ): Boolean

    fun deleteCopiesOfPc(pcId: Uuid)

    /** Stores [name] as the source name of every copy of the source. */
    fun renameSourceInCopies(
        sourceId: Uuid,
        name: String,
    )

    fun countCopiesOfSource(sourceId: Uuid): Int

    fun countCopiesOfPc(pcId: Uuid): Int
}

/**
 * Synchronises the mentions of a long text of an entity and returns the canonical text to store (spec 007 FR-003,
 * FR-004); wired to `links` in `apps/api`. Called inside the write transaction. For a block the entity is its source
 * and the field is [MentionField.COMMON_KNOWLEDGE]; a null [markdown] removes the mentions.
 */
fun interface TextMentions {
    fun sync(
        entityId: Uuid,
        field: MentionField,
        markdown: String?,
    ): String?
}

/**
 * Rebuilds the search document of a source after its block changed, so the block is found with its source (FR-019);
 * wired in `apps/api` to the describer-based reindexer, because `knowledge` owns no search document.
 */
fun interface SourceReindex {
    fun reindex(source: EntityRef)
}

/** The sources a PC is related to, by kind (FR-012, FR-013); ids only, in the order they were given. */
data class PcSources(
    val organizations: List<Uuid>,
    val locations: List<Uuid>,
    val classes: List<Uuid>,
)

/** The organizations, known locations and classes of a PC; wired to `links` in `apps/api` (plan 008 section 2.3). */
fun interface PcKnowledgeSources {
    /** An empty answer for a PC with none. */
    fun sourcesOf(pcId: Uuid): PcSources
}

/** Names and existence of entities of any type, wired to the entity directory in `apps/api`. */
fun interface KnowledgeDirectory {
    /** The summary (with its type) of the entity [id], or null when it does not exist. */
    fun find(id: Uuid): EntitySummary?
}
