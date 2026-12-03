// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.nio.file.Files
import java.nio.file.Path

/** Opens SQLite database files, creating them and applying pending migrations. */
object SqliteDatabases {
    /** Schema of the campaign database (version 1 = `1.sqm`). */
    val campaignSchema: SqlSchema<QueryResult.Value<Unit>> get() = SuiteDatabase.Schema

    /**
     * Opens (creating it if missing) [fileName] inside [folder], applies the pending migrations of
     * [schema] and records the resulting version in `PRAGMA user_version`.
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
            if (current == 0L) {
                schema.create(driver)
            } else if (current < schema.version) {
                schema.migrate(driver, current, schema.version)
            }
            if (current != schema.version) {
                driver.execute(null, "PRAGMA user_version = ${schema.version}", 0)
            }
            ready = true
        } finally {
            if (!ready) driver.close()
        }
        return driver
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
