// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.images

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.images.application.DeleteImage
import io.github.ertyio.suiterol.features.images.application.ImageContent
import io.github.ertyio.suiterol.features.images.application.ImageFiles
import io.github.ertyio.suiterol.features.images.application.ImageRepository
import io.github.ertyio.suiterol.features.images.application.ListImages
import io.github.ertyio.suiterol.features.images.application.PortraitUse
import io.github.ertyio.suiterol.features.images.application.PortraitUses
import io.github.ertyio.suiterol.features.images.application.RenameImage
import io.github.ertyio.suiterol.features.images.application.UploadImage
import io.github.ertyio.suiterol.features.images.domain.Image
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Valid starts of each format, built from bytes (never a binary file). */
object Samples {
    val png: ByteArray = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3)
    val jpeg: ByteArray = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2)
    val webp: ByteArray = "RIFF".encodeToByteArray() + byteArrayOf(4, 0, 0, 0) + "WEBPVP8 ".encodeToByteArray()
    val pdf: ByteArray = "%PDF-1.7 not an image".encodeToByteArray()
}

class FakeImageRepository : ImageRepository {
    val rows = mutableListOf<Image>()
    var failInsert = false

    override fun insert(image: Image) {
        check(!failInsert) { "insert failed" }
        rows += image
    }

    override fun find(id: Uuid): Image? = rows.firstOrNull { it.id == id }

    override fun findByHash(hash: String): Image? = rows.firstOrNull { it.contentHash == hash }

    override fun all(): List<Image> = rows.sortedByDescending { it.uploadedAt }

    override fun rename(
        id: Uuid,
        name: String,
    ) {
        rows.replaceAll { if (it.id == id) it.copy(name = name) else it }
    }

    override fun delete(id: Uuid) {
        rows.removeAll { it.id == id }
    }
}

class FakeImageFiles : ImageFiles {
    val stored = linkedMapOf<Uuid, ByteArray>()
    val events = mutableListOf<String>()

    override fun digest(bytes: ByteArray): String = "h" + bytes.contentHashCode()

    override fun write(
        id: Uuid,
        format: ImageFormat,
        bytes: ByteArray,
    ) {
        stored[id] = bytes
        events += "write"
    }

    override fun read(
        id: Uuid,
        format: ImageFormat,
    ): ByteArray? = stored[id]

    override fun delete(
        id: Uuid,
        format: ImageFormat,
    ) {
        stored.remove(id)
        events += "delete-file"
    }
}

class FakePortraitUses(
    private val events: MutableList<String>,
) : PortraitUses {
    val uses = mutableListOf<PortraitUse>()
    var failClear = false

    override fun all(): List<PortraitUse> = uses.toList()

    override fun ofImage(imageId: Uuid): List<EntitySummary> = uses.filter { it.imageId == imageId }.map { it.user }

    override fun clear(imageId: Uuid) {
        check(!failClear) { "clear failed" }
        uses.removeAll { it.imageId == imageId }
        events += "clear"
    }
}

/** A transaction that records its commit and undoes the changes of [rollback] when the block throws. */
class RecordingTransactions(
    private val events: MutableList<String>,
) : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T {
        val result = block()
        events += "commit"
        return result
    }
}

class StepClock(
    private var next: Instant = Instant.parse("2026-01-01T10:00:00Z"),
) : Clock {
    override fun now(): Instant = next.also { next = next.plus(kotlin.time.Duration.parse("1s")) }
}

fun summaryOf(
    type: EntityType,
    name: String,
    disambiguator: String? = null,
) = EntitySummary(EntityRef(type, Uuid.generateV7()), name, disambiguator)

/** The use cases over in-memory fakes. */
class World {
    val repository = FakeImageRepository()
    val files = FakeImageFiles()
    val transactions = RecordingTransactions(files.events)
    val uses = FakePortraitUses(files.events)
    val upload = UploadImage(repository, files, transactions, StepClock())
    val list = ListImages(repository, uses)
    val content = ImageContent(repository, files)
    val rename = RenameImage(repository, transactions)
    val delete = DeleteImage(repository, files, uses, transactions)
}
