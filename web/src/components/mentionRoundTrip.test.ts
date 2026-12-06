// SPDX-License-Identifier: AGPL-3.0-or-later
import { Editor } from "@tiptap/core";
import { afterEach, describe, expect, it } from "vitest";
import { escapeMentionLabel, mentionToken, unescapeMentionLabel } from "./mentionToken";
import { createRichTextExtensions, toStoredMarkdown } from "./richTextExtensions";

/** Plan 007 §4: a token read from storage and written again must come back exactly as it was. */
const id = "0190a000-0000-7000-8000-0000000000a1";
const editors: Editor[] = [];

function open(stored: string): Editor {
  const editor = new Editor({
    extensions: createRichTextExtensions(),
    content: stored,
    contentType: "markdown",
  });
  editors.push(editor);
  return editor;
}

const saved = (editor: Editor) => toStoredMarkdown(editor.getMarkdown());

function mentions(editor: Editor): { id: string; label: string }[] {
  const found: { id: string; label: string }[] = [];
  editor.state.doc.descendants((node) => {
    if (node.type.name === "mention")
      found.push({ id: node.attrs.id as string, label: node.attrs.label as string });
  });
  return found;
}

afterEach(() => editors.splice(0).forEach((editor) => editor.destroy()));

describe("the mention token", () => {
  it("escapes and unescapes backslash and both brackets", () => {
    expect(escapeMentionLabel("a\\b[c]d")).toBe("a\\\\b\\[c\\]d");
    expect(unescapeMentionLabel(escapeMentionLabel("a\\b[c]d"))).toBe("a\\b[c]d");
    expect(mentionToken(id, "Elira")).toBe(`@[Elira](entity:${id})`);
  });

  it.each([
    ["a plain name", "Elira"],
    ["a name with spaces and accents", "Bahía del Faro"],
    ["a name with a closing bracket", "Elira ] Vance"],
    ["a name with an opening bracket", "Elira [ Vance"],
    ["a name with both brackets", "[Elira]"],
    ["a name with a backslash", "Elira \\ Vance"],
    ["a name with a backslash before a bracket", "Elira \\]"],
    ["a name with HTML", "<script>alert(1)</script>"],
    ["a name with markdown marks", "*Elira* _Vance_ `x`"],
    ["a name with an ampersand", "Elira & Co"],
  ])("keeps %s as it was", (_case, label) => {
    const stored = `Habla con ${mentionToken(id, label)} mañana`;
    const editor = open(stored);
    expect(mentions(editor)).toEqual([{ id, label }]);
    expect(saved(editor)).toBe(stored);
    expect(saved(open(saved(editor)))).toBe(stored);
  });

  it("keeps a token at the start of a text, between formatted text, in a list and next to an ordinary link", () => {
    const token = mentionToken(id, "Elira");
    for (const stored of [
      `${token} vigila`,
      `**negrita** ${token} *cursiva*`,
      `- ${token}\n- otro`,
      `${token} y [la guía](https://example.com)`,
    ]) {
      const editor = open(stored);
      expect(mentions(editor)).toHaveLength(1);
      expect(saved(editor)).toBe(stored);
    }
  });

  it("keeps a token inside bold text, without the bold on the mention itself", () => {
    // The Markdown parser applies a mark to text only, so a mention carries no bold of its own.
    const token = mentionToken(id, "Elira");
    const editor = open(`**negrita ${token}**`);
    expect(mentions(editor)).toEqual([{ id, label: "Elira" }]);
    expect(saved(editor)).toBe(`**negrita** ${token}`);
  });

  it("reads two tokens next to each other", () => {
    const stored = `${mentionToken(id, "Elira")}${mentionToken(id.replace("a1", "a2"), "Kael")}`;
    expect(mentions(open(stored)).map((m) => m.label)).toEqual(["Elira", "Kael"]);
    expect(saved(open(stored))).toBe(stored);
  });

  it("never turns a token into an ordinary link", () => {
    const editor = open(`@[Elira](entity:${id})`);
    expect(JSON.stringify(editor.getJSON())).not.toContain('"link"');
  });

  it("leaves a malformed token as text", () => {
    for (const stored of [
      "@[Elira](entity:no-es-un-id)",
      "@[Elira] sin destino",
      "@[Elira](https://x.org)",
    ]) {
      expect(mentions(open(stored))).toEqual([]);
    }
  });

  it("does not confuse a mention with a typed arroba", () => {
    const editor = open("Escribe a juan@example.com o @eli");
    expect(mentions(editor)).toEqual([]);
    expect(editor.getText()).toBe("Escribe a juan@example.com o @eli");
  });

  it("shows the label as text, never as HTML (NFR-007)", () => {
    const editor = open(`@[<img src=x onerror=alert(1)>](entity:${id})`);
    expect(editor.getHTML()).not.toContain("<img");
    expect(editor.getText()).toContain("<img src=x onerror=alert(1)>");
  });
});
