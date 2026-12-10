// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.images

import io.github.ertyio.suiterol.features.images.application.ExportedImages
import io.github.ertyio.suiterol.features.images.application.ImageNotFound
import io.github.ertyio.suiterol.features.images.application.ImageTooLarge
import io.github.ertyio.suiterol.features.images.application.ImportImage
import io.github.ertyio.suiterol.features.images.application.UnsupportedImageFormat
import io.github.ertyio.suiterol.features.images.domain.Image
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import io.github.ertyio.suiterol.features.images.domain.MAX_IMAGE_BYTES
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class ImagePortingTest {
    private val world = World()
    private val exported = ExportedImages(world.repository, world.files)
    private val import = ImportImage(world.repository, world.files, world.transactions)
    private val uploadedAt = Instant.parse("2025-05-06T07:08:09Z")

    @Test
    fun `exports every image in id order with its bytes`() {
        val late = Uuid.parse("ffffffff-ffff-7fff-bfff-ffffffffffff")
        val early = Uuid.parse("00000000-0000-7000-8000-000000000001")
        import(late, "Tarde", uploadedAt, Samples.png)
        import(early, "Pronto", uploadedAt.plus(kotlin.time.Duration.parse("1h")), Samples.jpeg)
        assertEquals(listOf(early, late), exported().map { it.id })
        assertContentEquals(Samples.jpeg, exported.bytes(exported().first()))
    }

    @Test
    fun `a missing file is reported when its bytes are read`() {
        val image = Image(Uuid.generateV7(), "Huérfana", ImageFormat.PNG, 1, "h", uploadedAt)
        assertFailsWith<ImageNotFound> { exported.bytes(image) }
    }

    @Test
    fun `imports an image keeping its id, name, format and upload time`() {
        val id = Uuid.generateV7()
        val imported = import(id, "Boceto de Elira", uploadedAt, Samples.png)
        assertFalse(imported.reused)
        assertEquals(
            Image(
                id,
                "Boceto de Elira",
                ImageFormat.PNG,
                Samples.png.size.toLong(),
                world.files.digest(Samples.png),
                uploadedAt,
            ),
            imported.image,
        )
        assertEquals(listOf(imported.image), world.repository.rows)
        assertContentEquals(Samples.png, world.files.stored.getValue(id))
    }

    @Test
    fun `the same content is stored once and the existing image is returned as reused`() {
        val first = import(Uuid.generateV7(), "Una", uploadedAt, Samples.png)
        val second = import(Uuid.generateV7(), "Otra", uploadedAt, Samples.png)
        assertTrue(second.reused)
        assertEquals(first.image, second.image)
        assertEquals(1, world.repository.rows.size)
        assertEquals(1, world.files.stored.size)
    }

    @Test
    fun `the format is told by the content and a rejected image leaves nothing`() {
        assertFailsWith<UnsupportedImageFormat> { import(Uuid.generateV7(), "a", uploadedAt, Samples.pdf) }
        assertFailsWith<ImageTooLarge> {
            import(Uuid.generateV7(), "a", uploadedAt, Samples.png + ByteArray(MAX_IMAGE_BYTES))
        }
        assertTrue(world.repository.rows.isEmpty())
        assertTrue(world.files.stored.isEmpty())
    }

    @Test
    fun `a failed insert deletes the file again`() {
        world.repository.failInsert = true
        assertFailsWith<IllegalStateException> { import(Uuid.generateV7(), "a", uploadedAt, Samples.webp) }
        assertTrue(world.files.stored.isEmpty())
    }

    @Test
    fun `an empty or long name is made valid like an upload name`() {
        assertEquals("Imagen", import(Uuid.generateV7(), "   ", uploadedAt, Samples.png).image.name)
        assertEquals(120, import(Uuid.generateV7(), "n".repeat(200), uploadedAt, Samples.jpeg).image.name.length)
    }
}
