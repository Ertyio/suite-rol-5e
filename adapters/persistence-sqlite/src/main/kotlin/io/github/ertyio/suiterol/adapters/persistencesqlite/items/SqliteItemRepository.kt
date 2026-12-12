// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.items

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.items.application.ItemRepository
import io.github.ertyio.suiterol.features.items.domain.Item
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [ItemRepository] over the `item` and `item_type` tables of a campaign database
 * (plan 016 section 3). Writes join the transaction opened by the use case; instants are epoch millis.
 */
class SqliteItemRepository(
    database: SuiteDatabase,
) : ItemRepository {
    private val queries = database.itemQueries

    override fun insert(item: Item) {
        queries.insertItem(
            item.id.toString(),
            item.name,
            NameKey.of(item.name).value,
            item.disambiguator,
            item.disambiguator?.let { NameKey.of(it).value },
            item.description,
            item.secret,
            item.createdAt.toEpochMilliseconds(),
            item.updatedAt.toEpochMilliseconds(),
        )
        storeTypes(item)
    }

    override fun update(item: Item) {
        queries.updateItem(
            item.name,
            NameKey.of(item.name).value,
            item.disambiguator,
            item.disambiguator?.let { NameKey.of(it).value },
            item.description,
            item.secret,
            item.updatedAt.toEpochMilliseconds(),
            item.id.toString(),
        )
        queries.deleteTypes(item.id.toString())
        storeTypes(item)
    }

    override fun find(id: Uuid): Item? =
        queries
            .selectById(id.toString(), ::row)
            .executeAsOneOrNull()
            ?.let { it.copy(types = queries.typesOfItem(id.toString()).executeAsList()) }

    override fun findByNameKey(key: NameKey): List<Item> {
        val rows = queries.selectByNameKey(key.value, ::row).executeAsList()
        return withTypes(rows)
    }

    override fun all(): List<Item> = withTypes(queries.selectAll(::row).executeAsList())

    override fun allTypes(): List<String> = queries.distinctTypes().executeAsList()

    override fun delete(id: Uuid) {
        queries.deleteTypes(id.toString())
        queries.deleteItem(id.toString())
    }

    override fun count(): Int = queries.countAll().executeAsOne().toInt()

    private fun storeTypes(item: Item) {
        item.types.forEach { queries.insertType(item.id.toString(), it, NameKey.of(it).value) }
    }

    private fun withTypes(rows: List<Item>): List<Item> {
        if (rows.isEmpty()) return emptyList()
        val typesByItem =
            queries
                .allTypeRows()
                .executeAsList()
                .groupBy({ it.item_id }, { it.type })
        return rows.map { it.copy(types = typesByItem[it.id.toString()].orEmpty()) }
    }
}

// Maps the columns of the generated queries; the key columns are derived from name and disambiguator.
@Suppress("LongParameterList", "UnusedParameter")
private fun row(
    id: String,
    name: String,
    nameKey: String,
    disambiguator: String?,
    disambiguatorKey: String?,
    description: String?,
    secret: String?,
    createdAt: Long,
    updatedAt: Long,
) = Item(
    id = Uuid.parse(id),
    name = name,
    disambiguator = disambiguator,
    description = description,
    types = emptyList(),
    secret = secret,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
)
