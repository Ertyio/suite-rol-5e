// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.images.application.ImageTooLarge
import io.github.ertyio.suiterol.features.images.domain.MAX_IMAGE_BYTES
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receiveMultipart
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.CancellationException
import kotlinx.io.readByteArray

/** The `file` part of an upload: the client's file name (only ever a label) and at most 10 MiB of content. */
internal class ImageFile(
    val fileName: String?,
    val bytes: ByteArray,
)

private const val FILE_PART = "file"

/**
 * Reads the part `file` of a `multipart/form-data` body, stopping after 10 MiB + 1 bytes so a large upload never fills
 * memory (NFR-003): more than 10 MiB throws [ImageTooLarge]; a body without that part, or that is not multipart,
 * throws [MalformedBody].
 */
internal suspend fun ApplicationCall.receiveImageFile(): ImageFile = readFilePart() ?: throw MalformedBody()

@Suppress("TooGenericExceptionCaught") // Any failure to read the body is a bad request, except the two below.
private suspend fun ApplicationCall.readFilePart(): ImageFile? {
    var found: ImageFile? = null
    try {
        receiveMultipart().forEachPart { part ->
            if (found == null && part is PartData.FileItem && part.name == FILE_PART) found = part.readImage()
            part.dispose()
        }
    } catch (failure: Exception) {
        throw failure.orMalformedBody()
    }
    return found
}

private fun Exception.orMalformedBody(): Exception =
    if (this is ImageTooLarge || this is CancellationException) this else MalformedBody()

/** Reads at most 10 MiB + 1 bytes of the part; throws [ImageTooLarge] when there are more than 10 MiB. */
private suspend fun PartData.FileItem.readImage(): ImageFile {
    val bytes = provider().readRemaining(MAX_IMAGE_BYTES + 1L).readByteArray()
    if (bytes.size > MAX_IMAGE_BYTES) throw ImageTooLarge()
    return ImageFile(originalFileName, bytes)
}
