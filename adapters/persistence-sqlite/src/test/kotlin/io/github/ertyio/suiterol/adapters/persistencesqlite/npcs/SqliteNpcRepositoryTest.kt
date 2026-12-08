// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.npcs

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteTransactionRunner
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.npcs.application.NpcRepository
import io.github.ertyio.suiterol.features.npcs.domain.NarrativeStatus
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import io.github.ertyio.suiterol.features.npcs.domain.PartyStance
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteNpcRepositoryTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-npc-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val now = Instant.fromEpochMilliseconds(1_700_000_000_123)

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepository(block: (NpcRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqliteNpcRepository(it.database)) }

    private fun npc(
        name: String,
        disambiguator: String? = null,
        roles: List<String> = emptyList(),
    ) = Npc(Uuid.generateV7(), name, disambiguator, "Description of $name", "Motivations of $name", roles, now, now)

    @Test
    fun `stores and reads back every value, the roles in order`() =
        withRepository { repository ->
            val elira = npc("Elira", "del puerto", listOf("mercader", "informante", "Zona"))
            repository.insert(elira)
            assertEquals(elira, repository.find(elira.id))
            assertNull(repository.find(Uuid.random()))
        }

    @Test
    fun `finds by name key ignoring case and accents`() =
        withRepository { repository ->
            val elira = npc("Elíra").also(repository::insert)
            repository.insert(npc("Brunilda"))
            assertEquals(listOf(elira), repository.findByNameKey(NameKey.of("ELIRA")))
            assertEquals(emptyList(), repository.findByNameKey(NameKey.of("Nada")))
        }

    @Test
    fun `lists all NPCs, counts and distinct roles`() =
        withRepository { repository ->
            val elira = npc("Elira", roles = listOf("mercader")).also(repository::insert)
            val brunilda = npc("Brunilda", roles = listOf("mercader", "marinera")).also(repository::insert)
            assertEquals(setOf(elira, brunilda), repository.all().toSet())
            assertEquals(2, repository.count())
            assertEquals(setOf("mercader", "marinera"), repository.allRoles().toSet())
        }

    @Test
    fun `update replaces values and roles`() =
        withRepository { repository ->
            val elira = npc("Elira", roles = listOf("mercader")).also(repository::insert)
            val changed =
                elira.copy(
                    name = "Elira Vance",
                    disambiguator = "sur",
                    description = null,
                    motivations = null,
                    roles = listOf("informante"),
                    updatedAt = Instant.fromEpochMilliseconds(1_700_000_999_000),
                )
            repository.update(changed)
            assertEquals(changed, repository.find(elira.id))
            assertEquals(emptyList(), repository.findByNameKey(NameKey.of("Elira")))
        }

    @Test
    fun `a rolled back transaction leaves nothing`() {
        databases.withCampaign(campaign) { connection ->
            val repository = SqliteNpcRepository(connection.database)
            assertFailsWith<IllegalStateException> {
                SqliteTransactionRunner(connection.database).inTransaction {
                    repository.insert(npc("Elira", roles = listOf("mercader")))
                    error("boom")
                }
            }
            assertEquals(0, repository.count())
            assertEquals(emptyList(), repository.allRoles())
        }
    }

    @Test
    fun `stores and reads back the party stance, narrative status and secret part, then clears them`() =
        withRepository { repository ->
            val elira =
                npc("Elira").copy(
                    partyStance = PartyStance.FORMER_COMPANION,
                    narrativeStatus = NarrativeStatus.MISSING,
                    secret = "Es la espía",
                )
            repository.insert(elira)
            assertEquals(elira, repository.find(elira.id))
            val cleared = elira.copy(partyStance = null, narrativeStatus = null, secret = null)
            repository.update(cleared)
            assertEquals(cleared, repository.find(elira.id))
        }

    @Test
    fun `delete removes the NPC and its roles and leaves the others`() =
        withRepository { repository ->
            val elira = npc("Elira", roles = listOf("mercader")).also(repository::insert)
            val brunilda = npc("Brunilda", roles = listOf("marinera")).also(repository::insert)
            repository.delete(elira.id)
            assertNull(repository.find(elira.id))
            assertEquals(brunilda, repository.find(brunilda.id))
            assertEquals(listOf("marinera"), repository.allRoles())
            repository.delete(Uuid.random())
            assertEquals(1, repository.count())
        }

    @Test
    fun `sets, changes and removes a portrait without touching the other values`() =
        withRepository { repository ->
            val elira = npc("Elira", roles = listOf("mercader")).also(repository::insert)
            val portrait = Uuid.generateV7()
            repository.setPortrait(elira.id, portrait)
            assertEquals(elira.copy(portraitImageId = portrait), repository.find(elira.id))
            repository.setPortrait(elira.id, null)
            assertEquals(elira, repository.find(elira.id))
        }

    @Test
    fun `the general update keeps the portrait`() =
        withRepository { repository ->
            val elira = npc("Elira").also(repository::insert)
            val portrait = Uuid.generateV7()
            repository.setPortrait(elira.id, portrait)
            repository.update(elira.copy(name = "Elira la Roja", portraitImageId = null))
            assertEquals(portrait, repository.find(elira.id)?.portraitImageId)
        }

    @Test
    fun `lists the NPCs with a portrait and clears one image from all of them`() =
        withRepository { repository ->
            val shared = Uuid.generateV7()
            val other = Uuid.generateV7()
            val a = npc("Elira").also(repository::insert)
            val b = npc("Varo").also(repository::insert)
            val c = npc("Sin retrato").also(repository::insert)
            val d = npc("Otra imagen").also(repository::insert)
            repository.setPortrait(a.id, shared)
            repository.setPortrait(b.id, shared)
            repository.setPortrait(d.id, other)
            assertEquals(setOf(a.id, b.id, d.id), repository.withPortrait().map { it.id }.toSet())
            repository.clearPortrait(shared)
            assertEquals(listOf(d.id), repository.withPortrait().map { it.id })
            assertNull(repository.find(a.id)?.portraitImageId)
            assertNull(repository.find(c.id)?.portraitImageId)
        }
}
