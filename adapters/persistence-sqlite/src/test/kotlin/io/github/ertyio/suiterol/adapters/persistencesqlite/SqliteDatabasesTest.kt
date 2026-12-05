// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SqliteDatabasesTest {
    private val folder: Path = Files.createTempDirectory("suite-sqlite-test").resolve("campaign")

    @Test
    fun `creates the file and its folder when missing`() {
        assertTrue(!folder.exists())
        SqliteDatabases.open(folder, "campaign.db").close()
        assertTrue(folder.resolve("campaign.db").exists())
    }

    @Test
    fun `records the schema version`() {
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(listOf(SuiteDatabase.Schema.version), it.longs("PRAGMA user_version"))
        }
    }

    @Test
    fun `applies migrations once and a second open is a no-op`() {
        SqliteDatabases.open(folder, "campaign.db").use {
            it.execute(null, "INSERT INTO schema_info(key, value) VALUES ('k', 'v')", 0)
        }
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(listOf("v"), it.strings("SELECT value FROM schema_info"))
            assertEquals(listOf(SuiteDatabase.Schema.version), it.longs("PRAGMA user_version"))
        }
    }

    @Test
    fun `fts5 with unicode61 remove_diacritics 2 matches accents and case`() {
        SqliteDatabases.open(folder, "campaign.db").use {
            it.execute(
                null,
                "CREATE VIRTUAL TABLE search USING fts5(name, tokenize = 'unicode61 remove_diacritics 2')",
                0,
            )
            listOf("Élira", "ELIRA", "Borin").forEach { n ->
                it.execute(null, "INSERT INTO search(name) VALUES ('$n')", 0)
            }
            val found = it.strings("SELECT name FROM search WHERE search MATCH 'elira' ORDER BY rowid")
            assertEquals(listOf("Élira", "ELIRA"), found)
        }
    }

    @Test
    fun `campaign schema creates every campaign table including the fts5 search_entry`() {
        SqliteDatabases.open(folder, "campaign.db").use {
            val tables = it.strings("SELECT name FROM sqlite_master WHERE type = 'table'")
            listOf("npc", "npc_role", "location", "location_type", "link", "search_entry").forEach { t ->
                assertTrue(t in tables, "missing table $t")
            }
            it.execute(
                null,
                "INSERT INTO search_entry(entity_type, entity_id, field, text) VALUES ('NPC', 'x', 'name', 'Élira')",
                0,
            )
            assertEquals(
                listOf("x"),
                it.strings("SELECT entity_id FROM search_entry WHERE search_entry MATCH 'elira'"),
            )
        }
    }

    @Test
    fun `search_vocab exposes the indexed terms folded`() {
        SqliteDatabases.open(folder, "campaign.db").use {
            it.execute(
                null,
                "INSERT INTO search_entry(entity_type, entity_id, field, text) VALUES ('NPC', 'x', 'name', 'Élira')",
                0,
            )
            assertEquals(listOf("elira"), it.strings("SELECT term FROM search_vocab"))
        }
    }

    @Test
    fun `migrates a version 1 database to version 2 keeping its data`() {
        SqliteDatabases.open(folder, "fake.db", fakeSchema(1)).use {
            it.execute(null, "INSERT INTO item(name) VALUES ('kept')", 0)
            assertEquals(listOf(1L), it.longs("PRAGMA user_version"))
        }
        SqliteDatabases.open(folder, "fake.db", fakeSchema(2)).use {
            assertEquals(listOf(2L), it.longs("PRAGMA user_version"))
            assertEquals(listOf("kept"), it.strings("SELECT name FROM item"))
            it.execute(null, "UPDATE item SET note = 'n'", 0)
            assertEquals(listOf("n"), it.strings("SELECT note FROM item"))
        }
    }

    @Test
    fun `a creation that fails halfway leaves no table behind`() {
        assertFailsWith<IllegalStateException> { SqliteDatabases.open(folder, "fake.db", failingSchema(1)) }

        SqliteDatabases.open(folder, "fake.db", fakeSchema(1)).use {
            assertEquals(listOf(1L), it.longs("PRAGMA user_version"))
            assertEquals(listOf("item"), it.strings("SELECT name FROM sqlite_master WHERE type = 'table'"))
        }
    }

    @Test
    fun `a migration that fails halfway keeps the previous version and data`() {
        SqliteDatabases.open(folder, "fake.db", fakeSchema(1)).use {
            it.execute(null, "INSERT INTO item(name) VALUES ('kept')", 0)
        }

        assertFailsWith<IllegalStateException> { SqliteDatabases.open(folder, "fake.db", failingSchema(2)) }

        SqliteDatabases.open(folder, "fake.db", fakeSchema(1)).use {
            assertEquals(listOf(1L), it.longs("PRAGMA user_version"))
            assertEquals(listOf("item"), it.strings("SELECT name FROM sqlite_master WHERE type = 'table'"))
            assertEquals(listOf("kept"), it.strings("SELECT name FROM item"))
        }
    }

    @Test
    fun `refuses a newer database without touching the file`() {
        SqliteDatabases.open(folder, "fake.db", fakeSchema(2)).use {
            it.execute(null, "INSERT INTO item(name) VALUES ('x')", 0)
        }
        val file = folder.resolve("fake.db")
        val before = Files.readAllBytes(file)

        val error = assertFailsWith<NewerSchemaVersion> { SqliteDatabases.open(folder, "fake.db", fakeSchema(1)) }

        assertEquals(2L, error.found)
        assertEquals(1L, error.supported)
        assertTrue(before.contentEquals(Files.readAllBytes(file)))
        val files = Files.list(folder).use { s -> s.map { p -> p.fileName.toString() }.toList() }
        assertEquals(listOf("fake.db"), files)
    }

    /** Creates or migrates one table, then fails: nothing of it may remain. */
    private fun failingSchema(version: Long): SqlSchema<QueryResult.Value<Unit>> =
        object : SqlSchema<QueryResult.Value<Unit>> {
            override val version: Long = version

            override fun create(driver: SqlDriver): QueryResult.Value<Unit> {
                driver.execute(null, "CREATE TABLE item (name TEXT NOT NULL)", 0)
                driver.execute(null, "CREATE TABLE half (name TEXT)", 0)
                error("creation failed")
            }

            override fun migrate(
                driver: SqlDriver,
                oldVersion: Long,
                newVersion: Long,
                vararg callbacks: AfterVersion,
            ): QueryResult.Value<Unit> {
                driver.execute(null, "CREATE TABLE half (name TEXT)", 0)
                driver.execute(null, "DELETE FROM item", 0)
                error("migration failed")
            }
        }
}
