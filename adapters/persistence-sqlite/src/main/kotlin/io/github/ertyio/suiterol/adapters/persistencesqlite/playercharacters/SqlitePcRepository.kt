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
    }

    override fun find(id: Uuid): PlayerCharacter? = queries.selectById(id.toString(), ::row).executeAsOneOrNull()

    override fun findByNameKey(key: NameKey): List<PlayerCharacter> {
        val rows = queries.selectByNameKey(key.value, ::row)
        return rows.executeAsList()
    }

    override fun all(): List<PlayerCharacter> = queries.selectAll(::row).executeAsList()

    override fun delete(id: Uuid) {
        queries.deletePc(id.toString())
    }

    override fun count(): Int = queries.countAll().executeAsOne().toInt()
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
)
