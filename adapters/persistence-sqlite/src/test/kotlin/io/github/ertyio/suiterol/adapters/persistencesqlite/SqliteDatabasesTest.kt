// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SqliteDatabasesTest {
    private val folder: Path = Files.createTempDirectory("suite-sqlite-test").resolve("campaign")

    private fun SqlDriver.longs(sql: String): List<Long> =
        executeQuery(
            null,
            sql,
            { c ->
                val out = mutableListOf<Long>()
                while (c.next().value) out += c.getLong(0)!!
                QueryResult.Value(out)
            },
            0,
        ).value

    private fun SqlDriver.strings(sql: String): List<String> =
        executeQuery(
            null,
            sql,
            { c ->
                val out = mutableListOf<String>()
                while (c.next().value) out += c.getString(0)!!
                QueryResult.Value(out)
            },
            0,
        ).value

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
}
