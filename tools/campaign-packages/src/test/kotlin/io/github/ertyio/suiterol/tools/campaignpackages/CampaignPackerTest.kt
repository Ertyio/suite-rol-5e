// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import java.util.zip.ZipInputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** FR-008: the packer turns the folder of the campaign into the `.zip` the application imports. Disabled until T03. */
@Disabled("T03")
class CampaignPackerTest {
    @TempDir
    lateinit var folder: Path

    private fun write(
        path: String,
        text: String,
    ): Path {
        val file = folder.resolve(path)
        Files.createDirectories(file.parent)
        Files.writeString(file, text)
        return file
    }

    private fun entriesOf(zip: ByteArray): List<Pair<String, String>> {
        val entries = mutableListOf<Pair<String, String>>()
        ZipInputStream(ByteArrayInputStream(zip)).use { input ->
            generateSequence { input.nextEntry }.forEach {
                assertTrue(!it.isDirectory, "no folder entries: ${it.name}")
                entries += it.name to String(input.readBytes(), Charsets.UTF_8)
            }
        }
        return entries
    }

    @Test
    fun `every md file below the folder goes in, sorted by path, with forward slashes`() {
        write("pnjs/Elira.md", "elira")
        write("Campaña.md", "campaña")
        write("ubicaciones/Páramo de Quellar.md", "páramo")
        write("pjs/Iriel Dosan.md", "iriel")
        assertEquals(
            listOf("Campaña.md", "pjs/Iriel Dosan.md", "pnjs/Elira.md", "ubicaciones/Páramo de Quellar.md"),
            entriesOf(CampaignPacker.pack(folder)).map { it.first },
        )
    }

    @Test
    fun `the texts are those of the files and nothing else goes in`() {
        write("Campaña.md", "campaña")
        write("pnjs/Elira.md", "elira")
        write("README.txt", "no es un paquete")
        write("pnjs/.DS_Store", "basura")
        assertEquals(
            listOf("Campaña.md" to "campaña", "pnjs/Elira.md" to "elira"),
            entriesOf(CampaignPacker.pack(folder)),
        )
    }

    @Test
    fun `the same folder gives the same bytes whatever the times of its files`() {
        val file = write("Campaña.md", "campaña")
        write("pnjs/Elira.md", "elira")
        val first = CampaignPacker.pack(folder)
        Files.setLastModifiedTime(file, FileTime.fromMillis(86_400_000L * 365))
        assertContentEquals(first, CampaignPacker.pack(folder))
    }

    @Test
    fun `a folder that does not exist is refused`() {
        assertFailsWith<IllegalArgumentException> { CampaignPacker.pack(folder.resolve("no-existe")) }
    }
}
