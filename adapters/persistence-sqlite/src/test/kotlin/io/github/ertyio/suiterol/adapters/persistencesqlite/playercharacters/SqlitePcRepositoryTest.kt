// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.playercharacters

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.playercharacters.application.PcRepository
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqlitePcRepositoryTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-pc-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val now = Instant.fromEpochMilliseconds(1_700_000_000_123)

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepository(block: (PcRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqlitePcRepository(it.database)) }

    private fun pc(
        name: String,
        active: Boolean = true,
    ) = PlayerCharacter(Uuid.generateV7(), name, "joven", "Marta", "Desc of $name", "Bonds of $name", active, now, now)

    @Test
    fun `stores and reads back every value`() =
        withRepository { repository ->
            val kael = pc("Kael")
            repository.insert(kael)
            assertEquals(kael, repository.find(kael.id))
            assertNull(repository.find(Uuid.random()))
        }

    @Test
    fun `update replaces the values including active, and optional ones can be cleared`() =
        withRepository { repository ->
            val kael = pc("Kael").also(repository::insert)
            val changed = kael.copy(name = "Kaël", player = null, bonds = null, active = false)
            repository.update(changed)
            assertEquals(changed, repository.find(kael.id))
        }

    @Test
    fun `finds by name key ignoring case and accents, lists and counts`() =
        withRepository { repository ->
            val kael = pc("Kaël").also(repository::insert)
            repository.insert(pc("Lyra", active = false))
            assertEquals(listOf(kael), repository.findByNameKey(NameKey.of("KAEL")))
            assertEquals(2, repository.all().size)
            assertEquals(2, repository.count())
        }

    @Test
    fun `delete removes the PC and leaves the others`() =
        withRepository { repository ->
            val kael = pc("Kael").also(repository::insert)
            val mira = pc("Mira").also(repository::insert)
            repository.delete(kael.id)
            assertNull(repository.find(kael.id))
            assertEquals(mira, repository.find(mira.id))
            assertEquals(1, repository.count())
        }

    @Test
    fun `stores, replaces and lists the roles in order`() =
        withRepository { repository ->
            val borin = pc("Borin").copy(roles = listOf("mercenario", "líder del grupo")).also(repository::insert)
            assertEquals(borin, repository.find(borin.id))
            val changed = borin.copy(roles = listOf("explorador"))
            repository.update(changed)
            assertEquals(listOf("explorador"), repository.find(borin.id)?.roles)
            assertEquals(listOf("explorador"), repository.findByNameKey(NameKey.of("Borin")).single().roles)
            assertEquals(listOf("explorador"), repository.allRoles())
        }

    @Test
    fun `delete removes the roles of the PC because foreign keys are not enforced`() =
        databases.withCampaign(campaign) { connection ->
            val repository = SqlitePcRepository(connection.database)
            val borin = pc("Borin").copy(roles = listOf("mercenario")).also(repository::insert)
            val mira = pc("Mira").copy(roles = listOf("guía")).also(repository::insert)
            repository.delete(borin.id)
            val rows =
                connection.database.playerCharacterQueries
                    .allRoleRows()
                    .executeAsList()
            assertEquals(listOf(mira.id.toString()), rows.map { it.pc_id })
        }

    @Test
    fun `sets, changes and removes a portrait, and the general update keeps it`() =
        withRepository { repository ->
            val kael = pc("Kael").also(repository::insert)
            val portrait = Uuid.generateV7()
            repository.setPortrait(kael.id, portrait)
            assertEquals(kael.copy(portraitImageId = portrait), repository.find(kael.id))
            repository.update(kael.copy(name = "Kaël", portraitImageId = null))
            assertEquals(portrait, repository.find(kael.id)?.portraitImageId)
            repository.setPortrait(kael.id, null)
            assertNull(repository.find(kael.id)?.portraitImageId)
        }

    @Test
    fun `lists the PCs with a portrait and clears one image from all of them`() =
        withRepository { repository ->
            val shared = Uuid.generateV7()
            val kael = pc("Kael").also(repository::insert)
            val lyra = pc("Lyra", active = false).also(repository::insert)
            val mira = pc("Mira").also(repository::insert)
            repository.setPortrait(kael.id, shared)
            repository.setPortrait(lyra.id, shared)
            assertEquals(setOf(kael.id, lyra.id), repository.withPortrait().map { it.id }.toSet())
            repository.clearPortrait(shared)
            assertEquals(emptyList(), repository.withPortrait())
            assertNull(repository.find(mira.id)?.portraitImageId)
        }
}
