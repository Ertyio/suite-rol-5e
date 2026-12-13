// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import java.nio.file.Files
import java.nio.file.Path
import java.util.TreeMap

/** Packs an unpacked campaign folder into the `.zip` the application imports (FR-008). */
object CampaignPacker {
    /** Every `.md` below [folder], sorted by path, with fixed entry times, so the same folder gives the same bytes. */
    fun pack(folder: Path): ByteArray = PackageWriter.zip(read(folder))

    /** The `.md` files below [folder]: path from the folder (with `/`) -> text, sorted by path. */
    internal fun read(folder: Path): Map<String, String> {
        require(Files.isDirectory(folder)) { "The folder '$folder' does not exist." }
        val files = TreeMap<String, String>()
        Files.walk(folder).use { paths ->
            paths
                .filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".md") }
                .forEach { files[folder.relativize(it).joinToString("/")] = Files.readString(it) }
        }
        return LinkedHashMap(files)
    }
}
