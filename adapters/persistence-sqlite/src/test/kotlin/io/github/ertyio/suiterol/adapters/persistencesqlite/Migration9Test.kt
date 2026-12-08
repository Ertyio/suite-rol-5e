// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Spec 012 NFR-002: a campaign made with `1.sqm`-`8.sqm` keeps every NPC and PC in `9.sqm` (no portrait) and gets an
 * empty `image` table. A file `N.sqm` takes a database from `user_version` N to N + 1, so such a campaign has
 * `user_version` 9.
 */
class Migration9Test {
    private val folder: Path = Files.createTempDirectory("suite-migration9-test")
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

    private fun createVersion8Database() {
        JdbcSqliteDriver("jdbc:sqlite:${folder.resolve("campaign.db")}").use { driver ->
            (1..8).forEach { version -> statementsOf("$version.sqm").forEach { sql(driver, it) } }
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
                "INSERT INTO player_character(id, name, name_key, player, bonds, created_at, updated_at) " +
                    "VALUES ('p1', 'Thorin', 'thorin', 'Ana', 'Oath', 5, 6)",
            )
            sql(driver, "PRAGMA user_version = 9")
        }
    }

    @Test
    fun `migrates a database made with the first eight migrations keeping every NPC and PC without a portrait`() {
        createVersion8Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(listOf(SqliteDatabases.campaignSchema.version), it.longs("PRAGMA user_version"))
            assertEquals(
                listOf("Elira|Varo"),
                listOf(it.strings("SELECT name FROM npc ORDER BY name").joinToString("|")),
            )
            assertEquals(
                listOf("Innkeeper|Spy"),
                it.strings("SELECT description||'|'||secret FROM npc WHERE id = 'n1'"),
            )
            assertEquals(listOf("Thorin|Oath"), it.strings("SELECT name||'|'||bonds FROM player_character"))
            assertEquals(
                listOf(0L, 0L),
                it.longs(
                    "SELECT count(portrait_image_id) FROM npc " +
                        "UNION ALL SELECT count(portrait_image_id) FROM player_character",
                ),
            )
            assertEquals(listOf(0L), it.longs("SELECT count(*) FROM image"))
            assertEquals(
                listOf("image_uploaded_at", "npc_portrait_image_id", "player_character_portrait_image_id"),
                it.strings(
                    "SELECT name FROM sqlite_master WHERE type = 'index' AND name LIKE '%image%' " +
                        "AND name NOT LIKE 'sqlite_%' ORDER BY name",
                ),
            )
        }
    }

    @Test
    fun `an image is unique by its content hash`() {
        createVersion8Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            val insert = "INSERT INTO image(id, name, format, size_bytes, content_hash, uploaded_at) VALUES "
            sql(it, "$insert('i1', 'A', 'PNG', 10, 'abc', 1)")
            assertFailsWith<Exception> { sql(it, "$insert('i2', 'B', 'PNG', 10, 'abc', 2)") }
            sql(it, "UPDATE npc SET portrait_image_id = 'i1' WHERE id = 'n1'")
            assertEquals(listOf("n1"), it.strings("SELECT id FROM npc WHERE portrait_image_id = 'i1'"))
        }
    }
}
