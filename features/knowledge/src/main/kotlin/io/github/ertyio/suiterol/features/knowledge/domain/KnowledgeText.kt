// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.knowledge.domain

import kotlin.uuid.Uuid

/**
 * Comparison of the texts of common knowledge blocks and copies (spec 008 FR-015, plan 008 section 1).
 *
 * A mention is stored as `@[Name](entity:<uuid>)` (ADR-0009). The grammar is the one of `features/links`, which
 * `knowledge` may not import (ADR-0002), so this object reads it again: in the name, `[`, `]` and `\` are escaped
 * with a backslash; a token is malformed, and stays as ordinary text, when its id is not a UUID, its name is empty
 * or spans lines, or it is not closed.
 */
object KnowledgeText {
    private const val OPEN = "@["
    private const val MIDDLE = "](entity:"
    private const val UUID_LENGTH = 36
    private const val ESCAPED = "\\[]"

    /**
     * True when [a] and [b] are the same knowledge: equal once every mention token is reduced to its id, so a
     * renamed entity does not change the knowledge. A token whose entity no longer exists is plain text, so a text
     * that lost its token differs.
     */
    fun sameKnowledge(
        a: String,
        b: String,
    ): Boolean = reduced(a) == reduced(b)

    /** [text] with every well-formed token `@[Name](entity:id)` replaced by `@(entity:id)`. */
    fun reduced(text: String): String {
        val out = StringBuilder()
        var last = 0
        var from = text.indexOf(OPEN)
        while (from >= 0) {
            val token = tokenAt(text, from)
            if (token == null) {
                from = text.indexOf(OPEN, from + 1)
            } else {
                out
                    .append(text, last, from)
                    .append("@(entity:")
                    .append(token.id)
                    .append(')')
                last = token.end
                from = text.indexOf(OPEN, last)
            }
        }
        return out.append(text, last, text.length).toString()
    }

    /**
     * Spec 008 FR-018: [text] with every well-formed token showing the current name of its entity, from [nameOf], or
     * its stored name as plain text when [nameOf] gives null (the entity no longer exists). The stored copy is not
     * changed: this is applied when a copy is read.
     */
    fun withCurrentNames(
        text: String,
        nameOf: (Uuid) -> String?,
    ): String {
        val out = StringBuilder()
        var last = 0
        var from = text.indexOf(OPEN)
        while (from >= 0) {
            val token = tokenAt(text, from)
            if (token == null) {
                from = text.indexOf(OPEN, from + 1)
            } else {
                val current = nameOf(token.id)
                out.append(text, last, from)
                if (current == null) {
                    out.append(token.name)
                } else {
                    out
                        .append(OPEN)
                        .append(escape(current))
                        .append(MIDDLE)
                        .append(token.id)
                        .append(')')
                }
                last = token.end
                from = text.indexOf(OPEN, last)
            }
        }
        return out.append(text, last, text.length).toString()
    }

    /** The name as it appears inside a token: `\`, `[` and `]` escaped. */
    private fun escape(name: String): String =
        buildString {
            for (c in name) {
                if (c in ESCAPED) append('\\')
                append(c)
            }
        }

    /** A well-formed token: its entity id, its unescaped name and its end (exclusive). */
    private class Token(
        val id: Uuid,
        val name: String,
        val end: Int,
    )

    /** The token that starts at [start], or null when it is malformed. */
    private fun tokenAt(
        text: String,
        start: Int,
    ): Token? {
        val nameStart = start + OPEN.length
        val nameEnd = nameEnd(text, nameStart) ?: return null
        val idStart = nameEnd + MIDDLE.length
        val idEnd = idStart + UUID_LENGTH
        val closed = text.startsWith(MIDDLE, nameEnd) && idEnd < text.length && text[idEnd] == ')'
        val id = if (closed) runCatching { Uuid.parse(text.substring(idStart, idEnd)) }.getOrNull() else null
        return id?.let { Token(it, unescape(text.substring(nameStart, nameEnd)), idEnd + 1) }
    }

    private fun unescape(name: String): String =
        buildString {
            var i = 0
            while (i < name.length) {
                if (name[i] == '\\' && i + 1 < name.length && name[i + 1] in ESCAPED) i++
                append(name[i])
                i++
            }
        }

    /** The index of the `]` that ends the name that starts at [from]; null when the name is empty or not closed. */
    private fun nameEnd(
        text: String,
        from: Int,
    ): Int? {
        var length = 0
        var i = from
        while (i < text.length && text[i] != ']') {
            val c = text[i]
            if (c == '\n' || c == '\r') return null
            if (c == '\\' && i + 1 < text.length && text[i + 1] in ESCAPED) i++
            length++
            i++
        }
        return if (i < text.length && length > 0) i else null
    }
}
