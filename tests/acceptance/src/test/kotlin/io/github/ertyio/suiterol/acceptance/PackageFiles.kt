// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.URLDecoder
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** A package as the scenarios handle it: entry path -> bytes, in the order of the archive. */
typealias PackageEntries = LinkedHashMap<String, ByteArray>

/** State of the portability scenarios (spec 013), kept in the [ServerWorld] of the scenario. */
class PortabilityState {
    /** Every package downloaded by an export step, in order. */
    val exports = mutableListOf<PackageEntries>()

    /** The package the scenario is preparing to import (built by hand or from an export, then edited). */
    var toImport: PackageEntries = PackageEntries()

    /** The `Content-Disposition` header of the last export. */
    var contentDisposition: String = ""
}

/** The entry bytes as text. */
fun PackageEntries.text(path: String): String =
    String(checkNotNull(this[path]) { "the package has no file '$path'; files: ${keys.toList()}" }, Charsets.UTF_8)

/** Reads the entries of a zip in archive order; folder entries are skipped. */
fun readZip(bytes: ByteArray): PackageEntries {
    val entries = PackageEntries()
    ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
        generateSequence { zip.nextEntry }.forEach { entry ->
            if (!entry.isDirectory) entries[entry.name] = zip.readBytes()
        }
    }
    return entries
}

/** Writes [entries] as a zip, with the entry names exactly as given (even `../x`). */
fun buildZip(entries: Map<String, ByteArray>): ByteArray {
    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { zip ->
        for ((path, content) in entries) {
            zip.putNextEntry(ZipEntry(path))
            zip.write(content)
            zip.closeEntry()
        }
    }
    return out.toByteArray()
}

/** A Markdown file split in its YAML header and its body; lines are numbered from 1 in the whole file. */
class Document(
    raw: String,
) {
    /** The file text with `\n` line ends. */
    val text: String = raw.replace("\r\n", "\n")

    private val lines = text.split("\n")

    /** 1-based number of the closing `---` of the header, or 0 when the file has no header. */
    private val headerEnd: Int =
        if (lines.firstOrNull() ==
            "---"
        ) {
            lines.drop(1).indexOfFirst { it == "---" }.let { if (it < 0) 0 else it + 2 }
        } else {
            0
        }

    /** The lines of the header, without the two `---`. */
    val header: List<String> get() = if (headerEnd == 0) emptyList() else lines.subList(1, headerEnd - 1)

    /** The body: everything after the header. */
    val body: String get() = lines.drop(headerEnd).joinToString("\n")

    /** 1-based line number of the first line that contains [snippet], or fails. */
    fun lineOf(snippet: String): Int {
        val index = lines.indexOfFirst { it.contains(snippet) }
        check(index >= 0) { "no line contains '$snippet' in:\n$text" }
        return index + 1
    }

    /** The header lines trimmed, with a leading list dash removed: `  - pj: x` is `pj: x`. */
    val headerEntries: List<String> get() = header.map { it.trim().removePrefix("- ").trim() }

    /** The level-2 sections of the body in order: heading (without `## `) -> text. A line `\## x` is not a heading. */
    fun sections(): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, StringBuilder>>()
        for (line in body.split("\n")) {
            if (line.startsWith("## ")) {
                result += line.removePrefix("## ") to StringBuilder()
            } else {
                result.lastOrNull()?.second?.appendLine(line)
            }
        }
        return result.map { (heading, content) -> heading to content.toString().trim() }
    }

    /** The text before the first section (the portrait line, or the text of an information item). */
    fun preamble(): String =
        body
            .split("\n")
            .takeWhile { !it.startsWith("## ") }
            .joinToString("\n")
            .trim()
}

/** An inline Markdown link `[text](destination)` of a file, with the destination resolved from the package root. */
data class FileLink(
    val text: String,
    val target: String,
)

private val LINK = Regex("""\[([^\]]*)]\((<[^>]*>|[^)\s]*(?: [^)]*)?)\)""")

/** The inline links of [text] (written in the file [from]) with their destinations resolved from the root. */
fun linksOf(
    text: String,
    from: String,
): List<FileLink> =
    LINK
        .findAll(text)
        .map { match ->
            val raw =
                match.groupValues[2]
                    .trim()
                    .removePrefix("<")
                    .removeSuffix(">")
            FileLink(match.groupValues[1], resolvePath(from, decode(raw)))
        }.toList()

private fun decode(destination: String): String = URLDecoder.decode(destination.replace("+", "%2B"), Charsets.UTF_8)

/** The path from the root of a [destination] written relative to the file [from] (root paths pass through). */
fun resolvePath(
    from: String,
    destination: String,
): String {
    if (destination.contains("://") || destination.startsWith("entity:")) return destination
    val segments = from.split("/").dropLast(1).toMutableList()
    for (part in destination.split("/")) {
        when (part) {
            "", "." -> Unit
            ".." -> if (segments.isNotEmpty()) segments.removeLast()
            else -> segments += part
        }
    }
    return segments.joinToString("/")
}
