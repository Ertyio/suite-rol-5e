// SPDX-License-Identifier: AGPL-3.0-or-later
import type { components } from "../../api/schema";
import { refLabel } from "../../components/EntitySelect";

// The generated client names the non-null shape of the free relation "FreeRelationDto2": "FreeRelationDto" is the
// nullable one of a row without a free relation.
export type Relation = components["schemas"]["FreeRelationDto2"];
export type RelationEnd = components["schemas"]["RelationEndDto"];

/** Lower case without accents: how the API compares labels and categories. */
export function textKey(text: string): string {
  return text
    .normalize("NFD")
    .replace(/\p{Diacritic}/gu, "")
    .toLowerCase()
    .trim();
}

/**
 * How a relation reads (spec 009 §4, "Text of a relation as read from an end"):
 * - `neutral`: "Elira — hermana de → Varo";
 * - `source`: from its source, "hermana de: Varo";
 * - `targetInverse`: from its target with an inverse label, "hermano de: Elira";
 * - `target`: from its target without one, "Elira → hermana de".
 */
export type Reading =
  | { form: "neutral"; source: RelationEnd; label: string; target: RelationEnd }
  | { form: "source" | "targetInverse"; label: string; other: RelationEnd }
  | { form: "target"; label: string; other: RelationEnd };

/** Chooses how `relation` reads when the list is filtered by `fromId` (none: the neutral form). */
export function readRelation(relation: Relation, fromId: string | undefined): Reading {
  if (fromId && relation.source.id === fromId)
    return { form: "source", label: relation.label, other: relation.target };
  if (fromId && relation.target.id === fromId) {
    return relation.inverseLabel
      ? { form: "targetInverse", label: relation.inverseLabel, other: relation.source }
      : { form: "target", label: relation.label, other: relation.source };
  }
  return {
    form: "neutral",
    source: relation.source,
    label: relation.label,
    target: relation.target,
  };
}

/** The reading as plain text, the same words the row shows. */
export function readingText(reading: Reading): string {
  switch (reading.form) {
    case "neutral":
      return `${refLabel(reading.source)} — ${reading.label} → ${refLabel(reading.target)}`;
    case "target":
      return `${refLabel(reading.other)} → ${reading.label}`;
    default:
      return `${reading.label}: ${refLabel(reading.other)}`;
  }
}

/** The text of `relation` as read from `fromId`: its label from the source; from the target, the inverse or the label. */
export function textFrom(relation: Relation, fromId: string): string {
  return relation.source.id === fromId ? relation.label : (relation.inverseLabel ?? relation.label);
}

/**
 * The text of a relation between the same two entities that contains the typed label or is contained in it, as read
 * from `fromId`, ignoring case and accents, and is not equal to it (spec 009 FR-020). The relation being edited
 * (`exceptId`) is not compared with itself. Null when there is none; it never blocks saving.
 */
export function similarLabel(
  between: readonly Relation[],
  fromId: string,
  label: string,
  exceptId?: string,
): string | null {
  const typed = textKey(label);
  if (typed === "") return null;
  for (const other of between) {
    if (other.id === exceptId) continue;
    const text = textFrom(other, fromId);
    const key = textKey(text);
    if (key !== typed && (key.includes(typed) || typed.includes(key))) return text;
  }
  return null;
}
