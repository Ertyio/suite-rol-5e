// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.knowledge

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.knowledge.application.BlockStore
import io.github.ertyio.suiterol.features.knowledge.application.CopyStore
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeRepository
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeBlock
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeCopy
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [KnowledgeRepository] over the `common_knowledge_block` and `common_knowledge_copy` tables of a campaign database
 * (plan 008 section 3). Writes join the transaction opened by the use case; instants are epoch millis.
 */
class SqliteKnowledgeRepository private constructor(
    blocks: BlockStore,
    copies: CopyStore,
) : KnowledgeRepository,
    BlockStore by blocks,
    CopyStore by copies {
    constructor(database: SuiteDatabase) : this(SqliteBlockStore(database), SqliteCopyStore(database))
}

private class SqliteBlockStore(
    database: SuiteDatabase,
) : BlockStore {
    private val queries = database.commonKnowledgeQueries

    override fun findBlock(sourceId: Uuid): CommonKnowledgeBlock? =
        queries.selectBlock(sourceId.toString(), ::blockRow).executeAsOneOrNull()

    override fun allBlocks(): List<CommonKnowledgeBlock> = queries.selectAllBlocks(::blockRow).executeAsList()

    override fun findBlocks(sourceIds: Collection<Uuid>): List<CommonKnowledgeBlock> =
        if (sourceIds.isEmpty()) {
            emptyList()
        } else {
            queries.selectBlocks(sourceIds.map { it.toString() }, ::blockRow).executeAsList()
        }

    override fun saveBlock(block: CommonKnowledgeBlock) {
        queries.upsertBlock(
            block.source.id.toString(),
            block.source.type.name,
            block.text,
            block.updatedAt.toEpochMilliseconds(),
        )
    }

    override fun deleteBlock(sourceId: Uuid) {
        queries.deleteBlock(sourceId.toString())
    }
}

private class SqliteCopyStore(
    database: SuiteDatabase,
) : CopyStore {
    private val queries = database.commonKnowledgeQueries

    override fun findCopy(
        pcId: Uuid,
        sourceId: Uuid,
    ): CommonKnowledgeCopy? = queries.selectCopy(pcId.toString(), sourceId.toString(), ::copyRow).executeAsOneOrNull()

    override fun copiesOfPc(pcId: Uuid): List<CommonKnowledgeCopy> =
        queries.selectCopiesOfPc(pcId.toString(), ::copyRow).executeAsList()

    override fun allCopies(): List<CommonKnowledgeCopy> = queries.selectAllCopies(::copyRow).executeAsList()

    override fun copiesOfSource(sourceId: Uuid): List<CommonKnowledgeCopy> =
        queries.selectCopiesOfSource(sourceId.toString(), ::copyRow).executeAsList()

    override fun saveCopy(copy: CommonKnowledgeCopy) {
        queries.upsertCopy(
            copy.pc.toString(),
            copy.source.id.toString(),
            copy.source.type.name,
            copy.sourceName,
            copy.text,
            copy.copiedAt.toEpochMilliseconds(),
        )
    }

    override fun deleteCopy(
        pcId: Uuid,
        sourceId: Uuid,
    ): Boolean {
        val existed = findCopy(pcId, sourceId) != null
        queries.deleteCopy(pcId.toString(), sourceId.toString())
        return existed
    }

    override fun deleteCopiesOfPc(pcId: Uuid) {
        queries.deleteCopiesOfPc(pcId.toString())
    }

    override fun renameSourceInCopies(
        sourceId: Uuid,
        name: String,
    ) {
        queries.renameSourceInCopies(name, sourceId.toString())
    }

    override fun countCopiesOfSource(sourceId: Uuid): Int =
        queries.countCopiesOfSource(sourceId.toString()).executeAsOne().toInt()

    override fun countCopiesOfPc(pcId: Uuid): Int = queries.countCopiesOfPc(pcId.toString()).executeAsOne().toInt()
}

private fun blockRow(
    sourceId: String,
    sourceType: String,
    text: String,
    updatedAt: Long,
) = CommonKnowledgeBlock(
    EntityRef(EntityType.valueOf(sourceType), Uuid.parse(sourceId)),
    text,
    Instant.fromEpochMilliseconds(updatedAt),
)

@Suppress("LongParameterList")
private fun copyRow(
    pcId: String,
    sourceId: String,
    sourceType: String,
    sourceName: String,
    text: String,
    copiedAt: Long,
) = CommonKnowledgeCopy(
    Uuid.parse(pcId),
    EntityRef(EntityType.valueOf(sourceType), Uuid.parse(sourceId)),
    sourceName,
    text,
    Instant.fromEpochMilliseconds(copiedAt),
)
