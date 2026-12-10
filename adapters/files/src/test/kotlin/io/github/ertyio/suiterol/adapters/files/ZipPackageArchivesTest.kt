// SPDX-License-Identifier: AGPL-3.0-or-later
@file:Suppress("ktlint:standard:max-line-length", "MaxLineLength")

package io.github.ertyio.suiterol.adapters.files

import io.github.ertyio.suiterol.features.portability.application.DamagedPackage
import io.github.ertyio.suiterol.features.portability.application.EntryTooLarge
import io.github.ertyio.suiterol.features.portability.application.PackageInput
import io.github.ertyio.suiterol.features.portability.application.PackageOutput
import io.github.ertyio.suiterol.features.portability.application.PackageTooLarge
import io.github.ertyio.suiterol.features.portability.application.ReceivedPackage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.listDirectoryEntries
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ZipPackageArchivesTest {
    private val temp: Path = Files.createTempDirectory("zip-archives-test")
    private val archives = ZipPackageArchives(temp.resolve("tmp"))

    @AfterTest
    fun cleanUp() {
        temp.toFile().deleteRecursively()
    }

    private fun input(bytes: ByteArray): PackageInput {
        val stream = ByteArrayInputStream(bytes)
        return PackageInput { buffer -> stream.read(buffer) }
    }

    private fun zip(entries: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, content) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun received(bytes: ByteArray): ReceivedPackage = archives.receive(input(bytes), LIMIT)

    private fun leftovers(): List<Path> =
        temp.resolve("tmp").let {
            if (Files.exists(it)) it.listDirectoryEntries() else emptyList()
        }

    /** Patches a little-endian field of the first central directory entry. */
    private fun patch(
        zip: ByteArray,
        offset: Int,
        write: ByteBuffer.() -> Unit,
    ): ByteArray {
        val start =
            (0..zip.size - 4).first {
                ByteBuffer.wrap(zip, it, 4).order(ByteOrder.LITTLE_ENDIAN).int ==
                    0x02014b50
            }
        val copy = zip.copyOf()
        ByteBuffer
            .wrap(copy)
            .order(ByteOrder.LITTLE_ENDIAN)
            .position(start + offset)
            .write()
        return copy
    }

    @Test
    fun `reads the entries, texts and bytes of a package`() {
        val bytes =
            zip(
                mapOf(
                    "Campaña.md" to "\uFEFF---\nnombre: x\n---\n".toByteArray(),
                    "imagenes/a.png" to byteArrayOf(1, 2, 3),
                ),
            )

        received(bytes).use { pack ->
            val entries = pack.entries()

            assertEquals(listOf("Campaña.md", "imagenes/a.png"), entries.map { it.path })
            assertTrue(entries.none { it.unsafe || it.directory })
            assertEquals("---\nnombre: x\n---\n", pack.text("Campaña.md"))
            assertContentEquals(byteArrayOf(1, 2, 3), pack.bytes("imagenes/a.png", 10))
        }
    }

    @Test
    fun `bytes stops one byte after the limit`() {
        received(zip(mapOf("a.bin" to ByteArray(100)))).use { pack ->
            assertEquals(11, pack.bytes("a.bin", 10).size)
        }
    }

    @Test
    fun `a text over 10 MiB is too large and one that is not UTF-8 is damaged`() {
        val big = ByteArray(10 * 1024 * 1024 + 1) { 'a'.code.toByte() }
        received(zip(mapOf("big.md" to big, "latin.md" to byteArrayOf(0xE9.toByte())))).use { pack ->
            assertFailsWith<EntryTooLarge> { pack.text("big.md") }
            assertFailsWith<DamagedPackage> { pack.text("latin.md") }
            assertFailsWith<DamagedPackage> { pack.text("missing.md") }
        }
    }

    @Test
    fun `flags entries that could leave the folder`() {
        val names =
            listOf(
                "../fuera.md",
                "/absoluta.md",
                "C:/windows.md",
                "pnjs\\Elira.md",
                "a/../b.md",
                "pnjs/../../x.md",
                "ok/bien.md",
            )
        received(zip(names.associateWith { ByteArray(0) })).use { pack ->
            val unsafe = pack.entries().filter { it.unsafe }.map { it.path }

            assertEquals(names.dropLast(1), unsafe)
        }
    }

    @Test
    fun `flags a symbolic link`() {
        val bytes = zip(mapOf("enlace.md" to "/etc/passwd".toByteArray(), "normal.md" to ByteArray(0)))
        val withLink =
            patch(bytes, 5) { put(3.toByte()) } // version made by: host 3 = Unix
        val linked = patch(withLink, 38) { putInt((0xA1FF shl 16)) } // symlink, mode 0777

        received(linked).use { pack ->
            assertEquals(listOf("enlace.md"), pack.entries().filter { it.unsafe }.map { it.path })
        }
    }

    @Test
    fun `more than 20000 entries is damaged`() {
        val ok = received(zip((1..20_000).associate { "f$it.md" to ByteArray(0) }))
        ok.use { assertEquals(20_000, it.entries().size) }

        received(zip((1..20_001).associate { "f$it.md" to ByteArray(0) })).use { pack ->
            assertFailsWith<DamagedPackage> { pack.entries() }
        }
    }

    @Test
    fun `more than 2 GiB declared uncompressed is damaged`() {
        val bytes = patch(zip(mapOf("grande.bin" to ByteArray(10))), 24) { putInt((2_500_000_000L).toInt()) }

        received(bytes).use { pack -> assertFailsWith<DamagedPackage> { pack.entries() } }
    }

    @Test
    fun `a truncated file and a file that is not a zip are damaged`() {
        val bytes = zip(mapOf("a.md" to ByteArray(2000)))

        received(bytes.copyOf(bytes.size / 2)).use { assertFailsWith<DamagedPackage> { it.entries() } }
        received("notas".toByteArray()).use { assertFailsWith<DamagedPackage> { it.entries() } }
        received(ByteArray(0)).use { assertFailsWith<DamagedPackage> { it.entries() } }
    }

    @Test
    fun `receive stops at the limit and leaves nothing behind`() {
        assertFailsWith<PackageTooLarge> { archives.receive(input(ByteArray(11)), 10) }
        assertTrue(leftovers().isEmpty())
        archives.receive(input(ByteArray(10)), 10).close()
        assertTrue(leftovers().isEmpty())
    }

    @Test
    fun `receive leaves nothing behind when the upload fails in any way`() {
        val failing = PackageInput { throw IllegalStateException("the client went away") }
        assertFailsWith<IllegalStateException> { archives.receive(failing, 10) }
        assertTrue(leftovers().isEmpty())
    }

    @Test
    fun `a new archives empties the temporary folder left by an earlier run`() {
        val folder = temp.resolve("old-tmp")
        Files.createDirectories(folder.resolve("nested"))
        Files.write(folder.resolve("import-1.zip"), ByteArray(1))
        Files.write(folder.resolve("nested").resolve("x"), ByteArray(1))
        ZipPackageArchives(folder)
        assertTrue(Files.isDirectory(folder))
        assertTrue(folder.listDirectoryEntries().isEmpty())
    }

    @Test
    fun `closing a received package deletes its file`() {
        val pack = received(zip(mapOf("a.md" to ByteArray(0))))
        assertEquals(1, leftovers().size)

        pack.close()

        assertTrue(leftovers().isEmpty())
    }

    @Test
    fun `builds a package in call order with a fixed time`() {
        val builder = archives.newPackage()
        builder.text("b.md", "dos")
        builder.bytes("a/c.bin", byteArrayOf(9))
        val built = builder.finish()
        val out = ByteArrayOutputStream()
        built.writeTo(PackageOutput { buffer, offset, length -> out.write(buffer, offset, length) })

        assertEquals(out.size().toLong(), built.size)
        received(out.toByteArray()).use { pack ->
            assertEquals(listOf("b.md", "a/c.bin"), pack.entries().map { it.path })
            assertEquals("dos", pack.text("b.md"))
        }
        java.util.zip.ZipFile(writeTemp(out.toByteArray()).toFile()).use { zip ->
            for (entry in zip.entries()) {
                assertEquals(java.time.LocalDateTime.of(1980, 1, 1, 0, 0, 2), entry.timeLocal)
                assertTrue(entry.extra == null || entry.extra.isEmpty())
            }
        }
        built.close()
        assertTrue(leftovers().isEmpty())
    }

    @Test
    fun `two builds with the same entries give the same bytes`() {
        fun build(): ByteArray {
            val builder = archives.newPackage()
            builder.text("Campaña.md", "---\nnombre: Ñandú\n---\n")
            builder.bytes("imagenes/a.png", ByteArray(500) { it.toByte() })
            val out = ByteArrayOutputStream()
            builder.finish().use { it.writeTo(PackageOutput { b, o, l -> out.write(b, o, l) }) }
            return out.toByteArray()
        }

        val first = build()
        Thread.sleep(1_100)

        assertContentEquals(first, build())
    }

    @Test
    fun `closing an unfinished builder deletes its file`() {
        val builder = archives.newPackage()
        builder.text("a.md", "x")

        builder.close()

        assertFalse(leftovers().any { Files.exists(it) })
    }

    private fun writeTemp(bytes: ByteArray): Path =
        Files.createTempFile(temp, "check", ".zip").also {
            Files.write(it, bytes)
        }

    private companion object {
        const val LIMIT = 1L shl 30
    }
}
