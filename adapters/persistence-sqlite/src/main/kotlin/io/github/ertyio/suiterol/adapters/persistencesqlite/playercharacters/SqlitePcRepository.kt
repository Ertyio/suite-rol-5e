// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.playercharacters

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.playercharacters.application.PcRepository
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [PcRepository] over the `player_character` table of a campaign database (plan 005 section 3).
 * Writes join the transaction opened by the use case; instants are epoch millis.
 */
@Suppress("TooManyFunctions")
class SqlitePcRepository(
    database: SuiteDatabase,
) : PcRepository {
    private val queries = database.playerCharacterQueries

    override fun insert(pc: PlayerCharacter) {
        queries.insertPc(
            pc.id.toString(),
            pc.name,
            NameKey.of(pc.name).value,
            pc.disambiguator,
            pc.disambiguator?.let { NameKey.of(it).value },
            pc.player,
            pc.description,
            pc.bonds,
            if (pc.active) 1L else 0L,
            pc.createdAt.toEpochMilliseconds(),
            pc.updatedAt.toEpochMilliseconds(),
        )
        storeRoles(pc)
    }

    override fun update(pc: PlayerCharacter) {
        queries.updatePc(
            pc.name,
            NameKey.of(pc.name).value,
            pc.disambiguator,
            pc.disambiguator?.let { NameKey.of(it).value },
            pc.player,
            pc.description,
            pc.bonds,
            if (pc.active) 1L else 0L,
            pc.updatedAt.toEpochMilliseconds(),
            pc.id.toString(),
        )
        queries.deleteRoles(pc.id.toString())
        storeRoles(pc)
    }

    override fun find(id: Uuid): PlayerCharacter? =
        queries
            .selectById(id.toString(), ::row)
            .executeAsOneOrNull()
            ?.let { withRoles(listOf(it)).single() }

    override fun findByNameKey(key: NameKey): List<PlayerCharacter> =
        withRoles(queries.selectByNameKey(key.value, ::row).executeAsList())

    override fun all(): List<PlayerCharacter> = withRoles(queries.selectAll(::row).executeAsList())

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
    override fun withPortrait(): List<PlayerCharacter> = queries.selectWithPortrait(::row).executeAsList()

    override fun allRoles(): List<String> = queries.distinctRoles().executeAsList()

    // Foreign keys are not enforced in this app, so the roles are removed here, as the NPC repository does.
    override fun delete(id: Uuid) {
        queries.deleteRoles(id.toString())
        queries.deletePc(id.toString())
    }

    override fun count(): Int = queries.countAll().executeAsOne().toInt()

    private fun storeRoles(pc: PlayerCharacter) {
        pc.roles.forEach { queries.insertRole(pc.id.toString(), it, NameKey.of(it).value) }
    }

    private fun withRoles(rows: List<PlayerCharacter>): List<PlayerCharacter> {
        if (rows.isEmpty()) return emptyList()
        val rolesByPc =
            queries
                .allRoleRows()
                .executeAsList()
                .groupBy({ it.pc_id }, { it.role })
        return rows.map { it.copy(roles = rolesByPc[it.id.toString()].orEmpty()) }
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
    player: String?,
    description: String?,
    bonds: String?,
    active: Long,
    createdAt: Long,
    updatedAt: Long,
    portraitImageId: String?,
) = PlayerCharacter(
    id = Uuid.parse(id),
    name = name,
    disambiguator = disambiguator,
    player = player,
    description = description,
    bonds = bonds,
    active = active != 0L,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
    portraitImageId = portraitImageId?.let { Uuid.parse(it) },
)
