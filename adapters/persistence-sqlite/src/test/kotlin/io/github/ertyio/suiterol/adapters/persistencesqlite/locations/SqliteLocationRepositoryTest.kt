// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.locations

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteTransactionRunner
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.features.locations.application.LocationRepository
import io.github.ertyio.suiterol.features.locations.domain.Location
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteLocationRepositoryTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-location-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val now = Instant.fromEpochMilliseconds(1_700_000_000_123)

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepository(block: (LocationRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqliteLocationRepository(it.database)) }

    private fun location(
        name: String,
        parentId: Uuid? = null,
        disambiguator: String? = null,
        types: List<String> = emptyList(),
    ) = Location(Uuid.generateV7(), name, disambiguator, "Description of $name", types, parentId, now, now)

    @Test
    fun `stores and reads back every value, the types in order`() =
        withRepository { repository ->
            val port = location("Puerto Gris", disambiguator = "norte", types = listOf("puerto", "ciudad", "Zona"))
            repository.insert(port)
            assertEquals(port, repository.find(port.id))
            assertNull(repository.find(Uuid.random()))
        }

    @Test
    fun `finds by name key ignoring case and accents`() =
        withRepository { repository ->
            val bay = location("Bahía del Faro").also(repository::insert)
            repository.insert(location("Puerto Gris"))
            assertEquals(listOf(bay), repository.findByNameKey(NameKey.of("BAHIA  del faro")))
            assertEquals(emptyList(), repository.findByNameKey(NameKey.of("Nada")))
        }

    @Test
    fun `lists children, all locations, counts and distinct types`() =
        withRepository { repository ->
            val port = location("Puerto Gris", types = listOf("ciudad")).also(repository::insert)
            val inn = location("Sirena", port.id, types = listOf("ciudad", "taberna")).also(repository::insert)
            val cellar = location("Bodega", inn.id).also(repository::insert)
            assertEquals(listOf(inn), repository.childrenOf(port.id))
            assertEquals(emptyList(), repository.childrenOf(cellar.id))
            assertEquals(setOf(port, inn, cellar), repository.all().toSet())
            assertEquals(3, repository.count())
            assertEquals(setOf("ciudad", "taberna"), repository.allTypes().toSet())
        }

    @Test
    fun `update replaces values, parent and types`() =
        withRepository { repository ->
            val port = location("Puerto Gris", types = listOf("ciudad")).also(repository::insert)
            val realm = location("Reino de Marea").also(repository::insert)
            val changed =
                port.copy(
                    name = "Puerto Nuevo",
                    disambiguator = "sur",
                    description = null,
                    types = listOf("puerto"),
                    parentId = realm.id,
                    updatedAt = Instant.fromEpochMilliseconds(1_700_000_999_000),
                )
            repository.update(changed)
            assertEquals(changed, repository.find(port.id))
            assertEquals(emptyList(), repository.findByNameKey(NameKey.of("Puerto Gris")))
            assertEquals(listOf(changed), repository.childrenOf(realm.id))
            repository.update(changed.copy(parentId = null))
            assertNull(repository.find(port.id)?.parentId)
        }

    @Test
    fun `a rolled back transaction leaves nothing`() {
        databases.withCampaign(campaign) { connection ->
            val repository = SqliteLocationRepository(connection.database)
            assertFailsWith<IllegalStateException> {
                SqliteTransactionRunner(connection.database).inTransaction {
                    repository.insert(location("Puerto Gris", types = listOf("ciudad")))
                    error("boom")
                }
            }
            assertEquals(0, repository.count())
            assertEquals(emptyList(), repository.allTypes())
        }
    }

    @Test
    fun `stores, reads back and clears the secret part`() =
        withRepository { repository ->
            val port = location("Puerto Gris").copy(secret = "Hay una cripta")
            repository.insert(port)
            assertEquals(port, repository.find(port.id))
            val cleared = port.copy(secret = null)
            repository.update(cleared)
            assertEquals(cleared, repository.find(port.id))
        }

    @Test
    fun `delete removes the location and its types and leaves the others`() =
        withRepository { repository ->
            val port = location("Puerto Gris", types = listOf("ciudad")).also(repository::insert)
            val coast = location("Costa Rota", types = listOf("region")).also(repository::insert)
            repository.delete(port.id)
            assertNull(repository.find(port.id))
            assertEquals(coast, repository.find(coast.id))
            assertEquals(listOf("region"), repository.allTypes())
        }

    @Test
    fun `moveChildren sets the parent of the direct children only, or the root`() =
        withRepository { repository ->
            val coast = location("Costa Rota").also(repository::insert)
            val port = location("Puerto Gris", coast.id).also(repository::insert)
            val pier = location("Muelle", port.id).also(repository::insert)
            val lighthouse = location("Faro", port.id).also(repository::insert)
            val warehouse = location("Almacen", pier.id).also(repository::insert)
            repository.moveChildren(port.id, coast.id)
            assertEquals(coast.id, repository.find(pier.id)?.parentId)
            assertEquals(coast.id, repository.find(lighthouse.id)?.parentId)
            assertEquals(pier.id, repository.find(warehouse.id)?.parentId)
            assertEquals(coast.id, repository.find(port.id)?.parentId)
            repository.moveChildren(coast.id, null)
            assertNull(repository.find(pier.id)?.parentId)
            assertNull(repository.find(port.id)?.parentId)
        }
}
