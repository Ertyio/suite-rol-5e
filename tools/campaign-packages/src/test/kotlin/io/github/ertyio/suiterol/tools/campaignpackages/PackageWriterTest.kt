// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipInputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** FR-016 and FR-014: how a package becomes a `.zip` and where it is written. */
class PackageWriterTest {
    @TempDir
    lateinit var folder: Path

    private val files =
        linkedMapOf(
            "Campaña.md" to "---\nformato: 2\nnombre: Prueba\n---\n",
            "pnjs/Elira.md" to "---\ntipo: pnj\nnombre: Elira\n---\n",
            "ubicaciones/Páramo de Quellar.md" to "---\ntipo: ubicacion\nnombre: Páramo de Quellar\n---\n",
        )

    private fun entriesOf(zip: ByteArray): Map<String, String> {
        val entries = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(zip)).use { input ->
            generateSequence { input.nextEntry }.forEach {
                entries[it.name] =
                    String(
                        input.readBytes(),
                        Charsets.UTF_8,
                    )
            }
        }
        return entries
    }

    @Test
    fun `the zip holds the files in the given order with their texts`() {
        val entries = entriesOf(PackageWriter.zip(files))
        assertEquals(files.keys.toList(), entries.keys.toList())
        assertEquals(files, entries)
    }

    @Test
    fun `the same files give the same bytes at any moment`() {
        val first = PackageWriter.zip(files)
        // The zip time has a resolution of two seconds: a clock in the entries would show after this wait.
        Thread.sleep(2_100)
        assertContentEquals(first, PackageWriter.zip(files))
    }

    @Test
    fun `every entry carries the same fixed time`() {
        val times = mutableSetOf<Long>()
        ZipInputStream(ByteArrayInputStream(PackageWriter.zip(files))).use { input ->
            generateSequence { input.nextEntry }.forEach { times += it.time }
        }
        assertEquals(1, times.size, "entry times: $times")
    }

    @Test
    fun `save creates the parent folders and writes the zip`() {
        val zip = PackageWriter.zip(files)
        val target = folder.resolve("build/packages/nuevo.zip")
        PackageWriter.save(zip, target, overwrite = false)
        assertContentEquals(zip, Files.readAllBytes(target))
    }

    @Test
    fun `save refuses an existing file and leaves it untouched`() {
        val target = folder.resolve("existente.zip")
        Files.write(target, "lo que había".toByteArray())
        assertFails { PackageWriter.save(PackageWriter.zip(files), target, overwrite = false) }
        assertEquals("lo que había", Files.readString(target))
    }

    @Test
    fun `save does not touch other files of the folder, and refuses a folder as the target`() {
        val other = folder.resolve("nuevo.zip.tmp")
        Files.write(other, "del usuario".toByteArray())
        PackageWriter.save(PackageWriter.zip(files), folder.resolve("nuevo.zip"), overwrite = false)
        assertEquals("del usuario", Files.readString(other))
        val directory = Files.createDirectory(folder.resolve("carpeta"))
        assertFailsWith<IllegalArgumentException> {
            PackageWriter.save(PackageWriter.zip(files), directory, overwrite = true)
        }
        assertTrue(Files.isDirectory(directory))
        val names = Files.list(folder).use { stream -> stream.map { it.fileName.toString() }.sorted().toList() }
        assertEquals(listOf("carpeta", "nuevo.zip", "nuevo.zip.tmp"), names)
    }

    @Test
    fun `save replaces an existing file only when told to`() {
        val target = folder.resolve("existente.zip")
        Files.write(target, "lo que había".toByteArray())
        val zip = PackageWriter.zip(files)
        PackageWriter.save(zip, target, overwrite = true)
        assertContentEquals(zip, Files.readAllBytes(target))
        assertFalse(Files.list(folder).use { stream -> stream.anyMatch { it.fileName.toString().endsWith(".tmp") } })
        assertTrue(Files.exists(target))
    }
}
