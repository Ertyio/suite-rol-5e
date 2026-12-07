// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/**
 * Spec 010 NFR-002: a campaign made with `1.sqm`-`7.sqm` keeps every row in `8.sqm` and gets empty relation tables.
 * A file `N.sqm` takes a database from `user_version` N to N + 1, so such a campaign has `user_version` 8.
 */
class Migration8Test {
    private val folder: Path = Files.createTempDirectory("suite-migration8-test")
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

    private val documentInsert = "INSERT INTO relation_document(id, relation_key, source_id, target_id) VALUES"

    private val linkInsert =
        "INSERT INTO link(id, kind, source_type, source_id, target_type, target_id, created_at, attitude, note) "

    private fun createOldDatabase(into: Path = folder) {
        Files.createDirectories(into)
        JdbcSqliteDriver("jdbc:sqlite:${into.resolve("campaign.db")}").use { driver ->
            (1..7).forEach { version -> statementsOf("$version.sqm").forEach { sql(driver, it) } }
            sql(
                driver,
                "INSERT INTO npc(id, name, name_key, description, secret, created_at, updated_at) " +
                    "VALUES ('n1', 'Elira', 'elira', 'Innkeeper', 'Spy', 10, 11)",
            )
            sql(
                driver,
                "INSERT INTO npc(id, name, name_key, created_at, updated_at) VALUES ('n2', 'Varo', 'varo', 12, 13)",
            )
            sql(
                driver,
                "INSERT INTO location(id, name, name_key, parent_id, secret, created_at, updated_at) " +
                    "VALUES ('l1', 'Port', 'port', NULL, 'Tunnel', 1, 2)",
            )
            sql(
                driver,
                "INSERT INTO organization(id, name, name_key, description, secret, created_at, updated_at) " +
                    "VALUES ('o1', 'Guild', 'guild', 'Thieves', 'Led by n1', 7, 8)",
            )
            sql(driver, linkInsert + "VALUES ('k1', 'FREQUENTS', 'NPC', 'n1', 'LOCATION', 'l1', 100, NULL, NULL)")
            sql(driver, linkInsert + "VALUES ('k2', 'MEMBER_OF', 'NPC', 'n1', 'ORGANIZATION', 'o1', 101, NULL, NULL)")
            sql(
                driver,
                "INSERT INTO link(id, kind, source_type, source_id, target_type, target_id, created_at, label, " +
                    "label_key, inverse_label, inverse_label_key, validity, draft, highlighted, updated_at) VALUES " +
                    "('f1', 'FREE_RELATION', 'NPC', 'n1', 'NPC', 'n2', 300, 'Hermana de', 'hermana de', " +
                    "'Hermano de', 'hermano de', 'PAST', 0, 1, 301)",
            )
            sql(
                driver,
                "INSERT INTO link_category(link_id, category, category_key) VALUES ('f1', 'Parentesco', 'parentesco')",
            )
            sql(driver, "PRAGMA user_version = 8")
        }
    }

    @Test
    fun `migrates a database made with the first seven migrations keeping every row and adding empty tables`() {
        createOldDatabase()
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(listOf(SqliteDatabases.campaignSchema.version), it.longs("PRAGMA user_version"))
            assertEquals(
                listOf("Elira|Varo"),
                listOf(it.strings("SELECT name FROM npc ORDER BY name").joinToString("|")),
            )
            assertEquals(
                listOf("FREE_RELATION", "FREQUENTS", "MEMBER_OF"),
                it.strings("SELECT kind FROM link ORDER BY kind"),
            )
            assertEquals(
                listOf("Hermana de|Hermano de|PAST|1|301"),
                it.strings(
                    "SELECT label||'|'||inverse_label||'|'||validity||'|'||highlighted||'|'||updated_at " +
                        "FROM link WHERE id = 'f1'",
                ),
            )
            assertEquals(listOf("f1|parentesco"), it.strings("SELECT link_id||'|'||category_key FROM link_category"))
            assertEquals(listOf(0L), it.longs("SELECT count(*) FROM relation_document"))
            assertEquals(listOf(0L), it.longs("SELECT count(*) FROM relation_search"))
            assertEquals(
                listOf("relation_document_source_id", "relation_document_target_id"),
                it.strings(
                    "SELECT name FROM sqlite_master WHERE type = 'index' AND name LIKE 'relation_document_%' " +
                        "ORDER BY name",
                ),
            )
        }
    }

    @Test
    fun `a relation document is unique by key and its search row is found by the rowid`() {
        createOldDatabase()
        SqliteDatabases.open(folder, "campaign.db").use {
            sql(
                it,
                "INSERT INTO relation_search(rowid, source_reading, target_reading, source_name, target_name) " +
                    "VALUES (5, 'hermana de', 'hermano de', 'Elira', 'Varo')",
            )
            val rowid = 5L
            sql(
                it,
                "$documentInsert ($rowid, 'f1', 'n1', 'n2')",
            )
            assertFailsWith<Exception> {
                sql(
                    it,
                    "$documentInsert (999, 'f1', 'n1', 'n2')",
                )
            }
            val found = it.longs("SELECT rowid FROM relation_search WHERE relation_search MATCH 'hermano'")
            assertEquals(listOf(rowid), found)
            assertEquals(
                listOf("f1"),
                it.strings("SELECT relation_key FROM relation_document WHERE id = ${found.single()}"),
            )
        }
    }

    @Test
    fun `the connection tells the version a campaign was migrated from, once`() {
        val root = Files.createTempDirectory("suite-migration8-campaigns")
        val databases = CampaignDatabases(root)
        try {
            val migrated = CampaignId.generate()
            createOldDatabase(databases.folderOf(migrated))
            assertEquals(8L, databases.withCampaign(migrated) { it.migratedFrom })
            databases.close()
            assertNull(databases.withCampaign(migrated) { it.migratedFrom })
            val created = CampaignId.generate()
            SqliteCampaignStorage(databases).create(created)
            assertNull(databases.withCampaign(created) { it.migratedFrom })
        } finally {
            databases.close()
        }
    }
}
