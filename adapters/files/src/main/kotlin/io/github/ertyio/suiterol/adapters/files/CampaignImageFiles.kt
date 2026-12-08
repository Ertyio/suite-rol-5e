// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.files

import io.github.ertyio.suiterol.features.images.application.ImageFiles
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import kotlin.uuid.Uuid

/**
 * [ImageFiles] over the files `<campaign folder>/images/<imageId>.<extension>` (ADR-0010, plan 012 section 2.2).
 *
 * The folder is created on the first write and a file is written to a temporary file of the same folder and moved
 * into place, so a file is whole or absent. The name of a file is built only from an id of the domain and the
 * extension of a format, never from anything of a request (NFR-003).
 */
class CampaignImageFiles(
    campaignFolder: Path,
) : ImageFiles {
    private val folder: Path = campaignFolder.resolve(FOLDER_NAME)

    override fun digest(bytes: ByteArray): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }

    override fun write(
        id: Uuid,
        format: ImageFormat,
        bytes: ByteArray,
    ) {
        Files.createDirectories(folder)
        val target = fileOf(id, format)
        val temporary = Files.createTempFile(folder, "$id-", TEMPORARY_SUFFIX)
        try {
            Files.write(temporary, bytes)
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    override fun read(
        id: Uuid,
        format: ImageFormat,
    ): ByteArray? =
        try {
            Files.readAllBytes(fileOf(id, format))
        } catch (_: NoSuchFileException) {
            null
        }

    override fun delete(
        id: Uuid,
        format: ImageFormat,
    ) {
        Files.deleteIfExists(fileOf(id, format))
    }

    private fun fileOf(
        id: Uuid,
        format: ImageFormat,
    ): Path = folder.resolve("$id.${format.extension}")

    private companion object {
        const val FOLDER_NAME = "images"
        const val TEMPORARY_SUFFIX = ".tmp"
    }
}
