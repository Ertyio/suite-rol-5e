// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.images

import io.github.ertyio.suiterol.core.campaign.domain.FieldError
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import io.github.ertyio.suiterol.features.images.domain.ImageName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ImageDomainTest {
    @Test
    fun `detects the three formats by their first bytes`() {
        assertEquals(ImageFormat.PNG, ImageFormat.detect(Samples.png))
        assertEquals(ImageFormat.JPEG, ImageFormat.detect(Samples.jpeg))
        assertEquals(ImageFormat.WEBP, ImageFormat.detect(Samples.webp))
    }

    @Test
    fun `short input, a PDF and a RIFF that is not WebP are not images`() {
        assertNull(ImageFormat.detect(ByteArray(0)))
        assertNull(ImageFormat.detect(byteArrayOf(0xFF.toByte(), 0xD8.toByte())))
        assertNull(ImageFormat.detect(Samples.png.copyOf(7)))
        assertNull(ImageFormat.detect(Samples.pdf))
        val riff = "RIFF".encodeToByteArray() + byteArrayOf(4, 0, 0, 0)
        assertNull(ImageFormat.detect(riff + "WAVEfmt ".encodeToByteArray()))
        assertNull(ImageFormat.detect(riff + "WEB".encodeToByteArray()))
    }

    @Test
    fun `every format has its media type and extension`() {
        assertEquals(listOf("image/png", "image/jpeg", "image/webp"), ImageFormat.entries.map { it.mediaType })
        assertEquals(listOf("png", "jpg", "webp"), ImageFormat.entries.map { it.extension })
    }

    @Test
    fun `the name is the file name without its last extension`() {
        assertEquals("boceto-taberna", ImageName.fromFileName("boceto-taberna.png"))
        assertEquals("mapa.v2", ImageName.fromFileName("mapa.v2.jpg"))
        assertEquals("retrato", ImageName.fromFileName("retrato"))
        assertEquals("Elira", ImageName.fromFileName("  Elira  .webp"))
    }

    @Test
    fun `only what follows the last slash or backslash is kept`() {
        assertEquals("passwd", ImageName.fromFileName("../../etc/passwd.png"))
        assertEquals("foto", ImageName.fromFileName("C:\\Users\\dm\\foto.jpeg"))
        assertEquals("c", ImageName.fromFileName("a/b\\c.png"))
    }

    @Test
    fun `a name is cut to 120 characters and nothing left is Imagen`() {
        assertEquals(120, ImageName.fromFileName("x".repeat(200) + ".png").length)
        assertEquals("Imagen", ImageName.fromFileName(".png"))
        assertEquals("Imagen", ImageName.fromFileName("   .png"))
        assertEquals("Imagen", ImageName.fromFileName(""))
        assertEquals("Imagen", ImageName.fromFileName(null))
        assertEquals("Imagen", ImageName.fromFileName("carpeta/"))
    }

    @Test
    fun `a new name follows the name rules`() {
        assertEquals("Mapa", ImageName.validated("  Mapa "))
        assertEquals(
            listOf(FieldError("name", FieldErrorCode.REQUIRED)),
            assertFailsWith<InvalidFields> { ImageName.validated("  ") }.errors,
        )
        assertEquals(
            listOf(FieldError("name", FieldErrorCode.TOO_LONG)),
            assertFailsWith<InvalidFields> { ImageName.validated("x".repeat(121)) }.errors,
        )
    }
}
