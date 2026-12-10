// SPDX-License-Identifier: AGPL-3.0-or-later
// Detekt thresholds are tuned for application code; this file is a format table or a parser.
@file:Suppress("MagicNumber")

package io.github.ertyio.suiterol.features.portability.domain

/** A section of a body: its [heading] (without `## `), the [line] of its first text line and its [markdown]. */
data class BodySection(
    val heading: String,
    val line: Int,
    val markdown: String,
)

/**
 * A subsection of `Lo que sabe`: the [name] and the [destination] of the link that heads it (null when it is plain
 * text), the [line] of its heading and the copied [markdown].
 */
data class BodyCopy(
    val name: String,
    val destination: String?,
    val line: Int,
    val markdown: String,
)

/**
 * A body read from a file: the [preamble] (the portrait line, or the text of an information item) with the [line] it
 * starts at, the [sections] in file order and the [copies] found under the section of copies.
 */
data class ParsedBody(
    val preamble: String,
    val preambleLine: Int,
    val sections: List<BodySection>,
    val copies: List<BodyCopy>,
)

/**
 * The body of a file (spec 013 FR-006): `## <heading>` sections for the headings of the format, with the escape of
 * FR-006 (a text line that equals a heading of the format, after any backslashes, gets one more `\` when written
 * and loses one when read). Pure functions.
 */
object MarkdownBody {
    private const val SECTION_PREFIX = "## "
    private const val COPY_PREFIX = "### "
    private val ESCAPABLE = Regex("""^(\\*)(##|###) (.*?)\s*$""")

    /** The line `## [heading]`. */
    fun headingLine(heading: String): String = "$SECTION_PREFIX$heading"

    /**
     * Reads [body] (line ends `\n`, first line numbered [startLine]). A line is a section heading when it is
     * `## <h>` with `h` in [headings]; [copiesHeading] is the section whose `###` subsections are copies.
     */
    fun parse(
        body: String,
        startLine: Int,
        headings: Set<String>,
        copiesHeading: String?,
    ): ParsedBody {
        val groups = splitSections(body.split("\n"), startLine, headings)
        val sections = mutableListOf<BodySection>()
        val copies = mutableListOf<BodyCopy>()
        for (group in groups.drop(1)) {
            val heading = checkNotNull(group.heading)
            if (heading == copiesHeading) {
                copies += parseCopies(group, headings)
            } else {
                val (text, line) = text(group, headings, subheadings = false)
                sections += BodySection(heading, line, text)
            }
        }
        val (preamble, preambleLine) = text(groups.first(), headings, subheadings = false)
        return ParsedBody(preamble, preambleLine, sections, copies)
    }

    /** [text] ready to be written inside a section: the lines that read as headings get one more `\`. */
    fun escape(
        text: String,
        headings: Set<String>,
        subheadings: Boolean = false,
    ): String =
        text
            .trim('\n', '\r')
            .replace("\r\n", "\n")
            .split("\n")
            .joinToString("\n") { line -> if (readsAsHeading(line, headings, subheadings)) "\\$line" else line }

    private class Group(
        val heading: String?,
        val startLine: Int,
        val lines: List<String>,
    )

    private fun splitSections(
        lines: List<String>,
        startLine: Int,
        headings: Set<String>,
    ): List<Group> {
        val groups = mutableListOf<Group>()
        var heading: String? = null
        var groupStart = startLine
        var current = mutableListOf<String>()
        for ((index, line) in lines.withIndex()) {
            val found = headingOf(line, headings)
            if (found == null) {
                current += line
            } else {
                groups += Group(heading, groupStart, current)
                heading = found
                groupStart = startLine + index + 1
                current = mutableListOf()
            }
        }
        groups += Group(heading, groupStart, current)
        return groups
    }

    private fun headingOf(
        line: String,
        headings: Set<String>,
    ): String? {
        val trimmed = line.trimEnd()
        return trimmed.takeIf { it.startsWith(SECTION_PREFIX) }?.removePrefix(SECTION_PREFIX)?.takeIf { it in headings }
    }

    private fun readsAsHeading(
        line: String,
        headings: Set<String>,
        subheadings: Boolean,
    ): Boolean {
        val match = ESCAPABLE.find(line) ?: return false
        return if (match.groupValues[2] == "##") match.groupValues[3] in headings else subheadings
    }

    private fun unescape(
        line: String,
        headings: Set<String>,
        subheadings: Boolean,
    ): String = if (line.startsWith("\\") && readsAsHeading(line, headings, subheadings)) line.drop(1) else line

    /** The text of [group] without blank lines at both ends and unescaped, and the line where it starts. */
    private fun text(
        group: Group,
        headings: Set<String>,
        subheadings: Boolean,
    ): Pair<String, Int> {
        val lines = group.lines
        val first = lines.indexOfFirst { it.isNotBlank() }
        if (first < 0) return "" to group.startLine
        val last = lines.indexOfLast { it.isNotBlank() }
        val text = lines.subList(first, last + 1).joinToString("\n") { unescape(it, headings, subheadings) }
        return text to group.startLine + first
    }

    private fun parseCopies(
        group: Group,
        headings: Set<String>,
    ): List<BodyCopy> {
        val copies = mutableListOf<BodyCopy>()
        var heading: String? = null
        var headingLine = group.startLine
        var current = mutableListOf<String>()

        fun close() {
            val title = heading ?: return
            val (markdown, _) = text(Group(null, headingLine + 1, current), headings, subheadings = true)
            copies += copy(title, headingLine, markdown)
        }
        for ((index, line) in group.lines.withIndex()) {
            if (line.startsWith(COPY_PREFIX)) {
                close()
                heading = line.removePrefix(COPY_PREFIX).trim()
                headingLine = group.startLine + index
                current = mutableListOf()
            } else {
                current += line
            }
        }
        close()
        return copies
    }

    private fun copy(
        heading: String,
        line: Int,
        markdown: String,
    ): BodyCopy {
        val link = if (heading.startsWith("[")) InlineLinks.linkAt(heading, 0) else null
        return if (link != null && link.end == heading.length) {
            BodyCopy(StoredMentions.unescape(link.label), link.destination, line, markdown)
        } else {
            BodyCopy(heading, null, line, markdown)
        }
    }
}
