// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import java.nio.file.Path

/** Turns the files of a package into a `.zip` and writes it where the user says (T03). */
@Suppress("UnusedParameter") // the body is written in T03
object PackageWriter {
    /** The entries in the order of [files], UTF-8 names and a fixed local time, so the bytes are reproducible. */
    fun zip(files: Map<String, String>): ByteArray = TODO("T03")

    /**
     * Writes [zip] at [target], creating the parent folders. An existing file is refused, and left untouched, unless
     * [overwrite] is true.
     */
    fun save(
        zip: ByteArray,
        target: Path,
        overwrite: Boolean,
    ): Unit = TODO("T03")
}
