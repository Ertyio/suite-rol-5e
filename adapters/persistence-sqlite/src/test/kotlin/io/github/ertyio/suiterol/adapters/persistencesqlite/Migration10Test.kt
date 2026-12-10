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
 * Spec 014 NFR-002: a campaign made with `1.sqm`-`9.sqm` keeps every row in `10.sqm`, gets empty concept tables, a
 * class without description and the unique pair of a specialization. Such a campaign has `user_version` 10.
 */
class Migration10Test {
    private val folder: Path = Files.createTempDirectory("suite-migration10-test")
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

    private fun createVersion9Database() {
        JdbcSqliteDriver("jdbc:sqlite:${folder.resolve("campaign.db")}").use { driver ->
            (1..9).forEach { version -> statementsOf("$version.sqm").forEach { sql(driver, it) } }
            sql(
                driver,
                "INSERT INTO npc(id, name, name_key, description, secret, created_at, updated_at) " +
                    "VALUES ('n1', 'Elira', 'elira', 'Innkeeper', 'Spy', 10, 11)",
            )
            sql(
                driver,
                "INSERT INTO organization(id, name, name_key, description, secret, created_at, updated_at) " +
                    "VALUES ('o1', 'Guild', 'guild', 'Thieves', 'Led by n1', 7, 8)",
            )
            sql(
                driver,
                "INSERT INTO character_class(id, name, name_key, created_at, updated_at) " +
                    "VALUES ('c1', 'Herrero', 'herrero', 1, 2)",
            )
            sql(driver, linkInsert + "('k1', 'HAS_CLASS', 'NPC', 'n1', 'CHARACTER_CLASS', 'c1', 100)")
            sql(driver, "PRAGMA user_version = 10")
        }
    }

    @Test
    fun `migrates a database made with the first nine migrations keeping every row`() {
        createVersion9Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            assertEquals(listOf(SqliteDatabases.campaignSchema.version), it.longs("PRAGMA user_version"))
            assertEquals(
                listOf("Elira|Innkeeper|Spy"),
                it.strings("SELECT name||'|'||description||'|'||secret FROM npc"),
            )
            assertEquals(listOf("Guild|Thieves"), it.strings("SELECT name||'|'||description FROM organization"))
            assertEquals(listOf("Herrero"), it.strings("SELECT name FROM character_class"))
            assertEquals(listOf("HAS_CLASS"), it.strings("SELECT kind FROM link"))
            assertEquals(listOf(0L), it.longs("SELECT count(*) FROM world_concept"))
            assertEquals(listOf(0L), it.longs("SELECT count(*) FROM world_concept_type"))
            assertEquals(listOf(0L), it.longs("SELECT count(description) FROM character_class"))
        }
    }

    @Test
    fun `a concept keeps its types and a class its description`() {
        createVersion9Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            sql(
                it,
                "INSERT INTO world_concept(id, name, name_key, created_at, updated_at) " +
                    "VALUES ('w1', 'Élfico', 'elfico', 1, 2)",
            )
            sql(it, "INSERT INTO world_concept_type(concept_id, type, type_key) VALUES ('w1', 'Idioma', 'idioma')")
            assertFailsWith<Exception> {
                sql(it, "INSERT INTO world_concept_type(concept_id, type, type_key) VALUES ('w1', 'IDIOMA', 'idioma')")
            }
            sql(it, "UPDATE character_class SET description = 'Trabaja el metal' WHERE id = 'c1'")
            assertEquals(listOf("Trabaja el metal"), it.strings("SELECT description FROM character_class"))
        }
    }

    @Test
    fun `a pair of classes has at most one specialization link and other kinds are not affected`() {
        createVersion9Database()
        SqliteDatabases.open(folder, "campaign.db").use {
            sql(it, linkInsert + "('s1', 'SPECIALIZES', 'CHARACTER_CLASS', 'c2', 'CHARACTER_CLASS', 'c1', 1)")
            assertFailsWith<Exception> {
                sql(it, linkInsert + "('s2', 'SPECIALIZES', 'CHARACTER_CLASS', 'c2', 'CHARACTER_CLASS', 'c1', 2)")
            }
            sql(it, linkInsert + "('s3', 'SPECIALIZES', 'CHARACTER_CLASS', 'c1', 'CHARACTER_CLASS', 'c2', 3)")
            assertEquals(listOf(2L), it.longs("SELECT count(*) FROM link WHERE kind = 'SPECIALIZES'"))
        }
    }
}
