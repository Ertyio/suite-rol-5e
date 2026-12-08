// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.npcs

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.npcs.application.NpcRepository
import io.github.ertyio.suiterol.features.npcs.domain.NarrativeStatus
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import io.github.ertyio.suiterol.features.npcs.domain.PartyStance
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [NpcRepository] over the `npc` and `npc_role` tables of a campaign database (plan 004 section 3).
 * Writes join the transaction opened by the use case; instants are epoch millis.
 */
@Suppress("TooManyFunctions")
class SqliteNpcRepository(
    database: SuiteDatabase,
) : NpcRepository {
    private val queries = database.npcQueries

    override fun insert(npc: Npc) {
        queries.insertNpc(
            npc.id.toString(),
            npc.name,
            NameKey.of(npc.name).value,
            npc.disambiguator,
            npc.disambiguator?.let { NameKey.of(it).value },
            npc.description,
            npc.motivations,
            npc.createdAt.toEpochMilliseconds(),
            npc.updatedAt.toEpochMilliseconds(),
            npc.partyStance?.name,
            npc.narrativeStatus?.name,
            npc.secret,
        )
        storeRoles(npc)
    }

    override fun update(npc: Npc) {
        queries.updateNpc(
            npc.name,
            NameKey.of(npc.name).value,
            npc.disambiguator,
            npc.disambiguator?.let { NameKey.of(it).value },
            npc.description,
            npc.motivations,
            npc.updatedAt.toEpochMilliseconds(),
            npc.partyStance?.name,
            npc.narrativeStatus?.name,
            npc.secret,
            npc.id.toString(),
        )
        queries.deleteRoles(npc.id.toString())
        storeRoles(npc)
    }

    override fun delete(id: Uuid) {
        queries.deleteRoles(id.toString())
        queries.deleteNpc(id.toString())
    }

    override fun find(id: Uuid): Npc? =
        queries
            .selectById(id.toString(), ::row)
            .executeAsOneOrNull()
            ?.let { withRoles(listOf(it)).single() }

    override fun findByNameKey(key: NameKey): List<Npc> {
        val rows = queries.selectByNameKey(key.value, ::row).executeAsList()
        return withRoles(rows)
    }

    override fun all(): List<Npc> = withRoles(queries.selectAll(::row).executeAsList())

    override fun setPortrait(
        id: Uuid,
        imageId: Uuid?,
    ) {
        queries.setPortrait(imageId?.toString(), id.toString())
    }

    override fun clearPortrait(imageId: Uuid) {
        queries.clearPortrait(imageId.toString())
    }

    // The roles are not read: the portraits of the gallery need only the name and the portrait.
    override fun withPortrait(): List<Npc> = queries.selectWithPortrait(::row).executeAsList()

    override fun allRoles(): List<String> = queries.distinctRoles().executeAsList()

    override fun count(): Int = queries.countAll().executeAsOne().toInt()

    private fun storeRoles(npc: Npc) {
        npc.roles.forEach { queries.insertRole(npc.id.toString(), it, NameKey.of(it).value) }
    }

    private fun withRoles(rows: List<Npc>): List<Npc> {
        if (rows.isEmpty()) return emptyList()
        val rolesByNpc =
            queries
                .allRoleRows()
                .executeAsList()
                .groupBy({ it.npc_id }, { it.role })
        return rows.map { it.copy(roles = rolesByNpc[it.id.toString()].orEmpty()) }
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
    motivations: String?,
    createdAt: Long,
    updatedAt: Long,
    partyStance: String?,
    narrativeStatus: String?,
    secret: String?,
    portraitImageId: String?,
) = Npc(
    id = Uuid.parse(id),
    name = name,
    disambiguator = disambiguator,
    description = description,
    motivations = motivations,
    roles = emptyList(),
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
    partyStance = partyStance?.let { PartyStance.valueOf(it) },
    narrativeStatus = narrativeStatus?.let { NarrativeStatus.valueOf(it) },
    secret = secret,
    portraitImageId = portraitImageId?.let { Uuid.parse(it) },
)
