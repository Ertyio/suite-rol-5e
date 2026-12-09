// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.features.portability.domain.PackageFolder
import io.github.ertyio.suiterol.features.portability.domain.PackageLayout
import io.github.ertyio.suiterol.features.portability.domain.PackagePaths
import io.github.ertyio.suiterol.features.portability.domain.ReferenceResolver
import kotlin.uuid.Uuid

/**
 * Resolves what the files of a package refer to (spec 013 FR-018): an entity or an image by its path from the root, by
 * its path relative to the file, or by its id.
 */
internal class PackageResolver(
    private val entityPaths: Map<String, EntityRef>,
    private val imagePaths: Map<String, Uuid>,
    private val imageIds: Map<Uuid, Uuid>,
) : ReferenceResolver {
    private val entityIds: Map<Uuid, EntityRef> = entityPaths.values.associateBy { it.id }

    override fun entity(
        text: String,
        from: String,
    ): EntityRef? {
        val written = clean(text)
        val id = idOf(written)
        return if (id != null) entityIds[id] else candidates(written, from).firstNotNullOfOrNull { entityPaths[it] }
    }

    override fun image(
        text: String,
        from: String,
    ): Uuid? {
        val written = clean(text)
        val id = idOf(written)
        return if (id != null) imageIds[id] else candidates(written, from).firstNotNullOfOrNull { imagePaths[it] }
    }

    /** The entity whose id is [id], or null. */
    fun entityById(id: Uuid): EntityRef? = entityIds[id]

    /** The entity a link destination written in the file [from] points at, or null. */
    fun entityAt(
        destination: String,
        from: String,
    ): EntityRef? = candidates(clean(destination), from).firstNotNullOfOrNull { entityPaths[it] }

    /** Whether a link destination written in [from] looks like a file of an entity folder (found or not). */
    fun isEntityPath(
        destination: String,
        from: String,
    ): Boolean {
        val path = PackagePaths.resolve(from, clean(destination)) ?: return false
        val parts = path.split('/')
        return parts.size == 2 && PackageFolder.named(parts[0]) != null &&
            parts[1].endsWith(PackageLayout.ENTITY_EXTENSION)
    }

    private fun clean(text: String): String = text.trim().removeSurrounding("<", ">").trim()

    private fun idOf(text: String): Uuid? =
        if (text.length ==
            UUID_LENGTH
        ) {
            runCatching { Uuid.parse(text) }.getOrNull()
        } else {
            null
        }

    private fun candidates(
        text: String,
        from: String,
    ): List<String> {
        val written = listOf(text, PackagePaths.decodePercent(text)).distinct()
        return written
            .flatMap {
                listOf(
                    PackagePaths.normalise(it),
                    PackagePaths.resolve(from, it),
                )
            }.filterNotNull()
            .distinct()
    }

    private companion object {
        const val UUID_LENGTH = 36
    }
}
