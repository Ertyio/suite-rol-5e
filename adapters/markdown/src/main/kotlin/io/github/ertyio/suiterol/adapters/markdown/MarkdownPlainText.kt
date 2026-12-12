// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.markdown

import io.github.ertyio.suiterol.features.search.domain.AliasMarks
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.parser.Parser
import io.github.ertyio.suiterol.features.information.application.PlainText as InformationPlainText
import io.github.ertyio.suiterol.features.search.application.PlainText as SearchPlainText

/**
 * Converts Markdown to plain text with commonmark (spec 006 FR-018).
 *
 * Emphasis, heading and list markers are dropped and a link keeps its text. Every line break is kept: soft and
 * hard breaks, and the end of each paragraph, heading and list item, become a newline. Raw HTML is never
 * interpreted: its tags come out as their literal text. A mention token `@[Name](entity:<uuid>)` comes out as its name
 * (spec 007 FR-009). An alias mark `[text]{.alias}` comes out as its text, bold inside included (spec 017 plan 2.6).
 * It implements the `PlainText` port of `search` and that of
 * `information` (a feature never imports another, so each declares its own).
 */
class MarkdownPlainText :
    SearchPlainText,
    InformationPlainText {
    private val parser = Parser.builder().build()

    override fun convert(markdown: String): String {
        if (markdown.isEmpty()) return ""
        val out = StringBuilder()
        render(parser.parse(AliasMarks.unmark(markdown)), out)
        return out.toString().trimEnd('\n')
    }

    /**
     * The plain text of each outermost strong-emphasis span (`**…**`, `__…__`), one per line, a mention as its
     * name (spec 007 FR-016); nothing inside code or raw HTML counts.
     */
    override fun emphasis(markdown: String): String {
        if (markdown.isEmpty()) return ""
        val spans = mutableListOf<String>()
        collectStrong(parser.parse(AliasMarks.unmark(markdown)), spans)
        return spans.joinToString("\n")
    }

    private fun collectStrong(
        node: Node,
        spans: MutableList<String>,
    ) {
        var child = node.firstChild
        while (child != null) {
            if (child is StrongEmphasis) {
                val out = StringBuilder()
                renderChildren(child, out)
                out
                    .toString()
                    .trim()
                    .takeIf { it.isNotEmpty() }
                    ?.let(spans::add)
            } else {
                collectStrong(child, spans)
            }
            child = child.next
        }
    }

    private fun render(
        node: Node,
        out: StringBuilder,
    ) {
        when (node) {
            is Text -> out.append(node.literal)
            is Code -> out.append(node.literal)
            is HtmlInline -> out.append(node.literal)
            is SoftLineBreak, is HardLineBreak -> out.append('\n')
            is Link -> renderLink(node, out)
            is HtmlBlock -> literalBlock(node.literal, out)
            is FencedCodeBlock -> literalBlock(node.literal, out)
            is IndentedCodeBlock -> literalBlock(node.literal, out)
            else -> renderChildren(node, out)
        }
    }

    /** A mention (`@[Name](entity:<uuid>)`) comes out as its name, without the `@` just before it (spec 007 FR-009). */
    private fun renderLink(
        node: Link,
        out: StringBuilder,
    ) {
        val atSign = (node.previous as? Text)?.literal?.endsWith('@') == true && out.endsWith('@')
        if (node.destination.startsWith(MENTION_SCHEME) && atSign) out.setLength(out.length - 1)
        renderChildren(node, out)
    }

    private fun renderChildren(
        node: Node,
        out: StringBuilder,
    ) {
        val isBlock = node.isBlockContainer()
        if (isBlock) endLine(out)
        var child = node.firstChild
        while (child != null) {
            render(child, out)
            child = child.next
        }
        if (isBlock) endLine(out)
    }

    private fun literalBlock(
        literal: String,
        out: StringBuilder,
    ) {
        endLine(out)
        out.append(literal.trimEnd('\n'))
        endLine(out)
    }

    private fun endLine(out: StringBuilder) {
        if (out.isNotEmpty() && out.last() != '\n') out.append('\n')
    }
}

private const val MENTION_SCHEME = "entity:"

/** Blocks that end a line: everything except the document root and the inline containers (emphasis, links). */
private fun Node.isBlockContainer(): Boolean =
    this is Paragraph ||
        this is Heading ||
        this is ListItem ||
        this is BulletList ||
        this is OrderedList
