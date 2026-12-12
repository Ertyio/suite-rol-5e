// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.domain

import kotlin.uuid.Uuid

/** A mention found in a text: `@[name](entity:id)`, from [start] (inclusive) to [end] (exclusive). */
data class MentionToken(
    val name: String,
    val id: Uuid,
    val start: Int,
    val end: Int,
    /** True for an own-text mention (`?own`, spec 017 FR-009): its [name] is the text the user chose. */
    val ownText: Boolean = false,
)

/**
 * The stored form of a mention, `@[Name](entity:<uuid>)` (ADR-0009, spec 007 FR-003): pure functions to find, write
 * and rewrite tokens in Markdown.
 *
 * In the name, `[`, `]` and `\` are escaped with a backslash, so Markdown never reads an unbalanced bracket.
 * A token is malformed, and stays as ordinary text, when its
 * id is not a UUID, its name is empty or spans lines, or it is not closed. Nothing here knows Markdown: a token
 * inside a code span is still a token.
 */
object MentionTokens {
    private const val OPEN = "@["
    private const val MIDDLE = "](entity:"
    private const val OWN_MARK = "?own"

    /**
     * The token of the entity [id] with the name [name]. An [ownText] token carries `?own` and is never rewritten
     * by a save or a rename (spec 017 FR-009, FR-012).
     */
    fun render(
        name: String,
        id: Uuid,
        ownText: Boolean = false,
    ): String = "$OPEN${escape(name)}$MIDDLE$id${if (ownText) OWN_MARK else ""})"

    /** The name as it appears inside a token: `\`, `[` and `]` escaped. */
    fun escape(name: String): String =
        buildString {
            for (c in name) {
                if (c == '\\' || c == '[' || c == ']') append('\\')
                append(c)
            }
        }

    /** Every well-formed token of [text], in order. */
    fun parse(text: String): List<MentionToken> {
        val tokens = mutableListOf<MentionToken>()
        var from = text.indexOf(OPEN)
        while (from >= 0) {
            val token = tokenAt(text, from)
            if (token != null) {
                tokens += token
                from = text.indexOf(OPEN, token.end)
            } else {
                from = text.indexOf(OPEN, from + 1)
            }
        }
        return tokens
    }

    /**
     * Rewrites every token of [text]: [transform] gets it and returns its replacement, or null to leave the token
     * as it is. Returns the same string when nothing changes.
     */
    fun rewrite(
        text: String,
        transform: (MentionToken) -> String?,
    ): String {
        val tokens = parse(text)
        if (tokens.isEmpty()) return text
        val out = StringBuilder()
        var last = 0
        for (token in tokens) {
            val replacement = transform(token) ?: continue
            out.append(text, last, token.start).append(replacement)
            last = token.end
        }
        return out.append(text, last, text.length).toString()
    }

    /** [text] with every token of the entity [id] replaced by its stored name as plain text. */
    fun toPlainText(
        text: String,
        id: Uuid,
    ): String = rewrite(text) { if (it.id == id) it.name else null }

    private fun tokenAt(
        text: String,
        start: Int,
    ): MentionToken? {
        val (name, nameEnd) = readName(text, start + OPEN.length) ?: return null
        val idStart = nameEnd + MIDDLE.length
        val idEnd = idStart + UUID_LENGTH
        val own = text.startsWith(OWN_MARK, idEnd)
        val close = if (own) idEnd + OWN_MARK.length else idEnd
        val closed = text.startsWith(MIDDLE, nameEnd) && close < text.length && text[close] == ')'
        val id = if (closed) runCatching { Uuid.parse(text.substring(idStart, idEnd)) }.getOrNull() else null
        return id?.let { MentionToken(name, it, start, close + 1, own) }
    }

    /** The unescaped name that starts at [from] and the index of the `]` that ends it; null when there is none. */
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

    private const val UUID_LENGTH = 36
    private const val ESCAPED = "\\[]"
}
