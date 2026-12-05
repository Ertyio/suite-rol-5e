// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.information

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.features.information.application.InfoItemRepository
import io.github.ertyio.suiterol.features.information.domain.InfoItem
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class SqliteInfoItemRepositoryTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-information-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withRepository(block: (InfoItemRepository) -> T): T =
        databases.withCampaign(campaign) { block(SqliteInfoItemRepository(it.database)) }

    private fun item(
        text: String,
        at: Long,
        title: String? = null,
        draft: Boolean = false,
        rumor: Boolean = false,
    ): InfoItem {
        val instant = Instant.fromEpochMilliseconds(1_700_000_000_000 + at)
        return InfoItem(Uuid.generateV7(), title, text, draft, rumor, instant, instant)
    }

    @Test
    fun `stores and reads back every value`() =
        withRepository { repository ->
            val stored = item("Valther **vende** mapas", 1, title = "Mapas", draft = true, rumor = true)
            repository.insert(stored)
            assertEquals(stored, repository.find(stored.id))
            assertNull(repository.find(Uuid.random()))
            val plain = item("Solo texto", 2).also(repository::insert)
            assertEquals(plain, repository.find(plain.id))
        }

    @Test
    fun `update replaces the values, clears the title and moves the item`() =
        withRepository { repository ->
            val stored = item("Uno", 1, title = "Titulo").also(repository::insert)
            val changed =
                stored.copy(
                    title = null,
                    text = "Dos",
                    draft = true,
                    updatedAt = Instant.fromEpochMilliseconds(5),
                )
            repository.update(changed)
            assertEquals(changed, repository.find(stored.id))
            assertEquals(1, repository.count())
        }

    @Test
    fun `lists the newest change first and filters by the marks`() =
        withRepository { repository ->
            val canon = item("Canon", 1).also(repository::insert)
            val draft = item("Borrador", 2, draft = true).also(repository::insert)
            val rumor = item("Rumor", 3, rumor = true).also(repository::insert)
            val both = item("Ambos", 4, draft = true, rumor = true).also(repository::insert)
            assertEquals(listOf(both, rumor, draft, canon), repository.all(null, null))
            assertEquals(listOf(both, draft), repository.all(draft = true, rumor = null))
            assertEquals(listOf(rumor, canon), repository.all(draft = false, rumor = null))
            assertEquals(listOf(both, rumor), repository.all(draft = null, rumor = true))
            assertEquals(listOf(draft, canon), repository.all(draft = null, rumor = false))
            assertEquals(listOf(both), repository.all(draft = true, rumor = true))
            assertEquals(listOf(canon), repository.all(draft = false, rumor = false))
        }

    @Test
    fun `ties on the change time are ordered by id, newest id first`() =
        withRepository { repository ->
            val first = item("Uno", 1).also(repository::insert)
            val second = item("Dos", 1).also(repository::insert)
            assertEquals(listOf(second, first), repository.all(null, null))
        }

    @Test
    fun `deletes and counts`() =
        withRepository { repository ->
            val gone = item("Uno", 1).also(repository::insert)
            val kept = item("Dos", 2).also(repository::insert)
            repository.delete(gone.id)
            assertNull(repository.find(gone.id))
            assertEquals(listOf(kept), repository.all(null, null))
            assertEquals(1, repository.count())
        }
}
