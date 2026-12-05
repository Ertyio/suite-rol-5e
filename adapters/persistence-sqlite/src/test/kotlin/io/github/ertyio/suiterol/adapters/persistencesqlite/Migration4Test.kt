// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** NFR-003: a campaign made with `1.sqm`-`3.sqm` (spec 005) keeps every row in `4.sqm` (spec 006). */
class Migration4Test {
    private val folder: Path = Files.createTempDirectory("suite-migration4-test")
    private val migrations: Path = Path.of("src/main/sqldelight/migrations")

    private fun sql(
        driver: SqlDriver,
        statement: String,
    ) {
        driver.execute(null, statement, 0)
    }

    private fun statementsOf(file: String): List<String> =
        Files
            .readString(migrations.resolve(file))
            .lines()
            .filterNot { it.trim().startsWith("--") }
            .joinToString("\n")
            .split(";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun createVersion3Database() {
        JdbcSqliteDriver("jdbc:sqlite:${folder.resolve("campaign.db")}").use { driver ->
            listOf("1.sqm", "2.sqm", "3.sqm").forEach { file -> statementsOf(file).forEach { sql(driver, it) } }
            sql(
                driver,
                "INSERT INTO npc(id, name, name_key, description, secret, created_at, updated_at) " +
                    "VALUES ('n1', 'Elira', 'elira', 'Innkeeper', 'Spy', 10, 11)",
            )
            sql(
                driver,
                "INSERT INTO location(id, name, name_key, parent_id, secret, created_at, updated_at) " +
                    "VALUES ('l1', 'Port', 'port', NULL, 'Tunnel', 1, 2)",
            )
            sql(
                driver,
                "INSERT INTO player_character(id, name, name_key, player, bonds, created_at, updated_at) " +
                    "VALUES ('p1', 'Thorin', 'thorin', 'Ana', 'Oath', 5, 6)",
            )
            sql(
                driver,
                "INSERT INTO organization(id, name, name_key, description, secret, created_at, updated_at) " +
                    "VALUES ('o1', 'Guild', 'guild', 'Thieves', 'Led by n1', 7, 8)",
            )
            sql(
                driver,
                "INSERT INTO organization_type(organization_id, type, type_key) VALUES ('o1', 'Guild', 'guild')",
            )
            val link =
                "INSERT INTO link(id, kind, source_type, source_id, target_type, target_id, created_at, " +
                    "attitude, note) "
            sql(driver, link + "VALUES ('k1', 'FREQUENTS', 'NPC', 'n1', 'LOCATION', 'l1', 100, NULL, NULL)")
            sql(driver, link + "VALUES ('k2', 'MEMBER_OF', 'NPC', 'n1', 'ORGANIZATION', 'o1', 101, NULL, NULL)")
            sql(driver, link + "VALUES ('k3', 'OPERATES_IN', 'ORGANIZATION', 'o1', 'LOCATION', 'l1', 102, NULL, NULL)")
            sql(
                driver,
                link + "VALUES ('k4', 'ATTITUDE_TOWARDS', 'NPC', 'n1', 'PC', 'p1', 103, 'ALLY', 'Owes a favour')",
            )
            sql(driver, "INSERT INTO link_highlight(link_id, holder_id, created_at) VALUES ('k4', 'p1', 104)")
            sql(driver, "PRAGMA user_version = 4")
        }
    }

    @Test
    fun `migrates a version 3 database keeping every entity and every link kind`() {
        createVersion3Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(listOf(SqliteDatabases.campaignSchema.version), it.longs("PRAGMA user_version"))
            assertEquals(
                listOf("Elira|Innkeeper|Spy"),
                it.strings("SELECT name || '|' || description || '|' || secret FROM npc"),
            )
            assertEquals(listOf("Port|Tunnel"), it.strings("SELECT name || '|' || secret FROM location"))
            assertEquals(
                listOf("Thorin|Ana|Oath"),
                it.strings("SELECT name || '|' || player || '|' || bonds FROM player_character"),
            )
            assertEquals(
                listOf("Guild|Thieves|Led by n1"),
                it.strings("SELECT name || '|' || description || '|' || secret FROM organization"),
            )
            assertEquals(listOf("Guild"), it.strings("SELECT type FROM organization_type"))
            assertEquals(
                listOf("ATTITUDE_TOWARDS", "FREQUENTS", "MEMBER_OF", "OPERATES_IN"),
                it.strings("SELECT kind FROM link ORDER BY kind"),
            )
            assertEquals(
                listOf("ALLY|Owes a favour"),
                it.strings("SELECT attitude || '|' || note FROM link WHERE id = 'k4'"),
            )
            assertEquals(
                listOf("k4:p1:104"),
                it.strings("SELECT link_id || ':' || holder_id || ':' || created_at FROM link_highlight"),
            )
        }
    }

    @Test
    fun `adds the information table and its index`() {
        createVersion3Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(
                listOf("id", "title", "text", "draft", "rumor", "created_at", "updated_at"),
                it.strings("SELECT name FROM pragma_table_info('info_item')"),
            )
            assertEquals(
                listOf("info_item_updated_at"),
                it.strings(
                    "SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'info_item' " +
                        "AND name NOT LIKE 'sqlite_%'",
                ),
            )
            sql(it, "INSERT INTO info_item(id, text, created_at, updated_at) VALUES ('i1', 'A clue', 1, 2)")
            assertEquals(listOf("0|0"), it.strings("SELECT draft || '|' || rumor FROM info_item"))
        }
    }

    @Test
    fun `an ABOUT link is unique per source and target and other kinds are not affected`() {
        createVersion3Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            val index = it.strings("SELECT sql FROM sqlite_master WHERE name = 'link_about_unique'")
            assertTrue(index.single().startsWith("CREATE UNIQUE INDEX"))
            val link = "INSERT INTO link(id, kind, source_type, source_id, target_type, target_id, created_at) "
            sql(it, link + "VALUES ('a1', 'ABOUT', 'INFORMATION', 'i1', 'NPC', 'n1', 1)")
            assertFailsWith<Exception> {
                sql(it, link + "VALUES ('a2', 'ABOUT', 'INFORMATION', 'i1', 'NPC', 'n1', 2)")
            }
            sql(it, link + "VALUES ('a3', 'ABOUT', 'INFORMATION', 'i1', 'LOCATION', 'l1', 3)")
        }
    }
}
