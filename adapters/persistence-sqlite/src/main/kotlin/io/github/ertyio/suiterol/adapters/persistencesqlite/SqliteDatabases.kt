// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.TransacterImpl
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.nio.file.Path

/**
 * A database file was written by a newer version of the app (F6, spec 004 FR-006): it was left
 * untouched. [found] is the file's `PRAGMA user_version`, [supported] the newest version this app knows.
 */
class NewerSchemaVersion(
    val found: Long,
    val supported: Long,
) : RuntimeException("Database schema version $found is newer than the supported version $supported")

/** Opens SQLite database files, creating them and applying pending migrations. */
object SqliteDatabases {
    /** Schema of the campaign database (`1.sqm` and `2.sqm`). */
    val campaignSchema: SqlSchema<QueryResult.Value<Unit>> get() = SuiteDatabase.Schema

    /**
     * Opens (creating it if missing) [fileName] inside [folder], applies the pending migrations of
     * [schema] and records the resulting version in `PRAGMA user_version`.
     *
     * The version is read before anything else: when it is greater than the schema's, throws
     * [NewerSchemaVersion] without creating tables, migrating or writing (F6). Creating or migrating is atomic.
     */
    fun open(
        folder: Path,
        fileName: String,
        schema: SqlSchema<QueryResult.Value<Unit>> = campaignSchema,
    ): SqlDriver {
        Files.createDirectories(folder)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${folder.resolve(fileName)}")
        var ready = false
        try {
            val current = userVersion(driver)
            if (current > schema.version) throw NewerSchemaVersion(current, schema.version)
            if (current != schema.version) upgrade(driver, schema, current)
            ready = true
        } finally {
            if (!ready) driver.close()
        }
        return driver
    }

    /**
     * Creates or migrates the schema and records its version in one transaction: a failure leaves the file as it
     * was, and the whole schema costs one commit instead of one per statement.
     */
    private fun upgrade(
        driver: SqlDriver,
        schema: SqlSchema<QueryResult.Value<Unit>>,
        current: Long,
    ) {
        object : TransacterImpl(driver) {}.transaction {
            if (current == 0L) schema.create(driver) else schema.migrate(driver, current, schema.version)
            driver.execute(null, "PRAGMA user_version = ${schema.version}", 0)
        }
    }

    private fun userVersion(driver: SqlDriver): Long =
        driver
            .executeQuery(
                null,
                "PRAGMA user_version",
                { cursor ->
                    cursor.next()
                    QueryResult.Value(cursor.getLong(0) ?: 0L)
                },
                0,
            ).value
}
