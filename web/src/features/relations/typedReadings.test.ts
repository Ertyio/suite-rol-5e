// SPDX-License-Identifier: AGPL-3.0-or-later
import { describe, expect, it } from "vitest";
import es from "../../i18n/es.json";
import { TYPED_KINDS, admittedKinds } from "./typedKinds";

/** The table of spec 010 section 4: each kind, its chip, its reading from the source and from the target. */
const TABLE = {
  MEMBER_OF: ["miembro de", "miembro de", "tiene como miembro", "ya es miembro de"],
  FREQUENTS: ["frecuenta", "frecuenta", "es frecuentada por", "ya frecuenta"],
  KNOWS: ["conoce", "conoce", "es conocida por", "ya conoce"],
  OPERATES_IN: ["opera en", "opera en", "tiene operando a", "ya opera en"],
  INSIDE: ["dentro de", "dentro de", "contiene", "ya está dentro de"],
  ATTITUDE_TOWARDS: ["actitud hacia", "actitud hacia", "actitud de", "ya tiene una actitud hacia"],
  ROLE: ["rol", "tiene el rol", "es rol de", "ya tiene el rol"],
  SPECIALIZES: [
    "es especialización de",
    "es especialización de",
    "tiene como especialización",
    "ya es especialización de",
  ],
  HOLDS: ["tiene", "tiene", "en manos de", "ya tiene"],
  LOCATED_IN: ["está en", "está en", "alberga", "ya está en"],
} as const;

/** The notice read from "Desde" when it is the target of the typed link (assumption of spec 010 T05). */
const ALREADY_FROM_TARGET = {
  MEMBER_OF: "ya tiene como miembro a",
  FREQUENTS: "ya es frecuentada por",
  KNOWS: "ya es conocida por",
  OPERATES_IN: "ya tiene operando a",
  INSIDE: "ya contiene a",
  ATTITUDE_TOWARDS: "ya recibe la actitud de",
  ROLE: "ya es el rol de",
  SPECIALIZES: "ya tiene como especialización a",
  HOLDS: "ya está en manos de",
  LOCATED_IN: "ya alberga a",
} as const;

describe("typed relations texts (spec 010 section 4)", () => {
  it("keeps the readings, chip names and notice sentences of the table in es.json", () => {
    expect(Object.keys(es.relations.typed).filter((key) => key === key.toUpperCase())).toEqual([
      ...TYPED_KINDS,
    ]);
    for (const kind of TYPED_KINDS) {
      const [chip, source, target, already] = TABLE[kind];
      expect(es.relations.typed[kind]).toEqual({
        chip,
        source,
        target,
        already,
        alreadyTarget: ALREADY_FROM_TARGET[kind],
      });
    }
  });

  it("has the fixed texts of the section", () => {
    expect(es.relations.list.empty).toBe("Aún no hay relaciones");
    expect(es.relations.list.noMatch).toBe("Ninguna relación cumple el filtro");
    expect(es.relations).not.toHaveProperty("typedLine");
    expect(es.relations.filters).not.toHaveProperty("typedGroup");
    expect(es.relations.kindFilter).toEqual({
      label: "Clase",
      all: "Todas",
      free: "Libres",
      typed: "De ficha",
    });
    expect(es.relations).not.toHaveProperty("editAttitude");
    expect(es.relations.row.edit).toBe("Editar");
    expect(es.relations.row.remove).toBe("×");
    expect(es.relations.attitude.value).toBe("Valor");
    expect(es.relations.attitude.note).toBe("Nota");
    expect(es.relations.alreadyTyped).toEqual({
      sentence: "{{from}} {{already}} {{to}}",
      and: " y ",
      suffix: "Añade lo que esta relación tiene de propio.",
    });
  });

  it("has the search texts of relations and no field label 'relaciones'", () => {
    expect(es.search.types.relation).toBe("Relaciones");
    expect(es.search.badges.relation).toBe("Relación");
    expect(es.relations.row.marks.draft).toBe("Borrador");
    expect(es.search.fields).not.toHaveProperty("relations");
  });

  it("admits one kind per pair of types and direction", () => {
    expect(admittedKinds("NPC", "ORGANIZATION")).toEqual(["MEMBER_OF"]);
    expect(admittedKinds("PC", "ORGANIZATION")).toEqual(["MEMBER_OF"]);
    expect(admittedKinds("NPC", "LOCATION")).toEqual(["FREQUENTS"]);
    expect(admittedKinds("PC", "LOCATION")).toEqual(["KNOWS"]);
    expect(admittedKinds("ORGANIZATION", "LOCATION")).toEqual(["OPERATES_IN"]);
    expect(admittedKinds("LOCATION", "LOCATION")).toEqual(["INSIDE"]);
    expect(admittedKinds("NPC", "PC")).toEqual(["ATTITUDE_TOWARDS"]);
    expect(admittedKinds("NPC", "CHARACTER_CLASS")).toEqual(["ROLE"]);
    expect(admittedKinds("CHARACTER_CLASS", "CHARACTER_CLASS")).toEqual(["SPECIALIZES"]);
    expect(admittedKinds("NPC", "ITEM")).toEqual(["HOLDS"]);
    expect(admittedKinds("PC", "ITEM")).toEqual(["HOLDS"]);
    expect(admittedKinds("ITEM", "LOCATION")).toEqual(["LOCATED_IN"]);
    expect(admittedKinds("ITEM", "NPC")).toEqual([]);
    expect(admittedKinds("ORGANIZATION", "ITEM")).toEqual([]);
    expect(admittedKinds("LOCATION", "ITEM")).toEqual([]);
    expect(admittedKinds("CHARACTER_CLASS", "NPC")).toEqual([]);
    expect(admittedKinds("ORGANIZATION", "NPC")).toEqual([]);
    expect(admittedKinds("NPC", "NPC")).toEqual([]);
    expect(admittedKinds("PC", "NPC")).toEqual([]);
  });
});
