// SPDX-License-Identifier: AGPL-3.0-or-later
import Link from "@tiptap/extension-link";
import { Markdown, MarkdownManager } from "@tiptap/markdown";
import type { Extensions } from "@tiptap/react";
import StarterKit from "@tiptap/starter-kit";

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
    .replace(/\n+$/, "");
}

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

export function createRichTextExtensions(): Extensions {
  configureMarkdownParser();
  return [
    StarterKit.configure({
      heading: { levels: [2, 3] },
      blockquote: false,
      code: false,
      codeBlock: false,
      horizontalRule: false,
      strike: false,
      underline: false,
      link: false,
    }),
    SafeLink,
    Markdown,
  ];
}
