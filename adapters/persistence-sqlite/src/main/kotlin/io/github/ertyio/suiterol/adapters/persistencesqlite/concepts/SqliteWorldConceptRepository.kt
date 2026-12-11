// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.concepts

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptRepository
import io.github.ertyio.suiterol.features.concepts.domain.WorldConcept
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [WorldConceptRepository] over the `world_concept` and `world_concept_type` tables of a campaign database
 * (plan 005 section 3). Writes join the transaction opened by the use case; instants are epoch millis.
 */
class SqliteWorldConceptRepository(
    database: SuiteDatabase,
) : WorldConceptRepository {
    private val queries = database.worldConceptQueries

    override fun insert(concept: WorldConcept) {
        queries.insertWorldConcept(
            concept.id.toString(),
            concept.name,
            NameKey.of(concept.name).value,
            concept.disambiguator,
            concept.disambiguator?.let { NameKey.of(it).value },
            concept.description,
            concept.secret,
            concept.createdAt.toEpochMilliseconds(),
            concept.updatedAt.toEpochMilliseconds(),
        )
        storeTypes(concept)
    }

    override fun update(concept: WorldConcept) {
        queries.updateWorldConcept(
            concept.name,
            NameKey.of(concept.name).value,
            concept.disambiguator,
            concept.disambiguator?.let { NameKey.of(it).value },
            concept.description,
            concept.secret,
            concept.updatedAt.toEpochMilliseconds(),
            concept.id.toString(),
        )
        queries.deleteTypes(concept.id.toString())
        storeTypes(concept)
    }

    override fun find(id: Uuid): WorldConcept? =
        queries
            .selectById(id.toString(), ::row)
            .executeAsOneOrNull()
            ?.let { it.copy(types = queries.typesOfConcept(id.toString()).executeAsList()) }

    override fun findByNameKey(key: NameKey): List<WorldConcept> {
        val rows = queries.selectByNameKey(key.value, ::row).executeAsList()
        return withTypes(rows)
    }

    override fun all(): List<WorldConcept> = withTypes(queries.selectAll(::row).executeAsList())

    override fun allTypes(): List<String> = queries.distinctTypes().executeAsList()

    override fun delete(id: Uuid) {
        queries.deleteTypes(id.toString())
        queries.deleteWorldConcept(id.toString())
    }

    override fun count(): Int = queries.countAll().executeAsOne().toInt()

    private fun storeTypes(concept: WorldConcept) {
        concept.types.forEach { queries.insertType(concept.id.toString(), it, NameKey.of(it).value) }
    }

    private fun withTypes(rows: List<WorldConcept>): List<WorldConcept> {
        if (rows.isEmpty()) return emptyList()
        val typesByConcept =
            queries
                .allTypeRows()
                .executeAsList()
                .groupBy({ it.concept_id }, { it.type })
        return rows.map { it.copy(types = typesByConcept[it.id.toString()].orEmpty()) }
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
) = WorldConcept(
    id = Uuid.parse(id),
    name = name,
    disambiguator = disambiguator,
    description = description,
    types = emptyList(),
    secret = secret,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
)
