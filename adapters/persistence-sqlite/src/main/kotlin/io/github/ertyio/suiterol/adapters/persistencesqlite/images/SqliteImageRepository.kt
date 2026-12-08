// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.images

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.features.images.application.ImageRepository
import io.github.ertyio.suiterol.features.images.domain.Image
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * The `image` table of a campaign database (plan 012 section 3). Writes join the transaction opened by the use case;
 * the format is stored by name (`PNG`, `JPEG`, `WEBP`) and instants as epoch millis.
 */
class SqliteImageRepository(
    database: SuiteDatabase,
) : ImageRepository {
    private val queries = database.imageQueries

    override fun insert(image: Image) {
        queries.insertImage(
            image.id.toString(),
            image.name,
            image.format.name,
            image.sizeBytes,
            image.contentHash,
            image.uploadedAt.toEpochMilliseconds(),
        )
    }

    override fun find(id: Uuid): Image? = queries.selectById(id.toString(), ::row).executeAsOneOrNull()

    override fun findByHash(hash: String): Image? = queries.selectByHash(hash, ::row).executeAsOneOrNull()

    /** Every image, the most recently uploaded first (ties by insertion order, newest first). */
    override fun all(): List<Image> = queries.selectAll(::row).executeAsList()

    override fun rename(
        id: Uuid,
        name: String,
    ) {
        queries.renameImage(name, id.toString())
    }

    override fun delete(id: Uuid) {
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
) = Image(
    Uuid.parse(id),
    name,
    ImageFormat.valueOf(format),
    sizeBytes,
    contentHash,
    Instant.fromEpochMilliseconds(uploadedAt),
)
