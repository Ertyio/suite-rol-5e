// SPDX-License-Identifier: AGPL-3.0-or-later
import { describe, expect, it } from "vitest";
import { readRelation, readingText, similarLabel, textKey, type Relation } from "./relationText";
import { typedRelationFor } from "./typedRelation";

const elira = { id: "e", type: "NPC" as const, name: "Elira" };
const varo = { id: "v", type: "NPC" as const, name: "Varo" };
const relation: Relation = {
  id: "r",
  source: elira,
  target: varo,
  label: "hermana de",
  inverseLabel: "hermano de",
  categories: [],
  validity: "UNSPECIFIED",
  draft: false,
  highlighted: false,
  createdAt: "x",
  updatedAt: "x",
};

describe("how a relation reads (spec 010 'Line of a row')", () => {
  it("shows both ends and the direction when nothing is filtered", () => {
    expect(readingText(readRelation(relation, undefined))).toBe("Elira — hermana de → Varo");
  });

  it("starts with its source and its label when that is the filtered entity", () => {
    expect(readingText(readRelation(relation, "e"))).toBe("Elira — hermana de → Varo");
  });

  it("starts with its target and the inverse label when that is the filtered entity", () => {
    expect(readingText(readRelation(relation, "v"))).toBe("Varo — hermano de → Elira");
  });

  it("keeps its stored direction from its target when it has no inverse label", () => {
    expect(readingText(readRelation({ ...relation, inverseLabel: null }, "v"))).toBe(
      "Elira — hermana de → Varo",
    );
  });

  it("falls back to the stored direction when the filtered entity is neither end", () => {
    expect(readingText(readRelation(relation, "other"))).toBe("Elira — hermana de → Varo");
  });
});

describe("typed relation names", () => {
  it("compares ignoring case and accents", () => {
    expect(textKey("  Miembro DE ")).toBe("miembro de");
    expect(textKey("Árbol")).toBe("arbol");
  });

  it.each([
    ["miembro de", "NPC", "ORGANIZATION", "member"],
    ["Miembro de", "PC", "ORGANIZATION", "member"],
    ["frecuenta", "NPC", "LOCATION", "frequents"],
    ["FRECUENTA", "NPC", "LOCATION", "frequents"],
    ["conoce", "PC", "LOCATION", "knows"],
    ["opera en", "ORGANIZATION", "LOCATION", "operates"],
    ["Opera  en", "ORGANIZATION", "LOCATION", null],
  ])("%s from %s to %s is %s", (label, source, target, expected) => {
    expect(typedRelationFor(label, source, target)).toBe(expected);
  });

  it.each([
    ["miembro de", "ORGANIZATION", "NPC"],
    ["miembro de", "NPC", "LOCATION"],
    ["miembro de", "LOCATION", "ORGANIZATION"],
    ["frecuenta", "PC", "LOCATION"],
    ["frecuenta", "LOCATION", "NPC"],
    ["conoce", "NPC", "LOCATION"],
    ["conoce", "LOCATION", "PC"],
    ["opera en", "LOCATION", "ORGANIZATION"],
    ["opera en", "NPC", "LOCATION"],
    ["dentro de", "LOCATION", "LOCATION"],
    ["hermana de", "NPC", "NPC"],
  ])("%s from %s to %s offers nothing", (label, source, target) => {
    expect(typedRelationFor(label, source, target)).toBeNull();
  });
});

describe("similarLabel (FR-020)", () => {
  const end = (id: string) => ({ id, type: "NPC", name: id }) as never;
  const rel = (id: string, source: string, target: string, label: string, inverse: string | null) =>
    ({ id, source: end(source), target: end(target), label, inverseLabel: inverse }) as never;
  const hermana = rel("r1", "e", "v", "hermana de", "hermano de");

  it("finds a text that contains the label or is contained in it, ignoring case and accents", () => {
    expect(similarLabel([hermana], "e", "Hérmana")).toBe("hermana de");
    expect(similarLabel([hermana], "e", "hermana de mi madre")).toBe("hermana de");
  });

  it("reads the existing text from 'Desde'", () => {
    expect(similarLabel([hermana], "v", "hermano")).toBe("hermano de");
    expect(similarLabel([rel("r2", "e", "v", "rival de", null)], "v", "rival")).toBe("rival de");
  });

  it("ignores an equal text, another text and the relation itself", () => {
    expect(similarLabel([hermana], "e", "HERMANA DE")).toBeNull();
    expect(similarLabel([hermana], "e", "rival de")).toBeNull();
    expect(similarLabel([hermana], "e", "hermana", "r1")).toBeNull();
    expect(similarLabel([hermana], "e", "  ")).toBeNull();
  });
});
