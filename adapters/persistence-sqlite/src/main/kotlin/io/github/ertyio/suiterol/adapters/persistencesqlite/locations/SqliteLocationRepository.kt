// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.locations

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.locations.application.LocationRepository
import io.github.ertyio.suiterol.features.locations.domain.Location
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [LocationRepository] over the `location` and `location_type` tables of a campaign database
 * (plan 004 section 3). Writes join the transaction opened by the use case; instants are epoch millis.
 */
@Suppress("TooManyFunctions")
class SqliteLocationRepository(
    database: SuiteDatabase,
) : LocationRepository {
    private val queries = database.locationQueries

    override fun insert(location: Location) {
        queries.insertLocation(
            location.id.toString(),
            location.name,
            NameKey.of(location.name).value,
            location.disambiguator,
            location.disambiguator?.let { NameKey.of(it).value },
            location.description,
            location.parentId?.toString(),
            location.createdAt.toEpochMilliseconds(),
            location.updatedAt.toEpochMilliseconds(),
            location.secret,
        )
        storeTypes(location)
    }

    override fun update(location: Location) {
        queries.updateLocation(
            location.name,
            NameKey.of(location.name).value,
            location.disambiguator,
            location.disambiguator?.let { NameKey.of(it).value },
            location.description,
            location.parentId?.toString(),
            location.updatedAt.toEpochMilliseconds(),
            location.secret,
            location.id.toString(),
        )
        queries.deleteTypes(location.id.toString())
        storeTypes(location)
    }

    override fun find(id: Uuid): Location? =
        queries
            .selectById(id.toString(), ::row)
            .executeAsOneOrNull()
            ?.let { withTypes(listOf(it)).single() }

    override fun findByNameKey(key: NameKey): List<Location> {
        val rows = queries.selectByNameKey(key.value, ::row).executeAsList()
        return withTypes(rows)
    }

    override fun childrenOf(parentId: Uuid): List<Location> {
        val rows = queries.selectChildren(parentId.toString(), ::row).executeAsList()
        return withTypes(rows)
    }

    override fun all(): List<Location> = withTypes(queries.selectAll(::row).executeAsList())

    override fun allTypes(): List<String> = queries.distinctTypes().executeAsList()

    override fun delete(id: Uuid) {
        queries.deleteTypes(id.toString())
        queries.deleteLocation(id.toString())
    }

    override fun moveChildren(
        fromParentId: Uuid,
        toParentId: Uuid?,
    ) {
        queries.reparentChildren(toParentId?.toString(), fromParentId.toString())
    }

    override fun count(): Int = queries.countAll().executeAsOne().toInt()

    private fun storeTypes(location: Location) {
        location.types.forEach { queries.insertType(location.id.toString(), it, NameKey.of(it).value) }
    }

    private fun withTypes(rows: List<Location>): List<Location> {
        if (rows.isEmpty()) return emptyList()
        val typesByLocation =
            queries
                .allTypeRows()
                .executeAsList()
                .groupBy({ it.location_id }, { it.type })
        return rows.map { it.copy(types = typesByLocation[it.id.toString()].orEmpty()) }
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
    parentId: String?,
    createdAt: Long,
    updatedAt: Long,
    secret: String?,
) = Location(
    id = Uuid.parse(id),
    name = name,
    disambiguator = disambiguator,
    description = description,
    types = emptyList(),
    parentId = parentId?.let { Uuid.parse(it) },
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
    secret = secret,
)
