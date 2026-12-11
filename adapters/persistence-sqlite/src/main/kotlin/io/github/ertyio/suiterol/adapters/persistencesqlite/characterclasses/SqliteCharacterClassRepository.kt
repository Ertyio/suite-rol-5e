// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.characterclasses

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassRepository
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [CharacterClassRepository] over the `character_class` table of a campaign database (plan 008 section 3, with the
 * description of spec 014 FR-015).
 * Writes join the transaction opened by the use case; instants are epoch millis.
 */
class SqliteCharacterClassRepository(
    database: SuiteDatabase,
) : CharacterClassRepository {
    private val queries = database.characterClassQueries

    override fun insert(characterClass: CharacterClass) {
        queries.insertCharacterClass(
            characterClass.id.toString(),
            characterClass.name,
            NameKey.of(characterClass.name).value,
            characterClass.createdAt.toEpochMilliseconds(),
            characterClass.updatedAt.toEpochMilliseconds(),
            characterClass.description,
        )
    }

    override fun update(characterClass: CharacterClass) {
        queries.updateCharacterClass(
            characterClass.name,
            NameKey.of(characterClass.name).value,
            characterClass.updatedAt.toEpochMilliseconds(),
            characterClass.description,
            characterClass.id.toString(),
        )
    }

    override fun find(id: Uuid): CharacterClass? = queries.selectById(id.toString(), ::row).executeAsOneOrNull()

    override fun findByNameKey(key: NameKey): List<CharacterClass> =
        queries.selectByNameKey(key.value, ::row).executeAsList()

    override fun all(): List<CharacterClass> = queries.selectAll(::row).executeAsList()

    override fun delete(id: Uuid) {
        queries.deleteCharacterClass(id.toString())
    }

    override fun count(): Int = queries.countAll().executeAsOne().toInt()
}

// Maps the columns of the generated queries; the key column is derived from the name.
@Suppress("LongParameterList", "UnusedParameter")
private fun row(
    id: String,
    name: String,
    nameKey: String,
    createdAt: Long,
    updatedAt: Long,
    description: String?,
) = CharacterClass(
    id = Uuid.parse(id),
    name = name,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
    description = description,
)
