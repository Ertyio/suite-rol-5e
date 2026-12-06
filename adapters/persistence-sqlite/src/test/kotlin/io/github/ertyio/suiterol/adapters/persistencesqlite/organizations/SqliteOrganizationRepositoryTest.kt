// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.organizations

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.organizations.application.OrganizationRepository
import io.github.ertyio.suiterol.features.organizations.domain.Organization
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteOrganizationRepositoryTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-organization-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val now = Instant.fromEpochMilliseconds(1_700_000_000_123)

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepository(block: (OrganizationRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqliteOrganizationRepository(it.database)) }

    private fun organization(
        name: String,
        types: List<String> = emptyList(),
    ) = Organization(Uuid.generateV7(), name, "de Ventormenta", "Desc of $name", types, "Secret of $name", now, now)

    @Test
    fun `stores and reads back every value, the types in order`() =
        withRepository { repository ->
            val gremio = organization("Gremio", listOf("gremio", "comercio", "Zona"))
            repository.insert(gremio)
            assertEquals(gremio, repository.find(gremio.id))
            assertNull(repository.find(Uuid.random()))
        }

    @Test
    fun `update replaces the values and types and clears the secret`() =
        withRepository { repository ->
            val gremio = organization("Gremio", listOf("gremio")).also(repository::insert)
            val changed = gremio.copy(name = "Gremió", types = listOf("culto"), secret = null)
            repository.update(changed)
            assertEquals(changed, repository.find(gremio.id))
            assertEquals(listOf("culto"), repository.allTypes())
        }

    @Test
    fun `finds by name key, lists and counts`() =
        withRepository { repository ->
            val gremio = organization("Gremió", listOf("a")).also(repository::insert)
            repository.insert(organization("Culto", listOf("b")))
            assertEquals(listOf(gremio), repository.findByNameKey(NameKey.of("GREMIO")))
            assertEquals(2, repository.all().size)
            assertEquals(2, repository.count())
        }

    @Test
    fun `delete removes the organization and its types and leaves the others`() =
        withRepository { repository ->
            val gremio = organization("Gremio", listOf("gremio")).also(repository::insert)
            val culto = organization("Culto", listOf("culto")).also(repository::insert)
            repository.delete(gremio.id)
            assertNull(repository.find(gremio.id))
            assertEquals(culto, repository.find(culto.id))
            assertEquals(listOf("culto"), repository.allTypes())
        }
}
