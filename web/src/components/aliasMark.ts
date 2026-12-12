// SPDX-License-Identifier: AGPL-3.0-or-later
import { Mark, type MarkdownToken } from "@tiptap/core";
import { i18n } from "../app/i18n";

const SUFFIX = "{.alias}";

/**
 * The length of the alias span at the start of `src`, `[<content>]{.alias}`, or 0 when it does not start with one.
 * Inside the span, `\` escapes the next character and brackets must balance (a link inside keeps its own brackets).
 */
export function aliasSpanLength(src: string): number {
  if (src[0] !== "[") return 0;
  let depth = 0;
  for (let i = 0; i < src.length; i++) {
    const char = src[i];
    if (char === "\\") {
      i++;
    } else if (char === "[") {
      depth++;
    } else if (char === "]") {
      depth--;
      if (depth === 0) return src.startsWith(SUFFIX, i + 1) ? i + 1 + SUFFIX.length : 0;
    } else if (char === "\n") {
      return 0; // an alias lives inside one paragraph line (plan 017 §2.1)
    }
  }
  return 0;
}

/**
 * The `alias` mark (spec 017 FR-001, FR-002): another name of the entity, written `[<alias>]{.alias}`. The span is
 * read before any link, so `[x]{.alias}` is never a link; a literal one typed as text is saved escaped and stays text.
 * Its content may hold bold; a blank span is not an alias (FR-003) and stays as the text it is.
 */
export const AliasMark = Mark.create({
  name: "alias",
  // Written before bold and italic, so the alias is the outer mark: `[**x**]{.alias}`.
  priority: 1100,
  inclusive: false,
  parseHTML() {
    return [{ tag: "span[data-alias]" }];
  },
  renderHTML() {
    const label = i18n.t("richText.alias.mark");
    return [
      "span",
      {
        "data-alias": "true",
        title: label,
        "aria-description": label,
        style: "text-decoration-line: underline; text-decoration-style: dotted;",
      },
      0,
    ];
  },
  addCommands() {
    return {
      toggleAlias:
        () =>
        ({ commands }) =>
          commands.toggleMark(this.name),
    };
  },
  markdownTokenizer: {
    name: "alias",
    level: "inline",
    start: (src: string) => src.indexOf("["),
    tokenize: (src: string, _tokens: MarkdownToken[], helpers): MarkdownToken | undefined => {
      const length = aliasSpanLength(src);
      if (length === 0) return undefined;
      const inner = src.slice(1, length - SUFFIX.length - 1);
      if (inner.trim() === "") return undefined;
      return { type: "alias", raw: src.slice(0, length), tokens: helpers.inlineTokens(inner) };
    },
  },
  parseMarkdown: (token, helpers) =>
    helpers.applyMark("alias", helpers.parseInline(token.tokens ?? [])),
  renderMarkdown: (node, helpers) => `[${helpers.renderChildren(node)}]${SUFFIX}`,
});

declare module "@tiptap/core" {
  interface Commands<ReturnType> {
    alias: {
      /** Marks the selection as an alias, or takes the mark off when all of it is one. */
      toggleAlias: () => ReturnType;
    };
  }
}
