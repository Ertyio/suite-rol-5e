// SPDX-License-Identifier: AGPL-3.0-or-later
import Link from "@tiptap/extension-link";
import Paragraph from "@tiptap/extension-paragraph";
import { Markdown, MarkdownManager } from "@tiptap/markdown";
import type { Extensions } from "@tiptap/react";
import StarterKit from "@tiptap/starter-kit";
import { AliasMark } from "./aliasMark";
import { createMention, type MentionContext } from "./mentionExtension";

/** The only link schemes the editor follows (NFR-007). Anything else is shown as plain text. */
const ALLOWED_PROTOCOLS = /^(https?|mailto):/i;

export function isAllowedLink(url: string): boolean {
  return ALLOWED_PROTOCOLS.test(url.trim());
}

let markdownConfigured = false;

/**
 * Configures the Markdown parser shared by every editor (NFR-007, FR-015):
 * - single line breaks are breaks (existing plain texts keep their lines);
 * - raw HTML is never parsed: `<script>` stays the text `<script>`;
 * - syntax the editor cannot show (bare URLs, `~~strike~~`) stays text instead of changing on a save.
 */
function configureMarkdownParser() {
  if (markdownConfigured) return;
  markdownConfigured = true;
  // `@tiptap/markdown` parses with the shared `marked` singleton, so configuring it through any manager configures
  // every editor. The NFR-007 tests fail if a library update breaks this (review F5).
  const marked = new MarkdownManager({ extensions: [] }).instance;
  marked.use({
    breaks: true,
    tokenizer: {
      html: () => undefined,
      tag: () => undefined,
      url: () => undefined,
      del: () => undefined,
    },
  });
}

/**
 * Turns the serializer output into the text that is saved:
 * - `&` is saved as itself, unless it would read back as an entity (`&copy;` stays `&amp;copy;`);
 * - a hard break is written as a plain `\n` (the serializer writes two spaces first), which the parser reads back
 *   as the same break, so a text with single line breaks comes back as it was typed;
 * - `<` and `>` are not escaped, since raw HTML is read as text anyway (an angle-bracket autolink is kept escaped
 *   so that it never becomes a link);
 * - the empty paragraph the editor keeps after a last list or heading is not part of the text.
 */
export function toStoredMarkdown(markdown: string): string {
  return markdown
    .replace(/ {2}\n/g, "\n")
    .replace(/&lt;(?![a-z][a-z0-9+.-]*:[^\s]*?&gt;)/gi, "<")
    .replace(/&gt;/g, ">")
    .replace(/&amp;(?![a-z0-9]+;|#[0-9]+;|#x[0-9a-f]+;)/gi, "&")
    .replace(/\n+$/, "");
}

/** A block marker at the start of a line, which the parser would read as a heading, quote or list (review F1). */
const BLOCK_MARKER = /^( {0,3})(#{1,6}(?=\s|$)|>|&gt;|[-+*](?=\s)|\d{1,9}[.)](?=\s))/;

/** Escapes the block marker of a line typed as plain text, so that it is read back as the same text. */
export function escapeBlockMarker(line: string): string {
  return line.replace(BLOCK_MARKER, (_, indent: string, marker: string) =>
    /^\d/.test(marker)
      ? `${indent}${marker.slice(0, -1)}\\${marker.slice(-1)}`
      : `${indent}\\${marker}`,
  );
}

/** A paragraph whose lines never start a heading, quote or list when the text is opened again (review F1). */
const PlainParagraph = Paragraph.extend({
  renderMarkdown(node, helpers, context) {
    const rendered = this.parent?.(node, helpers, context) ?? "";
    return rendered.split("\n").map(escapeBlockMarker).join("\n");
  },
});

/** A link whose address is not allowed is read as its visible text, never as a link. */
const SafeLink = Link.extend({
  parseMarkdown: (token, helpers) => {
    const content = helpers.parseInline(token.tokens ?? []);
    return isAllowedLink(token.href ?? "")
      ? helpers.applyMark("link", content, { href: token.href, title: token.title ?? null })
      : content;
  },
}).configure({
  openOnClick: false,
  autolink: false,
  linkOnPaste: true,
  protocols: ["mailto"],
  isAllowedUri: (url) => isAllowedLink(url),
  HTMLAttributes: { target: "_blank", rel: "noopener noreferrer" },
});

/**
 * The extensions of every rich text field. `mentions` makes the `@` suggestion and the opening of a mention work;
 * without it, tokens are still read and written as mentions.
 */
export function createRichTextExtensions(mentions?: MentionContext): Extensions {
  configureMarkdownParser();
  return [
    StarterKit.configure({
      paragraph: false,
      heading: { levels: [2, 3] },
      blockquote: false,
      code: false,
      codeBlock: false,
      horizontalRule: false,
      strike: false,
      underline: false,
      link: false,
    }),
    PlainParagraph,
    AliasMark,
    SafeLink,
    createMention(mentions),
    Markdown,
  ];
}
