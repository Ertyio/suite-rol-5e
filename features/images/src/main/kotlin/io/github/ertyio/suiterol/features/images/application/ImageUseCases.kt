// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.images.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.images.domain.Image
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import io.github.ertyio.suiterol.features.images.domain.ImageName
import io.github.ertyio.suiterol.features.images.domain.MAX_IMAGE_BYTES
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives. */
class ImageUseCases(
    val upload: UploadImage,
    val list: ListImages,
    val content: ImageContent,
    val rename: RenameImage,
    val delete: DeleteImage,
    val exists: ImageExists,
)

/** An image after an upload; [existing] is true when the same content was already in the campaign (FR-003). */
data class UploadedImage(
    val image: Image,
    val existing: Boolean,
)

/** An image of the gallery with the NPCs and PCs that use it as a portrait, ordered by name (FR-011). */
data class GalleryImage(
    val image: Image,
    val usedBy: List<EntitySummary>,
)

private fun ImageRepository.require(id: Uuid): Image = find(id) ?: throw ImageNotFound(id)

/**
 * FR-001-FR-004: stores an image. The order is size, format, digest, look-up; then the file is written and the row
 * inserted in a transaction, and the file is deleted again if the insert fails, so a rejected or failed upload leaves
 * no file and no row.
 */
class UploadImage(
    private val repository: ImageRepository,
    private val files: ImageFiles,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws [ImageTooLarge] or [UnsupportedImageFormat]; nothing is stored then. */
    operator fun invoke(
        fileName: String?,
        bytes: ByteArray,
    ): UploadedImage {
        val format = formatOf(bytes)
        val hash = files.digest(bytes)
        repository.findByHash(hash)?.let { return UploadedImage(it, existing = true) }
        val image =
            Image(Uuid.generateV7(), ImageName.fromFileName(fileName), format, bytes.size.toLong(), hash, clock.now())
        files.write(image.id, format, bytes)
        var stored = false
        try {
            transactions.inTransaction { repository.insert(image) }
            stored = true
        } finally {
            if (!stored) files.delete(image.id, format)
        }
        return UploadedImage(image, existing = false)
    }

    private fun formatOf(bytes: ByteArray): ImageFormat {
        if (bytes.size > MAX_IMAGE_BYTES) throw ImageTooLarge()
        return ImageFormat.detect(bytes) ?: throw UnsupportedImageFormat()
    }
}

/** FR-011: the gallery, newest first, each image with its users ordered by name ignoring case and accents. */
class ListImages(
    private val repository: ImageRepository,
    private val uses: PortraitUses,
) {
    operator fun invoke(): List<GalleryImage> {
        val usersByImage = uses.all().groupBy({ it.imageId }, { it.user })
        return repository.all().map { image ->
            GalleryImage(image, usersByImage[image.id].orEmpty().sortedWith(userOrder))
        }
    }

    /** [image] with its users, for the answers that carry one image (upload, rename). */
    fun of(image: Image): GalleryImage = GalleryImage(image, uses.ofImage(image.id).sortedWith(userOrder))

    private companion object {
        val userOrder: Comparator<EntitySummary> =
            compareBy<EntitySummary>(
                { NameKey.of(it.name).value },
                { NameKey.of(it.disambiguator.orEmpty()).value },
            ).thenBy { it.ref.id.toString() }
    }
}

/** FR-005: an image and its bytes. */
class ImageContent(
    private val repository: ImageRepository,
    private val files: ImageFiles,
) {
    /** The image row alone, without reading its file. Throws [ImageNotFound]. */
    fun metadata(id: Uuid): Image = repository.require(id)

    /** Throws [ImageNotFound], also when the row has no file. */
    operator fun invoke(id: Uuid): Pair<Image, ByteArray> {
        val image = repository.require(id)
        val bytes = files.read(id, image.format) ?: throw ImageNotFound(id)
        return image to bytes
    }
}

/** FR-012: renames an image. */
class RenameImage(
    private val repository: ImageRepository,
    private val transactions: TransactionRunner,
) {
    /** Throws `InvalidFields` or [ImageNotFound]; nothing changes then. */
    operator fun invoke(
        id: Uuid,
        name: String,
    ): Image {
        val valid = ImageName.validated(name)
        return transactions.inTransaction {
            val image = repository.require(id)
            repository.rename(id, valid)
            image.copy(name = valid)
        }
    }
}

/**
 * FR-013: in one transaction removes the image as portrait of every NPC and PC that used it and deletes the row; the
 * file is deleted after the commit (a file left after a failed delete is harmless: it is never served without its row).
 */
class DeleteImage(
    private val repository: ImageRepository,
    private val files: ImageFiles,
    private val uses: PortraitUses,
    private val transactions: TransactionRunner,
) {
    /** Throws [ImageNotFound]; nothing changes then. */
    operator fun invoke(id: Uuid) {
        val image =
            transactions.inTransaction {
                val found = repository.require(id)
                uses.clear(id)
                repository.delete(id)
                found
            }
        files.delete(id, image.format)
    }
}

/** Whether an image exists in the campaign; the portrait ports of `npcs` and `player-characters` read it. */
class ImageExists(
    private val repository: ImageRepository,
) {
    operator fun invoke(id: Uuid): Boolean = repository.find(id) != null
}
