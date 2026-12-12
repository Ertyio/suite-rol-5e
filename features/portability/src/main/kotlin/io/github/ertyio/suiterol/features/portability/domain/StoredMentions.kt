// SPDX-License-Identifier: AGPL-3.0-or-later
// Detekt thresholds are tuned for application code; this file is a format table or a parser.
@file:Suppress("ReturnCount")

package io.github.ertyio.suiterol.features.portability.domain

import kotlin.uuid.Uuid

/** A mention found in a text: `@[name](entity:id)`, from [start] (inclusive) to [end] (exclusive). */
data class StoredMention(
    val name: String,
    val id: Uuid,
    val start: Int,
    val end: Int,
    /** True for an own-text mention (`?own`, spec 017 FR-009). */
    val ownText: Boolean = false,
)

/**
 * The stored form of a mention, `@[Name](entity:<uuid>)` (ADR-0009, spec 007 FR-003). The rules mirror those of
 * `features/links` (a feature never imports another): `[`, `]` and `\` in the name are escaped with `\`; a token is
 * malformed, and stays as text, when its id is not a UUID, its name is empty or spans lines, or it is not closed.
 */
object StoredMentions {
    private const val OPEN = "@["
    private const val MIDDLE = "](entity:"
    private const val OWN_MARK = "?own"
    private const val UUID_LENGTH = 36
    private const val ESCAPED = "\\[]"

    /** The token of the entity [id] with the name [name]; [ownText] adds the `?own` marker (spec 017 FR-009). */
    fun render(
        name: String,
        id: Uuid,
        ownText: Boolean = false,
    ): String = "$OPEN${escape(name)}$MIDDLE$id${if (ownText) OWN_MARK else ""})"

    /** [name] with `\`, `[` and `]` escaped. */
    fun escape(name: String): String =
        buildString {
            for (c in name) {
                if (c in ESCAPED) append('\\')
                append(c)
            }
        }

    /** [text] written in a link label or a name: the inverse of [escape]. */
    fun unescape(text: String): String =
        buildString {
            var i = 0
            while (i < text.length) {
                if (text[i] == '\\' && i + 1 < text.length && text[i + 1] in ESCAPED) i++
                append(text[i])
                i++
            }
        }

    /** The token that starts at [start] of [text], or null when there is none. */
    fun at(
        text: String,
        start: Int,
    ): StoredMention? {
        if (!text.startsWith(OPEN, start)) return null
        val (name, nameEnd) = readName(text, start + OPEN.length) ?: return null
        val idStart = nameEnd + MIDDLE.length
        val idEnd = idStart + UUID_LENGTH
        val own = text.startsWith(OWN_MARK, idEnd)
        val close = if (own) idEnd + OWN_MARK.length else idEnd
        val closed = text.startsWith(MIDDLE, nameEnd) && close < text.length && text[close] == ')'
        val id = if (closed) runCatching { Uuid.parse(text.substring(idStart, idEnd)) }.getOrNull() else null
        return id?.let { StoredMention(name, it, start, close + 1, own) }
    }

    /** Every well-formed token of [text], in order. */
    fun parse(text: String): List<StoredMention> {
        val tokens = mutableListOf<StoredMention>()
        var from = text.indexOf(OPEN)
        while (from >= 0) {
            val token = at(text, from)
            if (token != null) {
                tokens += token
                from = text.indexOf(OPEN, token.end)
            } else {
                from = text.indexOf(OPEN, from + 1)
            }
        }
        return tokens
    }

    private fun readName(
        text: String,
        from: Int,
    ): Pair<String, Int>? {
        val name = StringBuilder()
        var i = from
        while (i < text.length && text[i] != ']') {
            val c = text[i]
            if (c == '\n' || c == '\r') return null
            val escaped = c == '\\' && i + 1 < text.length && text[i + 1] in ESCAPED
            if (escaped) i++
            name.append(text[i])
            i++
        }
        return if (i < text.length && name.isNotEmpty()) name.toString() to i else null
    }
}
