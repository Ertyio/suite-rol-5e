// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import java.nio.file.Path

/**
 * The index database (`index.db`): one row per campaign (ADR-0010).
 *
 * Its schema is written as raw SQL because the adapter build declares a single SQLDelight database
 * (plan 004 section 5 fallback). Changes are new versions in [schema], never edits of version 1.
 */
object IndexDatabase {
    /** File name of the index inside the data folder. */
    const val FILE_NAME = "index.db"

    /** Version 1: the `campaign` table. */
    val schema: SqlSchema<QueryResult.Value<Unit>> =
        object : SqlSchema<QueryResult.Value<Unit>> {
            override val version: Long = 1

            override fun create(driver: SqlDriver): QueryResult.Value<Unit> {
                driver.execute(
                    null,
                    """
                    CREATE TABLE campaign (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        name_key TEXT NOT NULL UNIQUE,
                        description TEXT,
                        created_at INTEGER NOT NULL,
                        last_used_at INTEGER NOT NULL
                    )
                    """.trimIndent(),
                    0,
                )
                return QueryResult.Unit
            }

            override fun migrate(
                driver: SqlDriver,
                oldVersion: Long,
                newVersion: Long,
                vararg callbacks: app.cash.sqldelight.db.AfterVersion,
            ): QueryResult.Value<Unit> = QueryResult.Unit
        }

    /** Opens (creating it if missing) `index.db` inside [dataFolder]. */
    fun open(dataFolder: Path): SqlDriver = SqliteDatabases.open(dataFolder, FILE_NAME, schema)
}
