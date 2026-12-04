// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema

internal fun SqlDriver.strings(sql: String): List<String> =
    executeQuery(
        null,
        sql,
        { c ->
            val out = mutableListOf<String>()
            while (c.next().value) out += c.getString(0)!!
            QueryResult.Value(out)
        },
        0,
    ).value

internal fun SqlDriver.longs(sql: String): List<Long> =
    executeQuery(
        null,
        sql,
        { c ->
            val out = mutableListOf<Long>()
            while (c.next().value) out += c.getLong(0)!!
            QueryResult.Value(out)
        },
        0,
    ).value

/** A fake schema: version 1 creates `item(name)`; version 2 adds `item.note` through a migration. */
internal fun fakeSchema(version: Long): SqlSchema<QueryResult.Value<Unit>> =
    object : SqlSchema<QueryResult.Value<Unit>> {
        override val version: Long = version

        override fun create(driver: SqlDriver): QueryResult.Value<Unit> {
            driver.execute(null, "CREATE TABLE item (name TEXT NOT NULL)", 0)
            if (version >= 2) driver.execute(null, "ALTER TABLE item ADD COLUMN note TEXT", 0)
            return QueryResult.Unit
        }

        override fun migrate(
            driver: SqlDriver,
            oldVersion: Long,
            newVersion: Long,
            vararg callbacks: AfterVersion,
        ): QueryResult.Value<Unit> {
            if (oldVersion < 2 && newVersion >= 2) driver.execute(null, "ALTER TABLE item ADD COLUMN note TEXT", 0)
            return QueryResult.Unit
        }
    }
