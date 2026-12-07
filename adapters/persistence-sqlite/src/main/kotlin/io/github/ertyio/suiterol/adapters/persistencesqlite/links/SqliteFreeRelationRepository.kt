// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.links

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.application.FreeRelationRepository
import io.github.ertyio.suiterol.features.links.domain.FreeRelation
import io.github.ertyio.suiterol.features.links.domain.FreeRelationFilter
import io.github.ertyio.suiterol.features.links.domain.LabelUse
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import io.github.ertyio.suiterol.features.links.domain.relationKey
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [FreeRelationRepository] over the `link` table (kind `FREE_RELATION`) and `link_category` of a campaign database
 * (plan 009 section 3). Writes join the transaction opened by the use case; instants are epoch millis.
 */
class SqliteFreeRelationRepository(
    private val database: SuiteDatabase,
) : FreeRelationRepository {
    private val queries = database.freeRelationQueries

    override fun insert(relation: FreeRelation) {
        database.transaction {
            queries.insertFreeRelation(
                relation.id.toString(),
                relation.source.type.name,
                relation.source.id.toString(),
                relation.target.type.name,
                relation.target.id.toString(),
                relation.createdAt.toEpochMilliseconds(),
                relation.label,
                relation.labelKey,
                relation.inverseLabel,
                relation.inverseLabel?.let(::relationKey),
                relation.validity.name,
                relation.draft.toLong(),
                relation.description,
                relation.highlighted.toLong(),
                relation.updatedAt.toEpochMilliseconds(),
            )
            insertCategories(relation)
        }
    }

    override fun update(relation: FreeRelation) {
        database.transaction {
            queries.updateFreeRelation(
                relation.source.type.name,
                relation.source.id.toString(),
                relation.target.type.name,
                relation.target.id.toString(),
                relation.label,
                relation.labelKey,
                relation.inverseLabel,
                relation.inverseLabel?.let(::relationKey),
                relation.validity.name,
                relation.draft.toLong(),
                relation.description,
                relation.highlighted.toLong(),
                relation.updatedAt.toEpochMilliseconds(),
                relation.id.toString(),
            )
            queries.deleteCategoriesOf(relation.id.toString())
            insertCategories(relation)
        }
    }

    override fun find(id: Uuid): FreeRelation? =
        queries
            .selectFreeRelation(id.toString(), ::row)
            .executeAsOneOrNull()
            ?.let {
                it.withCategories(
                    queries.selectCategoriesOf(id.toString()).executeAsList().map { c ->
                        c.category
                    },
                )
            }

    override fun findByEnds(
        sourceId: Uuid,
        targetId: Uuid,
        labelKey: String,
    ): FreeRelation? =
        queries
            .selectFreeRelationByEnds(sourceId.toString(), targetId.toString(), labelKey, ::row)
            .executeAsOneOrNull()
            ?.let {
                it.withCategories(
                    queries.selectCategoriesOf(it.id.toString()).executeAsList().map { c ->
                        c.category
                    },
                )
            }

    override fun delete(id: Uuid): Boolean =
        database.transactionWithResult {
            val existed = queries.selectFreeRelation(id.toString(), ::row).executeAsOneOrNull() != null
            queries.deleteCategoriesOf(id.toString())
            queries.deleteFreeRelation(id.toString())
            existed
        }

    override fun list(filter: FreeRelationFilter): List<FreeRelation> {
        val entity = filter.entityId?.toString()
        val other = filter.otherEntityId?.toString()
        val validity = filter.validity?.name
        val rows = queries.selectFreeRelations(entity, other, validity, filter.categoryKey, ::row).executeAsList()
        val categories =
            queries
                .selectFilteredCategories(entity, other, validity, filter.categoryKey)
                .executeAsList()
                .groupBy({ it.link_id }, { it.category })
        return rows.map { it.withCategories(categories[it.id.toString()].orEmpty()) }
    }

    override fun involving(entityId: Uuid): List<FreeRelation> {
        val rows = queries.selectFreeRelationsInvolving(entityId.toString(), ::row).executeAsList()
        val categories =
            queries
                .selectCategoriesInvolving(entityId.toString())
                .executeAsList()
                .groupBy({ it.link_id }, { it.category })
        return rows.map { it.withCategories(categories[it.id.toString()].orEmpty()) }
    }

    override fun categories(): List<String> = queries.selectAllCategories().executeAsList().filterNotNull()

    override fun labelUses(): List<LabelUse> =
        queries
            .selectLabelUses {
                label,
                inverse,
                uses,
                ->
                LabelUse(checkNotNull(label), inverse, uses.toInt())
            }.executeAsList()

    private fun insertCategories(relation: FreeRelation) {
        relation.categories.forEach {
            queries.insertCategory(relation.id.toString(), it, relationKey(it))
        }
    }
}

private fun Boolean.toLong(): Long = if (this) 1L else 0L

private fun FreeRelation.withCategories(categories: List<String>) = copy(categories = categories)

// Maps the columns of the generated queries; the categories are read apart.
@Suppress("LongParameterList")
private fun row(
    id: String,
    sourceType: String,
    sourceId: String,
    targetType: String,
    targetId: String,
    label: String?,
    inverseLabel: String?,
    validity: String?,
    draft: Long?,
    description: String?,
    highlighted: Long?,
    createdAt: Long,
    updatedAt: Long?,
) = FreeRelation(
    id = Uuid.parse(id),
    source = EntityRef(EntityType.valueOf(sourceType), Uuid.parse(sourceId)),
    target = EntityRef(EntityType.valueOf(targetType), Uuid.parse(targetId)),
    label = checkNotNull(label),
    inverseLabel = inverseLabel,
    categories = emptyList(),
    validity = RelationValidity.valueOf(checkNotNull(validity)),
    draft = draft == 1L,
    description = description,
    highlighted = highlighted == 1L,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(checkNotNull(updatedAt)),
)
