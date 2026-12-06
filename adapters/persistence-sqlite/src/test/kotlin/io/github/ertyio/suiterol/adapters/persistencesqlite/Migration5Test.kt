// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** NFR-003: a campaign made with `1.sqm`-`4.sqm` (spec 006) keeps every row in `5.sqm` (spec 007). */
class Migration5Test {
    private val folder: Path = Files.createTempDirectory("suite-migration5-test")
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

    private val linkInsert =
        "INSERT INTO link(id, kind, source_type, source_id, target_type, target_id, created_at, attitude, note) "

    private fun createVersion4Database() {
        JdbcSqliteDriver("jdbc:sqlite:${folder.resolve("campaign.db")}").use { driver ->
            listOf("1.sqm", "2.sqm", "3.sqm", "4.sqm").forEach { file ->
                statementsOf(file).forEach { sql(driver, it) }
            }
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
                "INSERT INTO info_item(id, title, text, draft, rumor, created_at, updated_at) " +
                    "VALUES ('i1', 'Clue', 'The key is hidden', 1, 1, 9, 12)",
            )
            sql(driver, linkInsert + "VALUES ('k1', 'FREQUENTS', 'NPC', 'n1', 'LOCATION', 'l1', 100, NULL, NULL)")
            sql(driver, linkInsert + "VALUES ('k2', 'MEMBER_OF', 'NPC', 'n1', 'ORGANIZATION', 'o1', 101, NULL, NULL)")
            sql(
                driver,
                linkInsert + "VALUES ('k3', 'OPERATES_IN', 'ORGANIZATION', 'o1', 'LOCATION', 'l1', 102, NULL, NULL)",
            )
            sql(
                driver,
                linkInsert + "VALUES ('k4', 'ATTITUDE_TOWARDS', 'NPC', 'n1', 'PC', 'p1', 103, 'ALLY', 'A favour')",
            )
            sql(driver, linkInsert + "VALUES ('k5', 'ABOUT', 'INFORMATION', 'i1', 'NPC', 'n1', 104, NULL, NULL)")
            sql(driver, "INSERT INTO link_highlight(link_id, holder_id, created_at) VALUES ('k4', 'p1', 105)")
            sql(driver, "PRAGMA user_version = 5")
        }
    }

    @Test
    fun `migrates a version 4 database keeping every entity type and every link kind`() {
        createVersion4Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(listOf(SqliteDatabases.campaignSchema.version), it.longs("PRAGMA user_version"))
            assertEquals(
                listOf("Elira|Innkeeper|Spy"),
                it.strings("SELECT name||'|'||description||'|'||secret FROM npc"),
            )
            assertEquals(listOf("Port|Tunnel"), it.strings("SELECT name || '|' || secret FROM location"))
            assertEquals(listOf("Thorin|Oath"), it.strings("SELECT name || '|' || bonds FROM player_character"))
            assertEquals(listOf("Guild|Led by n1"), it.strings("SELECT name || '|' || secret FROM organization"))
            assertEquals(
                listOf("Clue|The key is hidden|1|1|12"),
                it.strings("SELECT title||'|'||text||'|'||draft||'|'||rumor||'|'||updated_at FROM info_item"),
            )
            assertEquals(
                listOf("ABOUT", "ATTITUDE_TOWARDS", "FREQUENTS", "MEMBER_OF", "OPERATES_IN"),
                it.strings("SELECT kind FROM link ORDER BY kind"),
            )
            assertEquals(
                listOf("ALLY|A favour"),
                it.strings("SELECT attitude || '|' || note FROM link WHERE id = 'k4'"),
            )
            assertEquals(
                listOf("k4:p1:105"),
                it.strings("SELECT link_id || ':' || holder_id || ':' || created_at FROM link_highlight"),
            )
            assertEquals(listOf(5L), it.longs("SELECT count(*) FROM link WHERE field IS NULL"))
        }
    }

    @Test
    fun `a MENTION link is unique per source, field and target and other links are not affected`() {
        createVersion4Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            val index = it.strings("SELECT sql FROM sqlite_master WHERE name = 'link_mention_unique'")
            assertEquals(true, index.single().startsWith("CREATE UNIQUE INDEX"))
            val link = "INSERT INTO link(id, kind, source_type, source_id, target_type, target_id, created_at, field) "
            sql(it, link + "VALUES ('m1', 'MENTION', 'NPC', 'n1', 'LOCATION', 'l1', 1, 'description')")
            assertFailsWith<Exception> {
                sql(it, link + "VALUES ('m2', 'MENTION', 'NPC', 'n1', 'LOCATION', 'l1', 2, 'description')")
            }
            sql(it, link + "VALUES ('m3', 'MENTION', 'NPC', 'n1', 'LOCATION', 'l1', 3, 'secret')")
            sql(it, link + "VALUES ('m4', 'MENTION', 'NPC', 'n1', 'ORGANIZATION', 'o1', 4, 'description')")
            assertEquals(listOf(1L), it.longs("SELECT count(*) FROM link WHERE kind = 'FREQUENTS'"))
        }
    }
}
