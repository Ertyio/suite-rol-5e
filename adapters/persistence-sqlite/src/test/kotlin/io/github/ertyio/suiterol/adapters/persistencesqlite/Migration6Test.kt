// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** NFR-003: a campaign made with `1.sqm`-`5.sqm` (spec 007) keeps every row in `6.sqm` (spec 008). */
class Migration6Test {
    private val folder: Path = Files.createTempDirectory("suite-migration6-test")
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

    private fun createVersion5Database() {
        JdbcSqliteDriver("jdbc:sqlite:${folder.resolve("campaign.db")}").use { driver ->
            listOf("1.sqm", "2.sqm", "3.sqm", "4.sqm", "5.sqm").forEach { file ->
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
            sql(
                driver,
                "INSERT INTO link(id, kind, source_type, source_id, target_type, target_id, created_at, field) " +
                    "VALUES ('k6', 'MENTION', 'NPC', 'n1', 'LOCATION', 'l1', 106, 'secret')",
            )
            sql(driver, "INSERT INTO link_highlight(link_id, holder_id, created_at) VALUES ('k4', 'p1', 105)")
            sql(driver, "PRAGMA user_version = 6")
        }
    }

    @Test
    fun `migrates a version 5 database keeping every entity type and every link kind`() {
        createVersion5Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(listOf(SqliteDatabases.campaignSchema.version), it.longs("PRAGMA user_version"))
            assertEquals(listOf(7L), it.longs("PRAGMA user_version"))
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
                listOf("ABOUT", "ATTITUDE_TOWARDS", "FREQUENTS", "MEMBER_OF", "MENTION", "OPERATES_IN"),
                it.strings("SELECT kind FROM link ORDER BY kind"),
            )
            assertEquals(
                listOf("ALLY|A favour"),
                it.strings("SELECT attitude || '|' || note FROM link WHERE id = 'k4'"),
            )
            assertEquals(listOf("secret"), it.strings("SELECT field FROM link WHERE kind = 'MENTION'"))
            assertEquals(
                listOf("k4:p1:105"),
                it.strings("SELECT link_id || ':' || holder_id || ':' || created_at FROM link_highlight"),
            )
        }
    }

    @Test
    fun `the new tables exist and start empty`() {
        createVersion5Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            for (table in listOf("character_class", "pc_role", "common_knowledge_block", "common_knowledge_copy")) {
                assertEquals(listOf(0L), it.longs("SELECT count(*) FROM $table"), table)
            }
            assertEquals(
                listOf(
                    "character_class_name_key",
                    "common_knowledge_copy_source_id",
                    "pc_role_role_key",
                ),
                it.strings(
                    "SELECT name FROM sqlite_master WHERE type = 'index' AND name IN " +
                        "('character_class_name_key', 'pc_role_role_key', 'common_knowledge_copy_source_id') " +
                        "ORDER BY name",
                ),
            )
        }
    }

    @Test
    fun `a PC can frequent a location and a character can have a class, with the new tables in use`() {
        createVersion5Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            val link = linkInsert + "VALUES "
            sql(it, link + "('f1', 'FREQUENTS', 'PC', 'p1', 'LOCATION', 'l1', 200, NULL, NULL)")
            sql(
                it,
                "INSERT INTO character_class(id, name, name_key, created_at, updated_at) " +
                    "VALUES ('c1', 'Rogue', 'rogue', 1, 2)",
            )
            sql(it, link + "('h1', 'HAS_CLASS', 'PC', 'p1', 'CHARACTER_CLASS', 'c1', 201, NULL, NULL)")
            sql(it, link + "('h2', 'HAS_CLASS', 'NPC', 'n1', 'CHARACTER_CLASS', 'c1', 202, NULL, NULL)")
            sql(it, "INSERT INTO pc_role(pc_id, role, role_key) VALUES ('p1', 'Thief', 'thief')")
            assertFailsWith<Exception> {
                sql(
                    it,
                    "INSERT INTO pc_role(pc_id, role, role_key) VALUES ('p1', 'THIEF', 'thief')",
                )
            }
            assertEquals(
                listOf(1L),
                it.longs("SELECT count(*) FROM link WHERE kind = 'FREQUENTS' AND source_type = 'PC'"),
            )
        }
    }
}
