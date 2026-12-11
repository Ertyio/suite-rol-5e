// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.concepts

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptRepository
import io.github.ertyio.suiterol.features.concepts.domain.WorldConcept
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteWorldConceptRepositoryTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-concept-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val now = Instant.fromEpochMilliseconds(1_700_000_000_123)

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepository(block: (WorldConceptRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqliteWorldConceptRepository(it.database)) }

    private fun concept(
        name: String,
        types: List<String> = emptyList(),
    ) = WorldConcept(Uuid.generateV7(), name, "de Ventormenta", "Desc of $name", types, "Secret of $name", now, now)

    @Test
    fun `stores and reads back every value, the types in order`() =
        withRepository { repository ->
            val gremio = concept("Gremio", listOf("gremio", "comercio", "Zona"))
            repository.insert(gremio)
            assertEquals(gremio, repository.find(gremio.id))
            assertNull(repository.find(Uuid.random()))
        }

    @Test
    fun `update replaces the values and types and clears the secret`() =
        withRepository { repository ->
            val gremio = concept("Gremio", listOf("gremio")).also(repository::insert)
            val changed = gremio.copy(name = "Gremió", types = listOf("culto"), secret = null)
            repository.update(changed)
            assertEquals(changed, repository.find(gremio.id))
            assertEquals(listOf("culto"), repository.allTypes())
        }

    @Test
    fun `types come in order of first use, the oldest concept first`() =
        withRepository { repository ->
            val later = Instant.fromEpochMilliseconds(now.toEpochMilliseconds() + 1_000)
            repository.insert(concept("Nuevo", listOf("Reliquia", "zeta")).copy(createdAt = later, updatedAt = later))
            repository.insert(concept("Viejo", listOf("reliquia", "alfa")))
            assertEquals(listOf("alfa", "reliquia", "Reliquia", "zeta"), repository.allTypes())
        }

    @Test
    fun `finds by name key, lists and counts`() =
        withRepository { repository ->
            val gremio = concept("Gremió", listOf("a")).also(repository::insert)
            repository.insert(concept("Culto", listOf("b")))
            assertEquals(listOf(gremio), repository.findByNameKey(NameKey.of("GREMIO")))
            assertEquals(2, repository.all().size)
            assertEquals(2, repository.count())
        }

    @Test
    fun `delete removes the concept and its types and leaves the others`() =
        withRepository { repository ->
            val gremio = concept("Gremio", listOf("gremio")).also(repository::insert)
            val culto = concept("Culto", listOf("culto")).also(repository::insert)
            repository.delete(gremio.id)
            assertNull(repository.find(gremio.id))
            assertEquals(culto, repository.find(culto.id))
            assertEquals(listOf("culto"), repository.allTypes())
        }
}
