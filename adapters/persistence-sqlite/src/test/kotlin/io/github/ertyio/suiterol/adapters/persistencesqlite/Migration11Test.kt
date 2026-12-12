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
 * Spec 016 NFR-002: a campaign made with `1.sqm`-`10.sqm` keeps every row in `11.sqm`, gets empty object tables, links
 * without quantity or unit and the unique pair of "Tiene" and "Está en". Such a campaign has `user_version` 11.
 */
class Migration11Test {
    private val folder: Path = Files.createTempDirectory("suite-migration11-test")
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
        "INSERT INTO link(id, kind, source_type, source_id, target_type, target_id, created_at) VALUES "

    private fun createVersion10Database() {
        JdbcSqliteDriver("jdbc:sqlite:${folder.resolve("campaign.db")}").use { driver ->
            (1..10).forEach { version -> statementsOf("$version.sqm").forEach { sql(driver, it) } }
            sql(
                driver,
                "INSERT INTO npc(id, name, name_key, description, secret, created_at, updated_at) " +
                    "VALUES ('n1', 'Elira', 'elira', 'Innkeeper', 'Spy', 10, 11)",
            )
            sql(
                driver,
                "INSERT INTO world_concept(id, name, name_key, created_at, updated_at) " +
                    "VALUES ('w1', 'Élfico', 'elfico', 1, 2)",
            )
            sql(driver, "INSERT INTO world_concept_type(concept_id, type, type_key) VALUES ('w1', 'Idioma', 'idioma')")
            sql(driver, linkInsert + "('k1', 'MENTION', 'NPC', 'n1', 'WORLD_CONCEPT', 'w1', 100)")
            sql(driver, "PRAGMA user_version = 11")
        }
    }

    @Test
    fun `migrates a database made with the first ten migrations keeping every row`() {
        createVersion10Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(listOf(SqliteDatabases.campaignSchema.version), it.longs("PRAGMA user_version"))
            assertEquals(
                listOf("Elira|Innkeeper|Spy"),
                it.strings("SELECT name||'|'||description||'|'||secret FROM npc"),
            )
            assertEquals(
                listOf("Élfico|Idioma"),
                it.strings(
                    "SELECT c.name||'|'||t.type FROM world_concept c JOIN world_concept_type t ON t.concept_id = c.id",
                ),
            )
            assertEquals(listOf("MENTION"), it.strings("SELECT kind FROM link"))
            assertEquals(listOf(1L), it.longs("SELECT count(*) FROM link WHERE quantity IS NULL AND unit IS NULL"))
            assertEquals(listOf(0L), it.longs("SELECT count(*) FROM item"))
            assertEquals(listOf(0L), it.longs("SELECT count(*) FROM item_type"))
        }
    }

    @Test
    fun `an object keeps its types and rejects a repeated one`() {
        createVersion10Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            sql(
                it,
                "INSERT INTO item(id, name, name_key, created_at, updated_at) VALUES ('i1', 'Aguja', 'aguja', 1, 2)",
            )
            sql(it, "INSERT INTO item_type(item_id, type, type_key) VALUES ('i1', 'Reliquia', 'reliquia')")
            assertFailsWith<Exception> {
                sql(it, "INSERT INTO item_type(item_id, type, type_key) VALUES ('i1', 'RELIQUIA', 'reliquia')")
            }
            assertEquals(listOf("Reliquia"), it.strings("SELECT type FROM item_type"))
        }
    }

    @Test
    fun `a link keeps its quantity as the text it was given`() {
        createVersion10Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            for ((index, quantity) in listOf("2.50", "0.000001", "123456789012.5").withIndex()) {
                sql(it, linkInsert + "('h$index', 'HOLDS', 'NPC', 'n$index', 'ITEM', 'i1', 1)")
                sql(it, "UPDATE link SET quantity = '$quantity', unit = 'kg' WHERE id = 'h$index'")
            }
            assertEquals(
                listOf("2.50|kg", "0.000001|kg", "123456789012.5|kg"),
                it.strings("SELECT quantity||'|'||unit FROM link WHERE kind = 'HOLDS' ORDER BY id"),
            )
        }
    }

    @Test
    fun `a pair has at most one Tiene and one Esta en link and other kinds are not affected`() {
        createVersion10Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            sql(it, linkInsert + "('h1', 'HOLDS', 'NPC', 'n1', 'ITEM', 'i1', 1)")
            assertFailsWith<Exception> { sql(it, linkInsert + "('h2', 'HOLDS', 'NPC', 'n1', 'ITEM', 'i1', 2)") }
            sql(it, linkInsert + "('l1', 'LOCATED_IN', 'ITEM', 'i1', 'LOCATION', 'p1', 3)")
            assertFailsWith<Exception> {
                sql(
                    it,
                    linkInsert + "('l2', 'LOCATED_IN', 'ITEM', 'i1', 'LOCATION', 'p1', 4)",
                )
            }
            sql(it, linkInsert + "('f1', 'FREE_RELATION', 'NPC', 'n1', 'ITEM', 'i1', 5)")
            sql(it, linkInsert + "('f2', 'FREE_RELATION', 'NPC', 'n1', 'ITEM', 'i1', 6)")
            assertEquals(
                listOf(4L),
                it.longs("SELECT count(*) FROM link WHERE source_id IN ('n1', 'i1') AND kind <> 'MENTION'"),
            )
        }
    }
}
