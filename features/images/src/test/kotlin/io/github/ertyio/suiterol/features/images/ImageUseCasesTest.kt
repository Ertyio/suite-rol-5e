// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.images

import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.images.application.ImageNotFound
import io.github.ertyio.suiterol.features.images.application.ImageTooLarge
import io.github.ertyio.suiterol.features.images.application.PortraitUse
import io.github.ertyio.suiterol.features.images.application.UnsupportedImageFormat
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import io.github.ertyio.suiterol.features.images.domain.MAX_IMAGE_BYTES
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class ImageUseCasesTest {
    private val world = World()

    private fun padded(
        start: ByteArray,
        size: Int,
    ) = start + ByteArray(size - start.size)

    @Test
    fun `uploads a new image and keeps its file`() {
        val uploaded = world.upload("boceto.png", Samples.png)
        assertFalse(uploaded.existing)
        assertEquals("boceto", uploaded.image.name)
        assertEquals(ImageFormat.PNG, uploaded.image.format)
        assertEquals(Samples.png.size.toLong(), uploaded.image.sizeBytes)
        assertEquals(listOf(uploaded.image), world.repository.rows)
        assertContentEquals(Samples.png, world.files.stored.getValue(uploaded.image.id))
    }

    @Test
    fun `the format is told by the content, not by the name`() {
        assertEquals(ImageFormat.JPEG, world.upload("retrato.png", Samples.jpeg).image.format)
        assertFailsWith<UnsupportedImageFormat> { world.upload("falso.png", Samples.pdf) }
    }

    @Test
    fun `a rejected upload leaves no file and no row`() {
        assertFailsWith<UnsupportedImageFormat> { world.upload("a.png", Samples.pdf) }
        assertFailsWith<ImageTooLarge> { world.upload("a.png", padded(Samples.png, MAX_IMAGE_BYTES + 1)) }
        assertTrue(world.repository.rows.isEmpty())
        assertTrue(world.files.stored.isEmpty())
        assertTrue(world.files.events.isEmpty())
    }

    @Test
    fun `exactly 10 MiB is accepted`() {
        val uploaded = world.upload("a.png", padded(Samples.png, MAX_IMAGE_BYTES))
        assertEquals(MAX_IMAGE_BYTES.toLong(), uploaded.image.sizeBytes)
    }

    @Test
    fun `the same content answers the existing image with its name unchanged`() {
        val first = world.upload("boceto.png", Samples.png)
        world.rename(first.image.id, "Taberna")
        val again = world.upload("otro-nombre.png", Samples.png)
        assertTrue(again.existing)
        assertEquals(first.image.id, again.image.id)
        assertEquals("Taberna", again.image.name)
        assertEquals(1, world.repository.rows.size)
        assertEquals(1, world.files.stored.size)
    }

    @Test
    fun `the file is deleted when the insert fails`() {
        world.repository.failInsert = true
        assertFailsWith<IllegalStateException> { world.upload("a.png", Samples.png) }
        assertTrue(world.files.stored.isEmpty())
        assertEquals(listOf("write", "delete-file"), world.files.events)
    }

    @Test
    fun `the gallery lists the newest first with the users by name ignoring case and accents`() {
        val old = world.upload("vieja.png", Samples.png).image
        val new = world.upload("nueva.jpg", Samples.jpeg).image
        val zoe = summaryOf(EntityType.NPC, "Zoe")
        val angel = summaryOf(EntityType.PC, "Ángel")
        val bruno = summaryOf(EntityType.NPC, "bruno")
        world.uses.uses += listOf(PortraitUse(old.id, zoe), PortraitUse(old.id, angel), PortraitUse(old.id, bruno))
        val gallery = world.list()
        assertEquals(listOf(new.id, old.id), gallery.map { it.image.id })
        assertEquals(emptyList(), gallery[0].usedBy)
        assertEquals(listOf("Ángel", "bruno", "Zoe"), gallery[1].usedBy.map { it.name })
        assertEquals(gallery[1], world.list.of(old))
        assertEquals(emptyList(), world.list.of(new).usedBy)
    }

    @Test
    fun `reads the content of an image and not found otherwise`() {
        val image = world.upload("a.png", Samples.png).image
        val (found, bytes) = world.content(image.id)
        assertEquals(image, found)
        assertContentEquals(Samples.png, bytes)
        assertEquals(image, world.content.metadata(image.id))
        assertFailsWith<ImageNotFound> { world.content.metadata(Uuid.generateV7()) }
        assertFailsWith<ImageNotFound> { world.content(Uuid.generateV7()) }
        world.files.stored.clear()
        assertFailsWith<ImageNotFound> { world.content(image.id) }
    }

    @Test
    fun `renames trimming and refuses empty or long names`() {
        val image = world.upload("a.png", Samples.png).image
        assertEquals("Nuevo", world.rename(image.id, "  Nuevo ").name)
        assertEquals("Nuevo", world.repository.find(image.id)?.name)
        assertFailsWith<InvalidFields> { world.rename(image.id, " ") }
        assertFailsWith<InvalidFields> { world.rename(image.id, "x".repeat(121)) }
        assertFailsWith<ImageNotFound> { world.rename(Uuid.generateV7(), "Nombre") }
        assertEquals("Nuevo", world.repository.find(image.id)?.name)
    }

    @Test
    fun `deleting clears the portraits and the row and removes the file after the commit`() {
        val image = world.upload("a.png", Samples.png).image
        world.uses.uses += PortraitUse(image.id, summaryOf(EntityType.NPC, "Elira"))
        world.files.events.clear()
        world.delete(image.id)
        assertNull(world.repository.find(image.id))
        assertTrue(world.uses.uses.isEmpty())
        assertTrue(world.files.stored.isEmpty())
        assertEquals(listOf("clear", "commit", "delete-file"), world.files.events)
    }

    @Test
    fun `nothing changes when clearing the portraits fails`() {
        val image = world.upload("a.png", Samples.png).image
        world.uses.failClear = true
        assertFailsWith<IllegalStateException> { world.delete(image.id) }
        assertNotNull(world.repository.find(image.id))
        assertEquals(1, world.files.stored.size)
    }

    @Test
    fun `deleting an unknown image is not found`() {
        assertFailsWith<ImageNotFound> { world.delete(Uuid.generateV7()) }
    }

    @Test
    fun `knows whether an image exists`() {
        val exists =
            io.github.ertyio.suiterol.features.images.application
                .ImageExists(world.repository)
        val image = world.upload("a.png", Samples.png).image
        assertTrue(exists(image.id))
        assertFalse(exists(Uuid.generateV7()))
    }
}
