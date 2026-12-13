// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDateTime
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private const val ENTRY_YEAR = 2026

/** Turns the files of a package into a `.zip` and writes it where the user says (FR-014, FR-016). */
object PackageWriter {
    /** The entries in the order of [files], UTF-8 names and a fixed local time, so the bytes are reproducible. */
    fun zip(files: Map<String, String>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes, Charsets.UTF_8).use { zip ->
            for ((path, text) in files) {
                val entry = ZipEntry(path)
                entry.setTimeLocal(LocalDateTime.of(ENTRY_YEAR, 1, 1, 0, 0))
                zip.putNextEntry(entry)
                zip.write(text.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    /**
     * Writes [zip] at [target], creating the parent folders. An existing file is refused, and left untouched, unless
     * [overwrite] is true.
     */
    fun save(
        zip: ByteArray,
        target: Path,
        overwrite: Boolean,
    ) {
        require(overwrite || !Files.exists(target)) {
            "The file '$target' already exists. Pass -Poverwrite=true to replace it."
        }
        require(!Files.isDirectory(target)) { "'$target' is a folder; give the path of a file." }
        val folder = target.toAbsolutePath().parent
        Files.createDirectories(folder)
        // A name of its own, so no file of the user is ever the temporary one.
        val temporary = Files.createTempFile(folder, "package", ".tmp")
        try {
            Files.write(temporary, zip)
            if (overwrite) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
            } else {
                Files.move(temporary, target)
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
    }
}
