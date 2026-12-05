// SPDX-License-Identifier: AGPL-3.0-or-later
import { Editor } from "@tiptap/core";
import { afterEach, describe, expect, it } from "vitest";
import { createRichTextExtensions, toStoredMarkdown } from "./richTextExtensions";

/**
 * Review F1 (spec 006): a text typed in the editor must come back unchanged after it is saved and opened again.
 * The editor runs headless with the extensions of `RichTextEditor`.
 */
const editors: Editor[] = [];

function editorWithParagraph(text: string): Editor {
  const editor = new Editor({
    extensions: createRichTextExtensions(),
    content: { type: "doc", content: [{ type: "paragraph", content: [{ type: "text", text }] }] },
  });
  editors.push(editor);
  return editor;
}

function reopened(stored: string): Editor {
  const editor = new Editor({
    extensions: createRichTextExtensions(),
    content: stored,
    contentType: "markdown",
  });
  editors.push(editor);
  return editor;
}

afterEach(() => editors.splice(0).forEach((editor) => editor.destroy()));

describe("typed text round trip", () => {
  it.each(["> nota del DM", "# no es un título", "A & B", "1. no es una lista", "- tampoco"])(
    "keeps the typed paragraph %j as text",
    (typed) => {
      const stored = toStoredMarkdown(editorWithParagraph(typed).getMarkdown());
      const again = reopened(stored);
      expect(again.getText()).toBe(typed);
      expect(again.getJSON().content?.[0]?.type).toBe("paragraph");
      expect(toStoredMarkdown(again.getMarkdown())).toBe(stored);
    },
  );

  it("stores an ampersand as itself", () => {
    expect(toStoredMarkdown(editorWithParagraph("A & B").getMarkdown())).toBe("A & B");
  });

  it("keeps an entity-like text as typed", () => {
    const stored = toStoredMarkdown(editorWithParagraph("&copy; no es ©").getMarkdown());
    expect(reopened(stored).getText()).toBe("&copy; no es ©");
  });

  it("escapes a marker on a later line of the same paragraph", () => {
    const editor = new Editor({
      extensions: createRichTextExtensions(),
      content: {
        type: "doc",
        content: [
          {
            type: "paragraph",
            content: [
              { type: "text", text: "Primera línea" },
              { type: "hardBreak" },
              { type: "text", text: "# segunda" },
            ],
          },
        ],
      },
    });
    editors.push(editor);
    const again = reopened(toStoredMarkdown(editor.getMarkdown()));
    expect(again.getJSON().content).toHaveLength(1);
    expect(again.getText()).toContain("# segunda");
  });
});
