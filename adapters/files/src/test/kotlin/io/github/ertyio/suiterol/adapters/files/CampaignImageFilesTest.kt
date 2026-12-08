// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.files

import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.name
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class CampaignImageFilesTest {
    private val folder: Path = Files.createTempDirectory("suite-image-files-test")
    private val files = CampaignImageFiles(folder)

    @AfterTest
    fun cleanUp() {
        folder.toFile().deleteRecursively()
    }

    @Test
    fun `writes and reads a file at images, id and extension`() {
        val id = Uuid.generateV7()
        val bytes = byteArrayOf(1, 2, 3, 4)
        assertFalse(folder.resolve("images").exists())
        files.write(id, ImageFormat.JPEG, bytes)
        assertTrue(folder.resolve("images").resolve("$id.jpg").exists())
        assertContentEquals(bytes, files.read(id, ImageFormat.JPEG))
    }

    @Test
    fun `leaves nothing but the file in the folder`() {
        val id = Uuid.generateV7()
        files.write(id, ImageFormat.PNG, byteArrayOf(9))
        files.write(id, ImageFormat.PNG, byteArrayOf(8, 7))
        val names = Files.list(folder.resolve("images")).use { list -> list.map { it.name }.toList() }
        assertEquals(listOf("$id.png"), names)
        assertContentEquals(byteArrayOf(8, 7), files.read(id, ImageFormat.PNG))
    }

    @Test
    fun `a missing file reads as null and deleting it is not an error`() {
        val id = Uuid.generateV7()
        assertNull(files.read(id, ImageFormat.WEBP))
        files.delete(id, ImageFormat.WEBP)
        files.write(id, ImageFormat.WEBP, byteArrayOf(1))
        files.delete(id, ImageFormat.WEBP)
        assertNull(files.read(id, ImageFormat.WEBP))
        files.delete(id, ImageFormat.WEBP)
    }

    @Test
    fun `the path never leaves the images folder`() {
        repeat(20) {
            val id = Uuid.generateV7()
            files.write(id, ImageFormat.PNG, byteArrayOf(1))
            val file = folder.resolve("images").resolve("$id.png")
            assertEquals(folder.resolve("images").toRealPath(), file.toRealPath().parent)
        }
        assertEquals(listOf("images"), Files.list(folder).use { list -> list.map { it.name }.toList() })
    }

    @Test
    fun `the digest is the SHA-256 in lower-case hex`() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            files.digest("abc".encodeToByteArray()),
        )
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            files.digest(ByteArray(0)),
        )
    }
}
