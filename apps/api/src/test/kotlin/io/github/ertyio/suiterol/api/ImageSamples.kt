// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.statement.HttpResponse
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders

/** Image files built from bytes in the test code: a signature followed by [seed] bytes, so each content is distinct. */
internal object ImageSamples {
    private val pngSignature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
    private val jpegSignature = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())

    fun png(seed: Int = 0): ByteArray = pngSignature + seedBytes(seed)

    fun jpeg(seed: Int = 0): ByteArray = jpegSignature + seedBytes(seed)

    fun webp(seed: Int = 0): ByteArray =
        "RIFF".encodeToByteArray() + byteArrayOf(8, 0, 0, 0) + "WEBPVP8 ".encodeToByteArray() + seedBytes(seed)

    fun pdf(): ByteArray = "%PDF-1.7\n1 0 obj\n<< >>\nendobj\n".encodeToByteArray()

    /** A PNG of exactly [size] bytes. */
    fun pngOfSize(size: Int): ByteArray = pngSignature + ByteArray(size - pngSignature.size)

    private fun seedBytes(seed: Int) = byteArrayOf(seed.toByte(), (seed shr 8).toByte(), 1, 2, 3)
}

/** `POST /images` with one multipart part [partName] holding [bytes] sent under the file name [fileName]. */
internal suspend fun HttpClient.uploadImage(
    campaign: Any,
    fileName: String,
    bytes: ByteArray,
    partName: String = "file",
): HttpResponse =
    submitFormWithBinaryData(
        "/api/campaigns/$campaign/images",
        formData {
            append(
                partName,
                bytes,
                Headers.build {
                    append(HttpHeaders.ContentType, "application/octet-stream")
                    append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                },
            )
        },
    )
