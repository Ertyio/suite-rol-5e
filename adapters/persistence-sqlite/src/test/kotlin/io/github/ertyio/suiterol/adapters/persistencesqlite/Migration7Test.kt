// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** NFR-003: a campaign made with `1.sqm`-`6.sqm` (spec 008) keeps every row in `7.sqm` (spec 009). */
class Migration7Test {
    private val folder: Path = Files.createTempDirectory("suite-migration7-test")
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

    private fun createVersion6Database() {
        JdbcSqliteDriver("jdbc:sqlite:${folder.resolve("campaign.db")}").use { driver ->
            listOf("1.sqm", "2.sqm", "3.sqm", "4.sqm", "5.sqm", "6.sqm").forEach { file ->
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
            sql(
                driver,
                "INSERT INTO character_class(id, name, name_key, created_at, updated_at) " +
                    "VALUES ('c1', 'Rogue', 'rogue', 3, 4)",
            )
            sql(driver, "INSERT INTO pc_role(pc_id, role, role_key) VALUES ('p1', 'Thief', 'thief')")
            sql(
                driver,
                "INSERT INTO common_knowledge_block(source_id, source_type, text, updated_at) " +
                    "VALUES ('o1', 'ORGANIZATION', 'Known to all', 20)",
            )
            sql(
                driver,
                "INSERT INTO common_knowledge_copy(pc_id, source_id, source_type, source_name, text, copied_at) " +
                    "VALUES ('p1', 'o1', 'ORGANIZATION', 'Guild', 'Known to all', 21)",
            )
            insertLinks(driver)
            sql(driver, "PRAGMA user_version = 7")
        }
    }

    private fun insertLinks(driver: SqlDriver) {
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
        sql(driver, linkInsert + "VALUES ('k7', 'HAS_CLASS', 'PC', 'p1', 'CHARACTER_CLASS', 'c1', 107, NULL, NULL)")
        sql(driver, "INSERT INTO link_highlight(link_id, holder_id, created_at) VALUES ('k4', 'p1', 105)")
    }

    @Test
    fun `migrates a version 6 database keeping every entity type and every link kind`() {
        createVersion6Database()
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
            assertEquals(listOf("Rogue|4"), it.strings("SELECT name || '|' || updated_at FROM character_class"))
            assertEquals(listOf("p1|Thief"), it.strings("SELECT pc_id || '|' || role FROM pc_role"))
            assertEquals(
                listOf("o1|Known to all|20"),
                it.strings("SELECT source_id||'|'||text||'|'||updated_at FROM common_knowledge_block"),
            )
            assertEquals(
                listOf("p1|o1|Guild|21"),
                it.strings("SELECT pc_id||'|'||source_id||'|'||source_name||'|'||copied_at FROM common_knowledge_copy"),
            )
            assertEquals(
                listOf("ABOUT", "ATTITUDE_TOWARDS", "FREQUENTS", "HAS_CLASS", "MEMBER_OF", "MENTION", "OPERATES_IN"),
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
    fun `the new link columns are null on the existing links and the new table starts empty`() {
        createVersion6Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(
                listOf(0L),
                it.longs(
                    "SELECT count(*) FROM link WHERE label IS NOT NULL OR label_key IS NOT NULL OR " +
                        "inverse_label IS NOT NULL OR inverse_label_key IS NOT NULL OR validity IS NOT NULL OR " +
                        "draft IS NOT NULL OR description IS NOT NULL OR highlighted IS NOT NULL OR " +
                        "updated_at IS NOT NULL",
                ),
            )
            assertEquals(listOf(0L), it.longs("SELECT count(*) FROM link_category"))
            assertEquals(
                listOf("link_category_category_key", "link_free_relation_unique"),
                it.strings(
                    "SELECT name FROM sqlite_master WHERE type = 'index' AND name IN " +
                        "('link_category_category_key', 'link_free_relation_unique') ORDER BY name",
                ),
            )
        }
    }

    @Test
    fun `a free relation can be stored with categories and is unique by ends and label key`() {
        createVersion6Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            val insert =
                "INSERT INTO link(id, kind, source_type, source_id, target_type, target_id, created_at, label, " +
                    "label_key, validity, draft, highlighted, updated_at) VALUES "
            sql(
                it,
                insert + "('f1', 'FREE_RELATION', 'NPC', 'n1', 'PC', 'p1', 300, 'Rival', 'rival', 'PAST', 0, 1, 301)",
            )
            sql(
                it,
                insert + "('f2', 'FREE_RELATION', 'PC', 'p1', 'NPC', 'n1', 300, 'Rival', 'rival', 'PAST', 0, 0, 301)",
            )
            sql(
                it,
                insert + "('f3', 'FREE_RELATION', 'NPC', 'n1', 'PC', 'p1', 300, 'Amigo', 'amigo', 'PAST', 0, 0, 301)",
            )
            assertFailsWith<Exception> {
                sql(
                    it,
                    insert +
                        "('f4', 'FREE_RELATION', 'NPC', 'n1', 'PC', 'p1', 300, 'RIVAL', 'rival', 'PAST', 0, 0, 301)",
                )
            }
            sql(
                it,
                "INSERT INTO link_category(link_id, category, category_key) VALUES ('f1', 'Enemistad', 'enemistad')",
            )
            assertFailsWith<Exception> {
                sql(
                    it,
                    "INSERT INTO link_category(link_id, category, category_key) " +
                        "VALUES ('f1', 'ENEMISTAD', 'enemistad')",
                )
            }
            assertEquals(listOf(3L), it.longs("SELECT count(*) FROM link WHERE kind = 'FREE_RELATION'"))
        }
    }
}
