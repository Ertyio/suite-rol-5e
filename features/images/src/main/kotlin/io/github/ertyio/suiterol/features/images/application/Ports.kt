// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.images.application

import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.features.images.domain.Image
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import kotlin.uuid.Uuid

/** Persistence of the image rows of the open campaign. Implemented by the persistence adapter. */
interface ImageRepository {
    fun insert(image: Image)

    fun find(id: Uuid): Image?

    /** The image whose content digest is [hash], if any. */
    fun findByHash(hash: String): Image?

    /** Every image, the most recently uploaded first. */
    fun all(): List<Image>

    /** Changes the name of the image with [id]. */
    fun rename(
        id: Uuid,
        name: String,
    )

    fun delete(id: Uuid)
}

/** The bytes of the images, kept as files in the campaign's folder (ADR-0010). Implemented by `adapters/files`. */
interface ImageFiles {
    /** The SHA-256 of [bytes] in lower-case hex. */
    fun digest(bytes: ByteArray): String

    /** Stores [bytes] as the file of image [id]; the file is whole or does not exist. */
    fun write(
        id: Uuid,
        format: ImageFormat,
        bytes: ByteArray,
    )

    /** The bytes of the file of image [id], or null when there is none. */
    fun read(
        id: Uuid,
        format: ImageFormat,
    ): ByteArray?

    /** Deletes the file of image [id]; a missing file is not an error. */
    fun delete(
        id: Uuid,
        format: ImageFormat,
    )
}

/** An NPC or a PC that has the image [imageId] as its portrait. */
data class PortraitUse(
    val imageId: Uuid,
    val user: EntitySummary,
)

/** The portraits of the NPCs and the PCs, owned by their features; wired to both in `apps/api` (plan 012 section 1). */
interface PortraitUses {
    /** Every NPC and PC that has a portrait. */
    fun all(): List<PortraitUse>

    /** The NPCs and PCs that have [imageId] as their portrait. */
    fun ofImage(imageId: Uuid): List<EntitySummary>

    /** Removes [imageId] as the portrait of every NPC and PC that has it. */
    fun clear(imageId: Uuid)
}
