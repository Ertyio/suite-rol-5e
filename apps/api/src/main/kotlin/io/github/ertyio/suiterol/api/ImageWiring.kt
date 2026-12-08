// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.adapters.persistencesqlite.images.SqliteImageStore
import io.github.ertyio.suiterol.adapters.persistencesqlite.images.StoredImage
import io.github.ertyio.suiterol.adapters.persistencesqlite.npcs.SqliteNpcRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.playercharacters.SqlitePcRepository
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.features.images.application.ImageRepository
import io.github.ertyio.suiterol.features.images.application.PortraitUse
import io.github.ertyio.suiterol.features.images.application.PortraitUses
import io.github.ertyio.suiterol.features.images.domain.Image
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import kotlin.uuid.Uuid

/**
 * The `image` table as `features/images` sees it: the persistence adapter speaks in [StoredImage] and this maps it to
 * [Image] (the adapter module does not depend on the feature).
 */
internal class ImageRepositoryOverStore(
    private val store: SqliteImageStore,
) : ImageRepository {
    override fun insert(image: Image) =
        store.insert(
            StoredImage(
                image.id,
                image.name,
                image.format.name,
                image.sizeBytes,
                image.contentHash,
                image.uploadedAt,
            ),
        )

    override fun find(id: Uuid): Image? = store.find(id)?.toImage()

    override fun findByHash(hash: String): Image? = store.findByHash(hash)?.toImage()

    override fun all(): List<Image> = store.all().map { it.toImage() }

    override fun rename(
        id: Uuid,
        name: String,
    ) = store.rename(id, name)

    override fun delete(id: Uuid) = store.delete(id)

    private fun StoredImage.toImage() = Image(id, name, ImageFormat.valueOf(format), sizeBytes, contentHash, uploadedAt)
}

/**
 * The portraits of NPCs and PCs as `images` sees them (plan 012 section 2.5): both features own the portrait of their
 * entities; this reads and clears them through their repositories, inside the transaction of the caller.
 */
internal class PortraitUsesOverRepositories(
    private val npcs: SqliteNpcRepository,
    private val pcs: SqlitePcRepository,
) : PortraitUses {
    override fun all(): List<PortraitUse> =
        npcs.withPortrait().mapNotNull { npc -> npc.portraitImageId?.let { PortraitUse(it, npc.toSummary()) } } +
            pcs.withPortrait().mapNotNull { pc -> pc.portraitImageId?.let { PortraitUse(it, pc.toSummary()) } }

    override fun ofImage(imageId: Uuid): List<EntitySummary> = all().filter { it.imageId == imageId }.map { it.user }

    override fun clear(imageId: Uuid) {
        npcs.clearPortrait(imageId)
        pcs.clearPortrait(imageId)
    }
}
