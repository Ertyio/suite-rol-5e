// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.images

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.features.images.domain.Image
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteImageRepositoryTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-image-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withStore(block: (SqliteImageRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqliteImageRepository(it.database)) }

    private fun image(
        name: String,
        hash: String,
        uploadedAt: Long,
    ) = Image(Uuid.generateV7(), name, ImageFormat.PNG, 42, hash, Instant.fromEpochMilliseconds(uploadedAt))

    @Test
    fun `stores and reads back an image by id and by hash`() =
        withStore { store ->
            val boceto = image("Boceto", "h1", 1_700_000_000_123)
            store.insert(boceto)
            assertEquals(boceto, store.find(boceto.id))
            assertEquals(boceto, store.findByHash("h1"))
            assertNull(store.find(Uuid.random()))
            assertNull(store.findByHash("other"))
        }

    @Test
    fun `lists the newest first and breaks ties by insertion order, newest first`() =
        withStore { store ->
            val old = image("Vieja", "h1", 1_000).also(store::insert)
            val first = image("Misma hora A", "h2", 2_000).also(store::insert)
            val second = image("Misma hora B", "h3", 2_000).also(store::insert)
            assertEquals(listOf(second, first, old), store.all())
        }

    @Test
    fun `renames and deletes`() =
        withStore { store ->
            val boceto = image("Boceto", "h1", 1).also(store::insert)
            store.rename(boceto.id, "Taberna")
            assertEquals("Taberna", store.find(boceto.id)?.name)
            store.delete(boceto.id)
            assertEquals(emptyList(), store.all())
        }

    @Test
    fun `the same content cannot be stored twice`() =
        withStore { store ->
            store.insert(image("A", "same", 1))
            assertFailsWith<Exception> { store.insert(image("B", "same", 2)) }
            assertEquals(1, store.all().size)
        }
}
