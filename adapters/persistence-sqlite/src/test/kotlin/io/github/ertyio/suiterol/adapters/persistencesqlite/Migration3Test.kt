// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * NFR-003: a campaign made with the migrations of spec 004 (`1.sqm`, `2.sqm`) keeps its data in `3.sqm`.
 * The starting schema version is fixed at 3, whatever later migrations exist.
 */
class Migration3Test {
    private val folder: Path = Files.createTempDirectory("suite-migration3-test")
    private val migrations: Path = Path.of("src/main/sqldelight/migrations")

    private fun sql(
        driver: app.cash.sqldelight.db.SqlDriver,
        statement: String,
    ) {
        driver.execute(null, statement, 0)
    }

    private fun statementsOf(file: String): List<String> =
        Files
            .readString(migrations.resolve(file))
            .split(";")
            .map {
                it
                    .lines()
                    .filterNot { line -> line.trim().startsWith("--") }
                    .joinToString("\n")
                    .trim()
            }.filter { it.isNotEmpty() }

    private fun createVersion2Database() {
        JdbcSqliteDriver("jdbc:sqlite:${folder.resolve("campaign.db")}").use { driver ->
            listOf("1.sqm", "2.sqm").forEach { file -> statementsOf(file).forEach { sql(driver, it) } }
            sql(
                driver,
                "INSERT INTO npc(id, name, name_key, description, created_at, updated_at) " +
                    "VALUES ('n1', 'Elira', 'elira', 'Innkeeper', 10, 11), ('n2', 'Brun', 'brun', NULL, 12, 13)",
            )
            sql(driver, "INSERT INTO npc_role(npc_id, role, role_key) VALUES ('n1', 'Tavernera', 'tavernera')")
            sql(
                driver,
                "INSERT INTO location(id, name, name_key, parent_id, created_at, updated_at) " +
                    "VALUES ('l1', 'Port', 'port', NULL, 1, 2), ('l2', 'Bay', 'bay', 'l1', 3, 4)",
            )
            sql(
                driver,
                "INSERT INTO link(id, kind, source_type, source_id, target_type, target_id, created_at) " +
                    "VALUES ('k1', 'FREQUENTS', 'NPC', 'n1', 'LOCATION', 'l1', 100), " +
                    "('k2', 'FREQUENTS', 'NPC', 'n2', 'LOCATION', 'l2', 200)",
            )
            sql(driver, "PRAGMA user_version = 3")
        }
    }

    @Test
    fun `migrates a version 2 database keeping NPCs, locations and FREQUENTS links`() {
        createVersion2Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(listOf(SqliteDatabases.campaignSchema.version), it.longs("PRAGMA user_version"))
            assertEquals(listOf("n1", "n2"), it.strings("SELECT id FROM npc ORDER BY id"))
            assertEquals(listOf("Innkeeper"), it.strings("SELECT description FROM npc WHERE id = 'n1'"))
            assertEquals(listOf("Tavernera"), it.strings("SELECT role FROM npc_role"))
            assertEquals(listOf("l1", "l2"), it.strings("SELECT id FROM location ORDER BY id"))
            assertEquals(listOf("l1"), it.strings("SELECT parent_id FROM location WHERE id = 'l2'"))
            assertEquals(
                listOf("k1:n1:l1:100", "k2:n2:l2:200"),
                it.strings(
                    "SELECT id || ':' || source_id || ':' || target_id || ':' || created_at FROM link ORDER BY id",
                ),
            )
            assertEquals(listOf("FREQUENTS", "FREQUENTS"), it.strings("SELECT kind FROM link ORDER BY id"))
        }
    }

    @Test
    fun `recreates link with only the expected columns and adds the new tables`() {
        createVersion2Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            val linkColumns = it.strings("SELECT name FROM pragma_table_info('link')")
            assertEquals(
                listOf(
                    "id",
                    "kind",
                    "source_type",
                    "source_id",
                    "target_type",
                    "target_id",
                    "created_at",
                    "attitude",
                    "note",
                    "field", // added by 5.sqm (spec 007)
                    // added by 7.sqm (spec 009)
                    "label",
                    "label_key",
                    "inverse_label",
                    "inverse_label_key",
                    "validity",
                    "draft",
                    "description",
                    "highlighted",
                    "updated_at",
                    // added by 11.sqm (spec 016)
                    "quantity",
                    "unit",
                ),
                linkColumns,
            )
            val npcColumns = it.strings("SELECT name FROM pragma_table_info('npc')")
            assertTrue(listOf("party_stance", "narrative_status", "secret").all { c -> c in npcColumns })
            assertTrue("secret" in it.strings("SELECT name FROM pragma_table_info('location')"))
            val tables = it.strings("SELECT name FROM sqlite_master WHERE type = 'table'")
            listOf("player_character", "organization", "organization_type", "link_highlight").forEach { t ->
                assertTrue(t in tables, "missing table $t")
            }
        }
    }

    @Test
    fun `keeps the unique FREQUENTS index`() {
        createVersion2Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            val index =
                it.strings("SELECT sql FROM sqlite_master WHERE type = 'index' AND name = 'link_frequents_unique'")
            assertEquals(1, index.size)
            assertTrue(index.single().startsWith("CREATE UNIQUE INDEX"))
            assertFailsWith<Exception> {
                sql(
                    it,
                    "INSERT INTO link(id, kind, source_type, source_id, target_type, target_id, created_at) " +
                        "VALUES ('k3', 'FREQUENTS', 'NPC', 'n1', 'LOCATION', 'l1', 300)",
                )
            }
        }
    }
}
