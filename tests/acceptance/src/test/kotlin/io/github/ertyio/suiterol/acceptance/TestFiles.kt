// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64

/**
 * Test files built from bytes (spec 012 plan §4): never committed as binaries. A file's content depends on its
 * name, so two names give two different files and the same name always gives the same file.
 */
object TestFiles {
    /** The 10 MiB limit of FR-002. */
    const val LIMIT_BYTES = 10 * 1024 * 1024

    private val jpegBase =
        Base64.getDecoder().decode(
            "/9j/4AAQSkZJRgABAQEASABIAAD/2wBDAP" +
                "//////////////////////////////////////////////////////////////////////////////////////" +
                "wgALCAABAAEBAREA/8QAFBABAAAAAAAAAAAAAAAAAAAAAP/aAAgBAQABPxA=",
        )
    private val webpBase = Base64.getDecoder().decode("UklGRhoAAABXRUJQVlA4TA0AAAAvAAAAEAcQERGIiP4HAA==")

    /** A valid image or PDF chosen by the extension of [fileName] (png, jpg, jpeg, webp or pdf). */
    fun forName(fileName: String): ByteArray =
        when (extensionOf(fileName)) {
            "png" -> png(fileName)
            "jpg", "jpeg" -> jpeg(fileName)
            "webp" -> webp(fileName)
            "pdf" -> pdf(fileName)
            else -> error("no test file for '$fileName' (expected .png, .jpg, .jpeg, .webp or .pdf)")
        }

    fun mediaTypeOf(fileName: String): String =
        when (extensionOf(fileName)) {
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "pdf" -> "application/pdf"
            else -> "application/octet-stream"
        }

    /** A valid 1x1 PNG whose pixel depends on [seed]. */
    fun png(seed: String): ByteArray = encodePng(seed)

    /** A valid 1x1 JPEG with a comment segment carrying [seed], so that different seeds give different bytes. */
    fun jpeg(seed: String): ByteArray {
        val comment = seed.toByteArray(Charsets.UTF_8)
        val segment = ByteBuffer.allocate(JPEG_SEGMENT_HEADER + comment.size).put(0xFF.toByte()).put(0xFE.toByte())
        segment.putShort((comment.size + 2).toShort()).put(comment)
        return jpegBase.copyOfRange(0, 2) + segment.array() + jpegBase.copyOfRange(2, jpegBase.size)
    }

    /** A valid 1x1 WebP, with an extra chunk carrying [seed] so that different seeds give different bytes. */
    fun webp(seed: String): ByteArray {
        val payload = seed.toByteArray(Charsets.UTF_8).let { if (it.size % 2 == 0) it else it + 0 }
        val chunk = ByteBuffer.allocate(8 + payload.size).order(ByteOrder.LITTLE_ENDIAN)
        chunk.put("SEED".toByteArray(Charsets.US_ASCII)).putInt(payload.size).put(payload)
        val all = webpBase + chunk.array()
        ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN).putInt(RIFF_SIZE_OFFSET, all.size - RIFF_HEADER)
        return all
    }

    /** Not an image: starts with `%PDF`. */
    fun pdf(seed: String): ByteArray = "%PDF-1.4\n% $seed\n%%EOF\n".toByteArray(Charsets.US_ASCII)

    /** A PNG header followed by zeros, one byte over the 10 MiB limit. */
    fun oversized(): ByteArray {
        val magic = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        return magic + ByteArray(LIMIT_BYTES + 1 - magic.size)
    }

    /** A PNG built chunk by chunk (no AWT: the build machines run headless). */
    private fun encodePng(seed: String): ByteArray {
        val rgb = seed.hashCode()
        val pixel = byteArrayOf(0, (rgb shr 16).toByte(), (rgb shr 8).toByte(), rgb.toByte())
        val deflater = java.util.zip.Deflater()
        deflater.setInput(pixel)
        deflater.finish()
        val buffer = ByteArray(PIXEL_BUFFER)
        val compressed = buffer.copyOf(deflater.deflate(buffer))
        deflater.end()
        val header =
            ByteBuffer
                .allocate(
                    IHDR_SIZE,
                ).putInt(1)
                .putInt(1)
                .put(BIT_DEPTH)
                .put(COLOUR_TYPE_RGB)
                .put(0)
                .put(0)
                .put(0)
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        chunk(out, "IHDR", header.array())
        chunk(out, "IDAT", compressed)
        chunk(out, "IEND", ByteArray(0))
        return out.toByteArray()
    }

    private fun chunk(
        out: ByteArrayOutputStream,
        type: String,
        data: ByteArray,
    ) {
        val typeBytes = type.toByteArray(Charsets.US_ASCII)
        out.write(ByteBuffer.allocate(4).putInt(data.size).array())
        out.write(typeBytes)
        out.write(data)
        val crc = java.util.zip.CRC32()
        crc.update(typeBytes)
        crc.update(data)
        out.write(ByteBuffer.allocate(4).putInt(crc.value.toInt()).array())
    }

    private fun extensionOf(fileName: String) = fileName.substringAfterLast('.', "").lowercase()

    private const val PIXEL_BUFFER = 64
    private const val IHDR_SIZE = 13
    private const val BIT_DEPTH: Byte = 8
    private const val COLOUR_TYPE_RGB: Byte = 2
    private const val JPEG_SEGMENT_HEADER = 4
    private const val RIFF_SIZE_OFFSET = 4
    private const val RIFF_HEADER = 8
}
