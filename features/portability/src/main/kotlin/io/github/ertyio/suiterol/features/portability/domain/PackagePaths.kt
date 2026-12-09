// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.domain

/** Paths inside a package (spec 013 FR-007, FR-018): pure functions. Paths use `/` and are compared exactly. */
object PackagePaths {
    private const val HEX_RADIX = 16
    private const val ESCAPE_LENGTH = 3
    private const val ASCII_LIMIT = 128

    /**
     * [path] from the package root: `\` becomes `/`, `.` and `..` segments are resolved and empty ones dropped.
     * Null when it leaves the package.
     */
    fun normalise(path: String): String? {
        val segments = ArrayList<String>()
        for (part in path.replace('\\', '/').split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> if (segments.isEmpty()) return null else segments.removeAt(segments.lastIndex)
                else -> segments += part
            }
        }
        return segments.joinToString("/")
    }

    /** The path from the root of [destination] written in the file [from] (relative to its folder); null if outside. */
    fun resolve(
        from: String,
        destination: String,
    ): String? {
        val folder = from.substringBeforeLast('/', "")
        val full = if (folder.isEmpty() || destination.startsWith("/")) destination else "$folder/$destination"
        return normalise(full)
    }

    /** The path of the file [to] relative to the folder of the file [from], e.g. `../pnjs/Elira.md`. */
    fun relative(
        from: String,
        to: String,
    ): String {
        val fromFolder = from.split('/').dropLast(1)
        val target = to.split('/')
        var common = 0
        while (common < fromFolder.size && common < target.size - 1 && fromFolder[common] == target[common]) common++
        return "../".repeat(fromFolder.size - common) + target.drop(common).joinToString("/")
    }

    /** [path] as the destination of a Markdown link: between `<` and `>` when it has spaces or parentheses. */
    fun destination(path: String): String = if (path.any { it == ' ' || it == '(' || it == ')' }) "<$path>" else path

    /** [text] with its `%XX` escapes (UTF-8) decoded; unchanged when an escape is not valid. */
    fun decodePercent(text: String): String {
        if ('%' !in text) return text
        val bytes = ArrayList<Byte>()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            val value = if (c == '%' && i + ESCAPE_LENGTH <= text.length) hexByte(text, i + 1) else null
            if (value != null) {
                bytes += value.toByte()
                i += ESCAPE_LENGTH
            } else {
                bytes += c.toString().encodeToByteArray().toList()
                i++
            }
        }
        return bytes.toByteArray().decodeToString()
    }

    private fun hexByte(
        text: String,
        at: Int,
    ): Int? =
        text
            .substring(at, at + 2)
            .takeIf { pair -> pair.all { (it.isDigit() && it.code < ASCII_LIMIT) || it.lowercaseChar() in 'a'..'f' } }
            ?.toIntOrNull(HEX_RADIX)
}
