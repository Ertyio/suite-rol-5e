// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import io.github.ertyio.suiterol.core.campaign.application.StorageOpenResult
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CampaignDatabasesTest {
    private val root: Path = Files.createTempDirectory("suite-campaigns-test")
    private val databases = CampaignDatabases(root)
    private val storage = SqliteCampaignStorage(databases)

    @AfterTest
    fun closeAll() = databases.close()

    @Test
    fun `create makes campaigns folder and campaign db`() {
        val id = CampaignId.generate()
        storage.create(id)
        assertTrue(databases.folderOf(id).resolve("campaign.db").exists())
    }

    @Test
    fun `withCampaign keeps one database open and switching closes the previous`() {
        val a = CampaignId.generate()
        val b = CampaignId.generate()
        storage.create(a)
        storage.create(b)
        val first = databases.withCampaign(a) { it.driver }
        assertEquals(a, databases.currentCampaign)
        assertTrue(databases.withCampaign(a) { it.driver } === first)
        val second = databases.withCampaign(b) { it.driver }
        assertFalse(first === second)
        assertEquals(b, databases.currentCampaign)
        assertEquals(listOf("1"), second.strings("SELECT '1'"))
    }

    @Test
    fun `withCampaign refuses a campaign without database`() {
        assertFailsWith<IllegalStateException> { databases.withCampaign(CampaignId.generate()) { } }
    }

    @Test
    fun `data is isolated per campaign`() {
        val a = CampaignId.generate()
        val b = CampaignId.generate()
        storage.create(a)
        storage.create(b)
        databases.withCampaign(a) {
            it.driver.execute(null, "INSERT INTO schema_info(key, value) VALUES ('k', 'a')", 0)
        }
        assertEquals(emptyList(), databases.withCampaign(b) { it.driver.strings("SELECT value FROM schema_info") })
        assertEquals(listOf("a"), databases.withCampaign(a) { it.driver.strings("SELECT value FROM schema_info") })
    }

    @Test
    fun `delete removes the folder and works for the open campaign`() {
        val id = CampaignId.generate()
        storage.create(id)
        databases.withCampaign(id) { }
        storage.delete(id)
        assertFalse(databases.folderOf(id).exists())
    }

    @Test
    fun `open of a newer campaign database returns NewerVersion and leaves the file untouched`() {
        val id = CampaignId.generate()
        storage.create(id)
        val file = databases.folderOf(id).resolve("campaign.db")
        SqliteDatabases.open(databases.folderOf(id), "campaign.db").use {
            it.execute(null, "PRAGMA user_version = ${SqliteDatabases.campaignSchema.version + 1}", 0)
        }
        val before = Files.readAllBytes(file)

        assertEquals(StorageOpenResult.NewerVersion, storage.open(id))
        assertFailsWith<NewerSchemaVersion> { databases.withCampaign(id) { } }

        assertTrue(before.contentEquals(Files.readAllBytes(file)))
    }

    @Test
    fun `open of a current campaign returns Opened`() {
        val id = CampaignId.generate()
        storage.create(id)
        assertEquals(StorageOpenResult.Opened, storage.open(id))
    }

    @Test
    fun `nested transactions join the outer one and an exception rolls everything back`() {
        val id = CampaignId.generate()
        storage.create(id)
        databases.withCampaign(id) { db ->
            val runner = SqliteTransactionRunner(db.database)

            fun count() = db.driver.longs("SELECT count(*) FROM schema_info").single()

            assertFailsWith<IllegalArgumentException> {
                runner.inTransaction {
                    db.driver.execute(null, "INSERT INTO schema_info(key, value) VALUES ('a', '1')", 0)
                    runner.inTransaction {
                        db.driver.execute(null, "INSERT INTO schema_info(key, value) VALUES ('b', '2')", 0)
                    }
                    throw IllegalArgumentException("boom")
                }
            }
            assertEquals(0L, count())

            val result =
                runner.inTransaction {
                    db.driver.execute(null, "INSERT INTO schema_info(key, value) VALUES ('c', '3')", 0)
                    runner.inTransaction { 7 }
                }
            assertEquals(7, result)
            assertEquals(1L, count())

            assertFailsWith<IllegalStateException> {
                runner.inTransaction {
                    runner.inTransaction {
                        db.driver.execute(null, "INSERT INTO schema_info(key, value) VALUES ('d', '4')", 0)
                        error("inner")
                    }
                }
            }
            assertEquals(1L, count())
        }
    }
}
