// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import io.github.ertyio.suiterol.core.campaign.domain.Campaign
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant

class SqliteCampaignCatalogTest {
    private val root: Path = Files.createTempDirectory("suite-index-test")
    private val driver = IndexDatabase.open(root)
    private val catalog = SqliteCampaignCatalog(driver)

    @AfterTest
    fun close() = driver.close()

    private fun campaign(
        name: String,
        description: String? = null,
    ) = Campaign(
        CampaignId.generate(),
        name,
        description,
        Instant.fromEpochMilliseconds(1_000),
        Instant.fromEpochMilliseconds(2_000),
    )

    @Test
    fun `add then find and list round-trip every field`() {
        val c = campaign("La Maldición", "desc")
        catalog.add(c)
        assertEquals(c, catalog.find(c.id))
        assertEquals(listOf(c), catalog.list())
        assertNull(catalog.find(CampaignId.generate()))
    }

    @Test
    fun `findByNameKey ignores case and accents`() {
        val c = campaign("La Maldición")
        catalog.add(c)
        assertEquals(c, catalog.findByNameKey(NameKey.of("  la   MALDICION ")))
        assertNull(catalog.findByNameKey(NameKey.of("Otra")))
    }

    @Test
    fun `update replaces the row and remove deletes it`() {
        val c = campaign("Uno")
        catalog.add(c)
        val changed = c.copy(name = "Dos", description = null, lastUsedAt = Instant.fromEpochMilliseconds(5_000))
        catalog.update(changed)
        assertEquals(changed, catalog.find(c.id))
        assertNull(catalog.findByNameKey(NameKey.of("Uno")))
        catalog.remove(c.id)
        assertEquals(emptyList(), catalog.list())
    }

    @Test
    fun `the name key is unique`() {
        catalog.add(campaign("Uno"))
        assertFailsWith<Exception> { catalog.add(campaign("UNO")) }
    }

    @Test
    fun `data survives reopening the index`() {
        val c = campaign("Persistente")
        catalog.add(c)
        driver.close()
        IndexDatabase.open(root).use { assertEquals(listOf(c), SqliteCampaignCatalog(it).list()) }
    }
}
