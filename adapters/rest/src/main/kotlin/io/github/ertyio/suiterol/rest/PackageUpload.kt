// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.portability.application.MAX_PACKAGE_BYTES
import io.github.ertyio.suiterol.features.portability.application.PackageInput
import io.github.ertyio.suiterol.features.portability.application.PackageTooLarge
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.contentLength
import io.ktor.server.request.receiveMultipart
import io.ktor.utils.io.jvm.javaio.toInputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val FILE_PART = "file"

// The parser bounds every part by this limit (50 MiB by default): 1 GiB of package, and a margin to tell "over".
private const val PART_MARGIN = 1L shl 20

/** The use case failed inside the multipart read; carries the real failure out of `forEachPart`. */
private class PartFailed(
    override val cause: Throwable,
) : RuntimeException(cause)

/**
 * Hands the part `file` of a `multipart/form-data` body to [block] as a stream, without keeping it in memory (spec 013
 * FR-021). A declared `Content-Length` over 1 GiB throws [PackageTooLarge] before anything is read; a body without that
 * part, or that is not multipart, throws [MalformedBody]. Whatever [block] throws is thrown as it is, and the rest of
 * the body is not read.
 */
@Suppress("TooGenericExceptionCaught", "ThrowsCount")
internal suspend fun <T> ApplicationCall.withPackageFile(block: (PackageInput) -> T): T {
    val declared = request.contentLength()
    if (declared != null && declared > MAX_PACKAGE_BYTES) throw PackageTooLarge(MAX_PACKAGE_BYTES)
    var outcome: Result<T>? = null
    try {
        receiveMultipart(MAX_PACKAGE_BYTES + PART_MARGIN).forEachPart { part ->
            if (outcome == null && part is PartData.FileItem && part.name == FILE_PART) {
                val result =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val stream = part.provider().toInputStream()
                            block(PackageInput { buffer -> stream.read(buffer) })
                        }
                    }
                result.exceptionOrNull()?.let { throw PartFailed(it) }
                outcome = result
            }
            part.dispose()
        }
    } catch (failure: PartFailed) {
        throw failure.cause
    } catch (failure: CancellationException) {
        throw failure
    } catch (_: Exception) {
        throw MalformedBody()
    }
    return (outcome ?: throw MalformedBody()).getOrThrow()
}
