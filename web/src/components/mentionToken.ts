// SPDX-License-Identifier: AGPL-3.0-or-later
import type { MarkdownToken } from "@tiptap/core";

/**
 * The stored form of a mention, `@[Name](entity:<uuid>)` (ADR-0009). In the name, `\`, `[` and `]` are escaped with
 * a backslash, as the backend does (`MentionTokens`). A label is always shown as text, never as HTML (NFR-007).
 */
const TOKEN_AT_START =
  /^@\[((?:[^\\[\]]|\\[\\[\]])*)\]\(entity:([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})\)/i;

export function escapeMentionLabel(label: string): string {
  return label.replace(/[\\[\]]/g, "\\$&");
}

export function unescapeMentionLabel(escaped: string): string {
  return escaped.replace(/\\([\\[\]])/g, "$1");
}

/** The token that stores a mention of `id` shown as `label`. */
export function mentionToken(id: string, label: string): string {
  return `@[${escapeMentionLabel(label)}](entity:${id})`;
}

/** The Markdown tokenizer of the `mention` node: it runs before the one for links, so a token is never a link. */
export const mentionMarkdownTokenizer = {
  name: "mention",
  level: "inline" as const,
  start: (src: string) => src.indexOf("@["),
  tokenize: (src: string): MarkdownToken | undefined => {
    const match = TOKEN_AT_START.exec(src);
    if (!match) return undefined;
    return {
      type: "mention",
      raw: match[0],
      attributes: { id: match[2]!, label: unescapeMentionLabel(match[1]!) },
    };
  },
};
