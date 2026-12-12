// SPDX-License-Identifier: AGPL-3.0-or-later
// Detekt thresholds are tuned for application code; this file is a format table or a parser.
@file:Suppress("CyclomaticComplexMethod", "ReturnCount", "TooManyFunctions")

package io.github.ertyio.suiterol.features.portability.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import kotlin.uuid.Uuid

/** An inline Markdown link `[label](destination)` of a text, from [start] (inclusive) to [end] (exclusive). */
data class InlineLink(
    val label: String,
    val destination: String,
    val start: Int,
    val end: Int,
)

/** An entity of the package as a mention shows it: its current [name] and the [path] of its file. */
data class MentionTarget(
    val name: String,
    val path: String,
)

/** An entity of the package by [ref], with the [name] a token carries. */
data class NamedEntity(
    val ref: EntityRef,
    val name: String,
)

/** What a link destination of a text points at, on import. */
sealed interface LinkLookup {
    /** An entity file of the package. */
    data class Found(
        val entity: NamedEntity,
    ) : LinkLookup

    /** A path in an entity folder with no file in the package. */
    data object Absent : LinkLookup

    /** Anything else: a web address, a file outside the entity folders, an anchor. */
    data object Other : LinkLookup
}

/** A text read from a file after its links became tokens, with the warnings found (offsets are line offsets). */
data class ImportedText(
    val markdown: String,
    val warnings: List<TextWarning>,
)

/** A warning of a text: the 0-based line [lineOffset] of the text where it was found. */
data class TextWarning(
    val lineOffset: Int,
    val message: String,
)

/** How a text of a file resolves what it links to, on import. */
class LinkResolver(
    val self: EntityRef?,
    val byId: (Uuid) -> NamedEntity?,
    val byDestination: (String) -> LinkLookup,
)

/**
 * Mentions as links (spec 013 FR-009, FR-018). Export: each well-formed token becomes `[current name](relative path)`,
 * or its name as plain text when the entity is not exported. Import: a link to an entity file or to `entity:<uuid>` of
 * the package becomes the canonical token; any other link stays as written.
 */
object InlineLinks {
    private const val ENTITY_SCHEME = "entity:"

    /** The link that starts at [start] of [text] (at a `[`), or null when it is not a well-formed inline link. */
    fun linkAt(
        text: String,
        start: Int,
    ): InlineLink? {
        val labelEnd = labelEnd(text, start) ?: return null
        if (labelEnd + 1 >= text.length || text[labelEnd + 1] != '(') return null
        val (destination, end) = destinationAt(text, labelEnd + 2) ?: return null
        return InlineLink(text.substring(start + 1, labelEnd), destination, start, end)
    }

    /** [text] with every token written as a link from the file [from]; [lookup] finds the entity of a token. */
    fun export(
        text: String,
        from: String,
        lookup: (Uuid) -> MentionTarget?,
    ): String =
        replaceTokens(text) { token ->
            lookup(token.id)?.let { link(it, from, if (token.ownText) token.name else it.name) } ?: token.name
        }

    /**
     * The link to [target] written in the file [from]; its [text] is the name unless the mention shows another one
     * (spec 017 FR-016: the text of the link is the text the mention shows, whatever its kind).
     */
    fun link(
        target: MentionTarget,
        from: String,
        text: String = target.name,
    ): String =
        "[${StoredMentions.escape(text)}](${PackagePaths.destination(PackagePaths.relative(from, target.path))})"

    /** [text] read from a file: links and tokens become canonical tokens as [resolver] says. */
    fun import(
        text: String,
        resolver: LinkResolver,
    ): ImportedText {
        val out = StringBuilder()
        val warnings = mutableListOf<TextWarning>()
        var i = 0
        while (i < text.length) {
            val step = stepAt(text, i, resolver)
            if (step == null) {
                out.append(text[i])
                i++
            } else {
                out.append(step.replacement)
                step.warning?.let { warnings += TextWarning(lineOffset(text, i), it) }
                i = step.end
            }
        }
        return ImportedText(out.toString(), warnings)
    }

    private class Step(
        val replacement: String,
        val end: Int,
        val warning: String? = null,
    )

    private fun stepAt(
        text: String,
        i: Int,
        resolver: LinkResolver,
    ): Step? {
        val token = if (text[i] == '@') StoredMentions.at(text, i) else null
        if (token != null) {
            return mention(token.name, token.id, resolver, token.end)
        }
        if (text[i] != '[' || (i > 0 && text[i - 1] == '!')) return null
        val link = linkAt(text, i) ?: return null
        val label = StoredMentions.unescape(link.label)
        val destination = link.destination
        if (destination.startsWith(ENTITY_SCHEME)) {
            val id = runCatching { Uuid.parse(destination.removePrefix(ENTITY_SCHEME).trim()) }.getOrNull()
            return id?.let { mention(label, it, resolver, link.end) }
        }
        return when (val found = resolver.byDestination(destination)) {
            is LinkLookup.Found -> {
                val replacement =
                    if (found.entity.ref ==
                        resolver.self
                    ) {
                        label
                    } else {
                        renderMention(label, found.entity.name, found.entity.ref.id)
                    }
                Step(replacement, link.end)
            }

            LinkLookup.Absent -> {
                Step(label, link.end, "no existe «$destination»; «$label» queda como texto")
            }

            LinkLookup.Other -> {
                null
            }
        }
    }

    private fun mention(
        name: String,
        id: Uuid,
        resolver: LinkResolver,
        end: Int,
    ): Step {
        val found = resolver.byId(id)
        return if (found == null) {
            Step(name, end, "la mención «$name» no existe en el paquete; queda como texto")
        } else {
            Step(renderMention(name, found.name, id), end)
        }
    }

    /**
     * The token for a link whose text is [text] to the entity [id] named [entityName] (spec 017 FR-017): it follows
     * the name when the text equals it ignoring case and accents, and shows its own text otherwise.
     */
    private fun renderMention(
        text: String,
        entityName: String,
        id: Uuid,
    ): String =
        if (NameKey.of(text) == NameKey.of(entityName)) {
            StoredMentions.render(entityName, id)
        } else {
            StoredMentions.render(text, id, ownText = true)
        }

    private fun replaceTokens(
        text: String,
        transform: (StoredMention) -> String,
    ): String {
        val tokens = StoredMentions.parse(text)
        if (tokens.isEmpty()) return text
        val out = StringBuilder()
        var last = 0
        for (token in tokens) {
            out.append(text, last, token.start).append(transform(token))
            last = token.end
        }
        return out.append(text, last, text.length).toString()
    }

    private fun lineOffset(
        text: String,
        index: Int,
    ): Int = text.take(index).count { it == '\n' }

    /** The index of the `]` that closes the label that opens at [start]; null when it is not closed on its line. */
    private fun labelEnd(
        text: String,
        start: Int,
    ): Int? {
        var depth = 0
        var i = start + 1
        while (i < text.length) {
            when (text[i]) {
                '\\' -> i++
                '\n' -> return null
                '[' -> depth++
                ']' -> if (depth == 0) return i else depth--
            }
            i++
        }
        return null
    }

    /** The destination that starts at [from] and the index after the closing `)`; null when it is not closed. */
    private fun destinationAt(
        text: String,
        from: Int,
    ): Pair<String, Int>? {
        var i = from
        while (i < text.length && text[i] == ' ') i++
        if (i < text.length && text[i] == '<') {
            val close = text.indexOf('>', i)
            if (close < 0 || text.substring(i, close).contains('\n')) return null
            var end = close + 1
            while (end < text.length && text[end] == ' ') end++
            return if (end < text.length && text[end] == ')') text.substring(i + 1, close) to end + 1 else null
        }
        var depth = 0
        val start = i
        while (i < text.length) {
            when (text[i]) {
                '\n' -> return null
                '(' -> depth++
                ')' -> if (depth == 0) return withoutTitle(text.substring(start, i)) to i + 1 else depth--
            }
            i++
        }
        return null
    }

    private fun withoutTitle(raw: String): String {
        val trimmed = raw.trim()
        val title = Regex("""^(.*?)\s+"[^"]*"$""").find(trimmed)
        return title?.groupValues?.get(1)?.trim() ?: trimmed
    }
}
