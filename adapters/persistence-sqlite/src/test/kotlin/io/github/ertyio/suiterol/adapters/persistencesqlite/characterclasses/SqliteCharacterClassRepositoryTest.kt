// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.characterclasses

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassRepository
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteCharacterClassRepositoryTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-character-class-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val now = Instant.fromEpochMilliseconds(1_700_000_000_123)

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepository(block: (CharacterClassRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqliteCharacterClassRepository(it.database)) }

    private fun characterClass(name: String) =
        CharacterClass(Uuid.generateV7(), name, now, Instant.fromEpochMilliseconds(5))

    @Test
    fun `stores and reads back every value`() =
        withRepository { repository ->
            val rogue = characterClass("Pícaro")
            repository.insert(rogue)
            assertEquals(rogue, repository.find(rogue.id))
            assertNull(repository.find(Uuid.random()))
        }

    @Test
    fun `update replaces the name and the update instant`() =
        withRepository { repository ->
            val rogue = characterClass("Pícaro").also(repository::insert)
            val changed = rogue.copy(name = "Ladrón", updatedAt = Instant.fromEpochMilliseconds(99))
            repository.update(changed)
            assertEquals(changed, repository.find(rogue.id))
            assertEquals(listOf(changed), repository.findByNameKey(NameKey.of("LADRON")))
            assertEquals(emptyList(), repository.findByNameKey(NameKey.of("Pícaro")))
        }

    @Test
    fun `finds by name key ignoring case and accents, lists and counts`() =
        withRepository { repository ->
            val rogue = characterClass("Pícaro").also(repository::insert)
            repository.insert(characterClass("Herrero"))
            assertEquals(listOf(rogue), repository.findByNameKey(NameKey.of("PICARO")))
            assertEquals(2, repository.all().size)
            assertEquals(2, repository.count())
        }

    @Test
    fun `delete removes the class and leaves the others`() =
        withRepository { repository ->
            val rogue = characterClass("Pícaro").also(repository::insert)
            val smith = characterClass("Herrero").also(repository::insert)
            repository.delete(rogue.id)
            assertNull(repository.find(rogue.id))
            assertEquals(listOf(smith), repository.all())
        }
}
