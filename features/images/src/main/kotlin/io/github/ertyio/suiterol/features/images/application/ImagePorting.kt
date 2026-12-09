// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.images.application

import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.images.domain.DEFAULT_IMAGE_NAME
import io.github.ertyio.suiterol.features.images.domain.Image
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import io.github.ertyio.suiterol.features.images.domain.MAX_IMAGE_BYTES
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Spec 013: the images of the open campaign for the export, in id order, with a reader of their bytes. */
class ExportedImages(
    private val repository: ImageRepository,
    private val files: ImageFiles,
) {
    /** Every image of the campaign, used or not, ordered by id. */
    operator fun invoke(): List<Image> = repository.all().sortedBy { it.id.toString() }

    /** The bytes of [image]; throws [ImageNotFound] when its file is missing. */
    fun bytes(image: Image): ByteArray = files.read(image.id, image.format) ?: throw ImageNotFound(image.id)
}

/** An image after an import; [reused] is true when an image with the same content already existed (spec 013 FR-019). */
data class ImportedImage(
    val image: Image,
    val reused: Boolean,
)

/**
 * Spec 013 FR-014, FR-017, FR-019: stores an image of a package keeping its [id] and its upload time. The rules are
 * those of an upload (size, format by content, digest); when the same content is already in the campaign nothing is
 * stored and that image is returned with [ImportedImage.reused], so the caller can warn and point the references of
 * the two ids at it.
 */
class ImportImage(
    private val repository: ImageRepository,
    private val files: ImageFiles,
    private val transactions: TransactionRunner,
) {
    /**
     * Throws [ImageTooLarge] or [UnsupportedImageFormat]; nothing is stored then. The [name] is trimmed and cut like
     * any image name; an empty one becomes the default name.
     */
    operator fun invoke(
        id: Uuid,
        name: String,
        uploadedAt: Instant,
        bytes: ByteArray,
    ): ImportedImage {
        if (bytes.size > MAX_IMAGE_BYTES) throw ImageTooLarge()
        val format = ImageFormat.detect(bytes) ?: throw UnsupportedImageFormat()
        val hash = files.digest(bytes)
        repository.findByHash(hash)?.let { return ImportedImage(it, reused = true) }
        val image =
            Image(
                id,
                name
                    .trim()
                    .take(TextRules.NAME_MAX)
                    .trim()
                    .ifEmpty { DEFAULT_IMAGE_NAME },
                format,
                bytes.size.toLong(),
                hash,
                uploadedAt,
            )
        files.write(id, format, bytes)
        var stored = false
        try {
            transactions.inTransaction { repository.insert(image) }
            stored = true
        } finally {
            if (!stored) files.delete(id, format)
        }
        return ImportedImage(image, reused = false)
    }
}
