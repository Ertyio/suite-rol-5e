// SPDX-License-Identifier: AGPL-3.0-or-later
import { Editor } from "@tiptap/core";
import { afterEach, describe, expect, it } from "vitest";
import { aliasSpanLength } from "./aliasMark";
import { mentionToken } from "./mentionToken";
import { createRichTextExtensions, toStoredMarkdown } from "./richTextExtensions";

/** Plan 017 §2.1 and risk 1: both new syntaxes survive a read and a save, and a literal one stays text. */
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

/** The text of each run marked as an alias, and the marks of every run, in document order. */
function aliasRuns(editor: Editor): string[] {
  const runs: string[] = [];
  editor.state.doc.descendants((node) => {
    if (node.isText && node.marks.some((mark) => mark.type.name === "alias"))
      runs.push(node.text ?? "");
  });
  return runs;
}

afterEach(() => editors.splice(0).forEach((editor) => editor.destroy()));

describe("the alias syntax", () => {
  it.each([
    [
      "a plain alias",
      "En los muelles los llaman [la Hermandad de la Sal]{.alias}. Controlan la Lonja.",
    ],
    ["an alias at the start", "[la Sal]{.alias} manda"],
    ["an alias at the end", "Le llaman [la Sal]{.alias}"],
    ["bold inside the alias", "Los llaman [**la Sal**]{.alias} hoy"],
    ["bold around part of the alias", "Los llaman [la **Sal** vieja]{.alias} hoy"],
    ["bold next to an alias, not inside", "**Lonja** y [la Sal]{.alias}"],
    ["italic inside the alias", "[*la Sal*]{.alias}"],
    ["two aliases", "[la Sal]{.alias} o [los Mercaderes]{.alias}"],
    ["an alias in a list", "- [la Sal]{.alias}\n- otro"],
    ["an alias with accents", "[la Hermandad del Ábaco]{.alias}"],
    ["a link inside the alias", "[[la Sal](https://example.com)]{.alias}"],
  ])("keeps %s as it was", (_case, stored) => {
    const editor = open(stored);
    expect(saved(editor)).toBe(stored);
    expect(saved(open(saved(editor)))).toBe(stored);
  });

  it("reads the span as an alias mark with its text, and bold inside keeps its bold", () => {
    const editor = open("Controlan la [**Lonja** vieja]{.alias} y la **Torre**");
    expect(aliasRuns(editor)).toEqual(["Lonja", " vieja"]);
    const torre: boolean[] = [];
    editor.state.doc.descendants((node) => {
      if (node.isText && node.text === "Torre")
        torre.push(node.marks.some((mark) => mark.type.name === "alias"));
    });
    expect(torre).toEqual([false]);
  });

  it("escapes ] and \\ in the content and reads them back", () => {
    const editor = open("[a \\] b \\\\ c]{.alias}");
    expect(aliasRuns(editor)).toEqual(["a ] b \\ c"]);
    expect(saved(editor)).toBe("[a \\] b \\\\ c]{.alias}");
  });

  it("saves a literal [x]{.alias} typed as text escaped, and it is not an alias when opened again", () => {
    const editor = open("");
    editor.commands.insertContent("[x]{.alias}");
    const stored = saved(editor);
    expect(stored).toBe("\\[x\\]{.alias}");
    const again = open(stored);
    expect(aliasRuns(again)).toEqual([]);
    expect(again.state.doc.textContent).toBe("[x]{.alias}");
  });

  it("does not read a blank span as an alias (FR-003)", () => {
    const editor = open("antes [ ]{.alias} después");
    expect(aliasRuns(editor)).toEqual([]);
    expect(editor.state.doc.textContent).toBe("antes [ ]{.alias} después");
  });

  it("does not write the mark of an alias left blank by an edit (review F2)", () => {
    const editor = open("Es hoy");
    editor.commands.setContent({
      type: "doc",
      content: [
        {
          type: "paragraph",
          content: [
            { type: "text", text: "Es" },
            { type: "text", text: "  ", marks: [{ type: "alias" }] },
            { type: "text", text: "hoy" },
          ],
        },
      ],
    });
    expect(saved(editor)).not.toContain("{.alias}");
  });

  it("never reads a span over several lines as an alias", () => {
    expect(aliasSpanLength("[a\nb]{.alias}")).toBe(0);
    expect(aliasSpanLength("[a]{.other}")).toBe(0);
    expect(aliasSpanLength("[a]{.alias} z")).toBe("[a]{.alias}".length);
  });

  it("keeps an ordinary link and a reference-looking text as they are", () => {
    for (const stored of ["[la guía](https://example.com)", "\\[nota\\] sin alias"]) {
      const editor = open(stored);
      expect(aliasRuns(editor)).toEqual([]);
      expect(saved(editor)).toBe(stored);
    }
  });

  it("shows an alias as text, never as HTML (NFR-003)", () => {
    const editor = open("[<img src=x onerror=alert(1)>]{.alias}");
    expect(aliasRuns(editor)).toEqual(["<img src=x onerror=alert(1)>"]);
    expect(editor.getHTML()).not.toContain("<img");
    expect(saved(editor)).toBe("[<img src=x onerror=alert(1)>]{.alias}");
  });

  it("marks the selection with the command and writes the stored span", () => {
    const editor = open("Le llaman la Sal hoy");
    editor.commands.setTextSelection({ from: 11, to: 17 });
    editor.commands.toggleAlias();
    expect(saved(editor)).toBe("Le llaman [la Sal]{.alias} hoy");
    editor.commands.toggleAlias();
    expect(saved(editor)).toBe("Le llaman la Sal hoy");
  });
});

describe("the own-text mention token", () => {
  function mentions(editor: Editor) {
    const found: { id: string; label: string; ownText: boolean }[] = [];
    editor.state.doc.descendants((node) => {
      if (node.type.name === "mention")
        found.push({
          id: node.attrs.id as string,
          label: node.attrs.label as string,
          ownText: node.attrs.ownText as boolean,
        });
    });
    return found;
  }

  it("writes ?own only for an own text", () => {
    expect(mentionToken(id, "los Mercaderes", true)).toBe(`@[los Mercaderes](entity:${id}?own)`);
    expect(mentionToken(id, "Gremio", false)).toBe(`@[Gremio](entity:${id})`);
    expect(mentionToken(id, "Gremio")).toBe(`@[Gremio](entity:${id})`);
  });

  it.each([
    ["a plain own text", "los Mercaderes"],
    ["an own text with brackets", "[los] Mercaderes"],
    ["an own text with a backslash", "los \\ Mercaderes"],
    ["an own text with HTML", "<b>los</b> Mercaderes"],
  ])("keeps %s as it was", (_case, label) => {
    const stored = `Compra a ${mentionToken(id, label, true)} hoy`;
    const editor = open(stored);
    expect(mentions(editor)).toEqual([{ id, label, ownText: true }]);
    expect(saved(editor)).toBe(stored);
  });

  it("reads a name-following token as not own, and does not turn one into the other", () => {
    const own = `a ${mentionToken(id, "los Mercaderes", true)} b`;
    const following = `a ${mentionToken(id, "Gremio de Mercaderes")} b`;
    expect(mentions(open(following))).toEqual([
      { id, label: "Gremio de Mercaderes", ownText: false },
    ]);
    expect(saved(open(following))).toBe(following);
    expect(saved(open(own))).toBe(own);
  });

  it("reads a mention next to an alias", () => {
    const stored = `${mentionToken(id, "los Mercaderes", true)} y [la Sal]{.alias}`;
    const editor = open(stored);
    expect(mentions(editor)).toHaveLength(1);
    expect(aliasRuns(editor)).toEqual(["la Sal"]);
    expect(saved(editor)).toBe(stored);
  });
});
