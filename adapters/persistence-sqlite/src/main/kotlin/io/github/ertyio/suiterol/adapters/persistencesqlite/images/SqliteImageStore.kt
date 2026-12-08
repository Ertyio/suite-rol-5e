// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.images

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** A row of the `image` table; [format] is the name of the format (`PNG`, `JPEG` or `WEBP`). */
data class StoredImage(
    val id: Uuid,
    val name: String,
    val format: String,
    val sizeBytes: Long,
    val contentHash: String,
    val uploadedAt: Instant,
)

/**
 * The `image` table of a campaign database (plan 012 section 3). It speaks in [StoredImage] and not in the types of
 * `features/images`, which the composition root maps to its `ImageRepository` port. Writes join the transaction
 * opened by the use case; instants are epoch millis.
 */
class SqliteImageStore(
    database: SuiteDatabase,
) {
    private val queries = database.imageQueries

    fun insert(image: StoredImage) {
        queries.insertImage(
            image.id.toString(),
            image.name,
            image.format,
            image.sizeBytes,
            image.contentHash,
            image.uploadedAt.toEpochMilliseconds(),
        )
    }

    fun find(id: Uuid): StoredImage? = queries.selectById(id.toString(), ::row).executeAsOneOrNull()

    fun findByHash(hash: String): StoredImage? = queries.selectByHash(hash, ::row).executeAsOneOrNull()

    /** Every image, the most recently uploaded first (ties by insertion order, newest first). */
    fun all(): List<StoredImage> = queries.selectAll(::row).executeAsList()

    fun rename(
        id: Uuid,
        name: String,
    ) {
        queries.renameImage(name, id.toString())
    }

    fun delete(id: Uuid) {
        queries.deleteImage(id.toString())
    }
}

@Suppress("LongParameterList")
private fun row(
    id: String,
    name: String,
    format: String,
    sizeBytes: Long,
    contentHash: String,
    uploadedAt: Long,
) = StoredImage(Uuid.parse(id), name, format, sizeBytes, contentHash, Instant.fromEpochMilliseconds(uploadedAt))
