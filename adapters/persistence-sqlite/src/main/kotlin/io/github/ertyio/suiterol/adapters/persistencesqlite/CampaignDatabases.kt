// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.io.path.exists

/** The open campaign database handed to [CampaignDatabases.withCampaign]. */
class CampaignConnection internal constructor(
    /** Typed access (queries of later tasks). */
    val database: SuiteDatabase,
    /** Raw access to the same connection. */
    val driver: SqlDriver,
    /**
     * The version the database had before this opening migrated it, or null when nothing was migrated (a new
     * database, or one already up to date). `apps/api` reads it once to rebuild what a migration only prepared.
     */
    val migratedFrom: Long? = null,
)

/**
 * Campaign databases under `<dataFolder>/campaigns/<campaignId>/campaign.db` (ADR-0010).
 *
 * One campaign database is open at a time: using another one closes the previous. One lock
 * serializes every campaign-scoped call (single local user, spec 004 section 8).
 */
class CampaignDatabases(
    private val dataFolder: Path,
    private val schema: SqlSchema<QueryResult.Value<Unit>> = SqliteDatabases.campaignSchema,
) {
    private val lock = ReentrantLock()
    private var openId: CampaignId? = null
    private var openConnection: CampaignConnection? = null

    /** The campaign whose database is open, if any. */
    val currentCampaign: CampaignId? get() = lock.withLock { openId }

    /** Folder of a campaign. */
    fun folderOf(id: CampaignId): Path = dataFolder.resolve("campaigns").resolve(id.toString())

    /**
     * Runs [block] with the database of [id] (opening it, and closing the previous one, if needed)
     * while holding the lock. Throws [NewerSchemaVersion] (F6) or [IllegalStateException] when the
     * campaign has no database or another campaign is already in use by the calling thread.
     */
    fun <T> withCampaign(
        id: CampaignId,
        block: (CampaignConnection) -> T,
    ): T =
        lock.withLock {
            check(lock.holdCount == 1 || openId == id) { "A different campaign is already in use by this call" }
            block(connectionOf(id))
        }

    /** Creates the folder and a database at the current schema version, then closes it. */
    fun create(id: CampaignId) =
        lock.withLock {
            closeCurrent()
            SqliteDatabases.open(folderOf(id), FILE_NAME, schema).close()
        }

    /** Makes the database of [id] the open one, migrating it. Throws [NewerSchemaVersion] untouched. */
    fun open(id: CampaignId) =
        lock.withLock {
            connectionOf(id)
            Unit
        }

    /** Closes the database if it is [id]'s and deletes the folder of the campaign. */
    fun delete(id: CampaignId) =
        lock.withLock {
            if (openId == id) closeCurrent()
            val folder = folderOf(id)
            if (folder.exists()) {
                Files.walk(folder).use { paths ->
                    paths.sorted(Comparator.reverseOrder()).forEach { Files.delete(it) }
                }
            }
        }

    /** Closes the open database, if any. */
    fun close() = lock.withLock { closeCurrent() }

    private fun connectionOf(id: CampaignId): CampaignConnection {
        val current = openConnection
        if (current != null && openId == id) return current
        check(folderOf(id).resolve(FILE_NAME).exists()) { "Campaign $id has no database" }
        closeCurrent()
        val opened = SqliteDatabases.openMigrating(folderOf(id), FILE_NAME, schema)
        val connection = CampaignConnection(SuiteDatabase(opened.driver), opened.driver, opened.migratedFrom)
        openId = id
        openConnection = connection
        return connection
    }

    private fun closeCurrent() {
        openConnection?.driver?.close()
        openConnection = null
        openId = null
    }

    companion object {
        /** File name of a campaign database. */
        const val FILE_NAME = "campaign.db"
    }
}
