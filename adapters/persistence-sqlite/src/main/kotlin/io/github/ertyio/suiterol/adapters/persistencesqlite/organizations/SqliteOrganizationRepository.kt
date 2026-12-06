// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.organizations

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.organizations.application.OrganizationRepository
import io.github.ertyio.suiterol.features.organizations.domain.Organization
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [OrganizationRepository] over the `organization` and `organization_type` tables of a campaign database
 * (plan 005 section 3). Writes join the transaction opened by the use case; instants are epoch millis.
 */
class SqliteOrganizationRepository(
    database: SuiteDatabase,
) : OrganizationRepository {
    private val queries = database.organizationQueries

    override fun insert(organization: Organization) {
        queries.insertOrganization(
            organization.id.toString(),
            organization.name,
            NameKey.of(organization.name).value,
            organization.disambiguator,
            organization.disambiguator?.let { NameKey.of(it).value },
            organization.description,
            organization.secret,
            organization.createdAt.toEpochMilliseconds(),
            organization.updatedAt.toEpochMilliseconds(),
        )
        storeTypes(organization)
    }

    override fun update(organization: Organization) {
        queries.updateOrganization(
            organization.name,
            NameKey.of(organization.name).value,
            organization.disambiguator,
            organization.disambiguator?.let { NameKey.of(it).value },
            organization.description,
            organization.secret,
            organization.updatedAt.toEpochMilliseconds(),
            organization.id.toString(),
        )
        queries.deleteTypes(organization.id.toString())
        storeTypes(organization)
    }

    override fun find(id: Uuid): Organization? =
        queries
            .selectById(id.toString(), ::row)
            .executeAsOneOrNull()
            ?.let { withTypes(listOf(it)).single() }

    override fun findByNameKey(key: NameKey): List<Organization> {
        val rows = queries.selectByNameKey(key.value, ::row).executeAsList()
        return withTypes(rows)
    }

    override fun all(): List<Organization> = withTypes(queries.selectAll(::row).executeAsList())

    override fun allTypes(): List<String> = queries.distinctTypes().executeAsList()

    override fun delete(id: Uuid) {
        queries.deleteTypes(id.toString())
        queries.deleteOrganization(id.toString())
    }

    override fun count(): Int = queries.countAll().executeAsOne().toInt()

    private fun storeTypes(organization: Organization) {
        organization.types.forEach { queries.insertType(organization.id.toString(), it, NameKey.of(it).value) }
    }

    private fun withTypes(rows: List<Organization>): List<Organization> {
        if (rows.isEmpty()) return emptyList()
        val typesByOrganization =
            queries
                .allTypeRows()
                .executeAsList()
                .groupBy({ it.organization_id }, { it.type })
        return rows.map { it.copy(types = typesByOrganization[it.id.toString()].orEmpty()) }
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
) = Organization(
    id = Uuid.parse(id),
    name = name,
    disambiguator = disambiguator,
    description = description,
    types = emptyList(),
    secret = secret,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
)
