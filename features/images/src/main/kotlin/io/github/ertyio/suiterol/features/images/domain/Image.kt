// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.images.domain

import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** The largest image accepted: 10 MiB (spec 012 FR-002). */
const val MAX_IMAGE_BYTES: Int = 10 * 1024 * 1024

/** The name of an image whose file name leaves nothing (FR-004). */
const val DEFAULT_IMAGE_NAME = "Imagen"

/**
 * An image of the campaign (FR-001). [contentHash] is the SHA-256 of its bytes in lower-case hex; two images never
 * share it (FR-003). The bytes live in a file the system names; [name] is only a label.
 */
data class Image(
    val id: Uuid,
    val name: String,
    val format: ImageFormat,
    val sizeBytes: Long,
    val contentHash: String,
    val uploadedAt: Instant,
)

/** The image formats accepted, told by the first bytes of the content and never by the file name (FR-001). */
enum class ImageFormat(
    val mediaType: String,
    val extension: String,
) {
    PNG("image/png", "png"),
    JPEG("image/jpeg", "jpg"),
    WEBP("image/webp", "webp"),
    ;

    companion object {
        private val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        private val JPEG_SIGNATURE = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
        private val RIFF_TAG = "RIFF".encodeToByteArray()
        private val WEBP_TAG = "WEBP".encodeToByteArray()
        private const val WEBP_TAG_OFFSET = 8
        private const val WEBP_MIN_SIZE = 12

        /** The format of [bytes] by its magic bytes (PNG, JPEG, WebP), or null for anything else. */
        fun detect(bytes: ByteArray): ImageFormat? =
            when {
                bytes.startsWith(PNG_SIGNATURE) -> PNG

                bytes.startsWith(JPEG_SIGNATURE) -> JPEG

                bytes.size >= WEBP_MIN_SIZE &&
                    bytes.startsWith(
                        RIFF_TAG,
                    ) && bytes.matchesAt(WEBP_TAG_OFFSET, WEBP_TAG) -> WEBP

                else -> null
            }

        private fun ByteArray.startsWith(prefix: ByteArray) = matchesAt(0, prefix)

        private fun ByteArray.matchesAt(
            offset: Int,
            expected: ByteArray,
        ): Boolean = size >= offset + expected.size && expected.indices.all { this[offset + it] == expected[it] }
    }
}

/** How an image is named (FR-004, FR-012). */
object ImageName {
    /**
     * The name of an upload: what follows the last `/` or `\` of [fileName], without its last extension, trimmed and
     * cut to 120 characters; [DEFAULT_IMAGE_NAME] when nothing is left. The file name is never used as a path.
     */
    fun fromFileName(fileName: String?): String {
        val base = fileName.orEmpty().substringAfterLast('/').substringAfterLast('\\')
        val withoutExtension = if (base.contains('.')) base.substringBeforeLast('.') else base
        val name = withoutExtension.trim().take(TextRules.NAME_MAX).trim()
        return name.ifEmpty { DEFAULT_IMAGE_NAME }
    }

    /** A new name of an image, 1-120 characters after trimming; throws `InvalidFields` for field `name` otherwise. */
    fun validated(name: String): String = TextRules.validate { required("name", name, TextRules.NAME_MAX) }
}
