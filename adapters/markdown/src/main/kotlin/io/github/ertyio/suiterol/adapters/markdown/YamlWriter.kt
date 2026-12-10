// SPDX-License-Identifier: AGPL-3.0-or-later
// Detekt thresholds are tuned for application code; this file is a format table or a parser.
@file:Suppress("CyclomaticComplexMethod", "TooManyFunctions")

package io.github.ertyio.suiterol.adapters.markdown

import io.github.ertyio.suiterol.features.portability.domain.OutList
import io.github.ertyio.suiterol.features.portability.domain.OutMap
import io.github.ertyio.suiterol.features.portability.domain.OutRaw
import io.github.ertyio.suiterol.features.portability.domain.OutString
import io.github.ertyio.suiterol.features.portability.domain.YamlOut

/**
 * Writes a header as YAML (spec 013 plan 2.5), always the same way for the same data: block maps; lists of scalars in
 * flow style `[a, b]`; lists with maps in block style; strings plain when YAML reads them back as the same string and
 * double-quoted otherwise; strings with line breaks as a literal block `|`.
 */
internal object YamlWriter {
    private const val INDENT = 2
    private val NUMBER = Regex("""[-+]?(\d[\d_]*)?(\.\d*)?([eE][-+]?\d+)?""")
    private val DATE = Regex("""^\d{4}-\d{2}-\d{2}.*""", RegexOption.DOT_MATCHES_ALL)
    private val RESERVED = setOf("true", "false", "yes", "no", "on", "off", "y", "n", "null", "~", "<<", "=")
    private const val INDICATORS = ",[]{}#&*!|>'\"%@`"
    private const val FLOW_INDICATORS = ",[]{}"
    private const val CONTROL_LIMIT = 0x20
    private const val DELETE = 0x7f
    private const val NEXT_LINE = 0x85
    private const val LINE_SEPARATOR = 0x2028
    private const val PARAGRAPH_SEPARATOR = 0x2029

    /** The header between its two `---` lines. */
    fun write(header: OutMap): String {
        val out = StringBuilder("---\n")
        writeMap(out, header, 0)
        return out.append("---\n").toString()
    }

    private fun writeMap(
        out: StringBuilder,
        map: OutMap,
        indent: Int,
    ) {
        for ((key, value) in map.entries) writeEntry(out, key, value, indent)
    }

    private fun writeEntry(
        out: StringBuilder,
        key: String,
        value: YamlOut,
        indent: Int,
    ) {
        val pad = " ".repeat(indent)
        when (value) {
            is OutRaw -> {
                out
                    .append(pad)
                    .append(key)
                    .append(": ")
                    .append(value.text)
                    .append('\n')
            }

            is OutString -> {
                writeString(out, "$pad$key:", value.value, indent)
            }

            is OutList -> {
                writeList(out, pad, key, value, indent)
            }

            is OutMap -> {
                out.append(pad).append(key).append(":\n")
                writeMap(out, value, indent + INDENT)
            }
        }
    }

    private fun writeString(
        out: StringBuilder,
        prefix: String,
        value: String,
        indent: Int,
    ) {
        if ('\n' in value && isBlockSafe(value)) {
            val style = if (value.endsWith("\n")) "|" else "|-"
            out
                .append(prefix)
                .append(' ')
                .append(style)
                .append('\n')
            val pad = " ".repeat(indent + INDENT)
            for (line in value.removeSuffix("\n").split("\n")) {
                out.append(if (line.isEmpty()) "" else pad + line).append('\n')
            }
        } else {
            out
                .append(prefix)
                .append(' ')
                .append(scalar(value, flow = false))
                .append('\n')
        }
    }

    private fun writeList(
        out: StringBuilder,
        pad: String,
        key: String,
        list: OutList,
        indent: Int,
    ) {
        if (list.items.all { it is OutString || it is OutRaw }) {
            out.append(pad).append(key).append(": [")
            out.append(list.items.joinToString(", ") { item -> inline(item, flow = true) })
            out.append("]\n")
            return
        }
        out.append(pad).append(key).append(":\n")
        val itemPad = " ".repeat(indent + INDENT)
        for (item in list.items) {
            when (item) {
                is OutMap -> {
                    writeMapItem(out, item, itemPad, indent + INDENT)
                }

                is OutList -> {
                    out
                        .append(
                            itemPad,
                        ).append("- [")
                        .append(item.items.joinToString(", ") { inline(it, true) })
                        .append("]\n")
                }

                else -> {
                    out
                        .append(itemPad)
                        .append("- ")
                        .append(inline(item, flow = false))
                        .append('\n')
                }
            }
        }
    }

    private fun writeMapItem(
        out: StringBuilder,
        item: OutMap,
        itemPad: String,
        indent: Int,
    ) {
        val inner = StringBuilder()
        writeMap(inner, item, indent + INDENT)
        val lines = inner.toString().split("\n")
        out
            .append(itemPad)
            .append("- ")
            .append(lines.first().trimStart())
            .append('\n')
        lines.drop(1).filter { it.isNotEmpty() }.forEach { out.append(it).append('\n') }
    }

    private fun inline(
        value: YamlOut,
        flow: Boolean,
    ): String =
        when (value) {
            is OutRaw -> value.text
            is OutString -> scalar(value.value, flow)
            is OutList -> "[" + value.items.joinToString(", ") { inline(it, true) } + "]"
            is OutMap -> "{" + value.entries.joinToString(", ") { (k, v) -> "$k: ${inline(v, true)}" } + "}"
        }

    /** [text] as a single-line scalar: plain when it reads back the same, else double-quoted. */
    fun scalar(
        text: String,
        flow: Boolean,
    ): String = if (needsQuotes(text, flow)) quote(text) else text

    private fun isBlockSafe(text: String): Boolean =
        text.isNotEmpty() &&
            !text.first().isWhitespace() &&
            !text.endsWith("\n\n") &&
            text.none { isControl(it) && it != '\n' } &&
            text.lines().none { it.endsWith(" ") && it.isBlank() }

    private fun isControl(c: Char): Boolean =
        c.code < CONTROL_LIMIT || c.code == DELETE || c.code == NEXT_LINE || c.code == LINE_SEPARATOR ||
            c.code == PARAGRAPH_SEPARATOR

    private fun needsQuotes(
        text: String,
        flow: Boolean,
    ): Boolean {
        val first = text.firstOrNull() ?: return true
        val special = if (flow) INDICATORS + FLOW_INDICATORS else INDICATORS
        return text != text.trim() ||
            text.any { isControl(it) } ||
            first in special ||
            (first in "-?:" && (text.length == 1 || text[1] == ' ')) ||
            text.contains(": ") ||
            text.contains(" #") ||
            text.endsWith(":") ||
            (flow && text.any { it in FLOW_INDICATORS }) ||
            text.startsWith("---") ||
            text.startsWith("...") ||
            looksLikeOtherType(text)
    }

    private fun looksLikeOtherType(text: String): Boolean {
        val lower = text.lowercase()
        return lower in RESERVED ||
            (NUMBER.matches(text) && text.any { it.isDigit() }) ||
            DATE.matches(text) ||
            lower.startsWith("0x") ||
            lower.startsWith("0o") ||
            lower.startsWith(".inf") ||
            lower.startsWith("-.inf") ||
            lower.startsWith(".nan")
    }

    private fun quote(text: String): String =
        buildString {
            append('"')
            for (c in text) {
                when {
                    c == '\\' -> append("\\\\")
                    c == '"' -> append("\\\"")
                    c == '\n' -> append("\\n")
                    c == '\t' -> append("\\t")
                    c == '\r' -> append("\\r")
                    isControl(c) -> append("\\u").append(c.code.toString(HEX_RADIX).padStart(HEX_DIGITS, '0'))
                    else -> append(c)
                }
            }
            append('"')
        }

    private const val HEX_RADIX = 16
    private const val HEX_DIGITS = 4
}
