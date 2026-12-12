// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.domain

/**
 * The alias marks of a Markdown text (spec 017 FR-003, FR-016): `[<alias>]{.alias}`, inside one line, the content
 * possibly with bold and with `]` and `\` escaped by a backslash. Pure: it reads only the stored syntax.
 */
object AliasMarks {
    private const val SUFFIX = "{.alias}"

    /** One mark: its place in the text ([start] to [end], exclusive, braces included) and its raw [content]. */
    private class Mark(
        val start: Int,
        val end: Int,
        val content: String,
    )

    /**
     * The Markdown content of each alias of [markdown], trimmed, in order. A mark whose content is blank is not an
     * alias. A `[` inside a candidate (a mention, another bracket) abandons it; the later `[` may start one.
     */
    fun aliases(markdown: String): List<String> =
        marks(markdown)
            .map { it.content.trim() }
            .filter { it.isNotEmpty() }

    /** [markdown] with every mark replaced by its content, so a reader that ignores aliases sees plain Markdown. */
    fun unmark(markdown: String): String {
        val marks = marks(markdown)
        if (marks.isEmpty()) return markdown
        val out = StringBuilder()
        var last = 0
        for (mark in marks) {
            out.append(markdown, last, mark.start).append(mark.content)
            last = mark.end
        }
        return out.append(markdown, last, markdown.length).toString()
    }

    private fun marks(markdown: String): List<Mark> {
        val found = mutableListOf<Mark>()
        var i = markdown.indexOf('[')
        while (i >= 0) {
            val end = if (escaped(markdown, i)) null else contentEnd(markdown, i + 1)
            if (end != null && markdown.startsWith(SUFFIX, end + 1)) {
                val after = end + 1 + SUFFIX.length
                found += Mark(i, after, markdown.substring(i + 1, end))
                i = markdown.indexOf('[', after)
            } else {
                i = markdown.indexOf('[', i + 1)
            }
        }
        return found
    }

    /** True when the character at [index] is escaped: an odd number of backslashes come before it. */
    private fun escaped(
        text: String,
        index: Int,
    ): Boolean {
        var backslashes = 0
        while (index - backslashes - 1 >= 0 && text[index - backslashes - 1] == '\\') backslashes++
        return backslashes % 2 == 1
    }

    /** The index of the `]` that closes the content from [from]; null at a line break, an open `[` or the end. */
    private fun contentEnd(
        text: String,
        from: Int,
    ): Int? {
        var i = from
        var end: Int? = null
        while (i < text.length && end == null) {
            val c = text[i]
            when {
                c == '\n' || c == '\r' || c == '[' -> i = text.length
                c == ']' -> end = i
                c == '\\' -> i += 2
                else -> i++
            }
        }
        return end
    }
}
