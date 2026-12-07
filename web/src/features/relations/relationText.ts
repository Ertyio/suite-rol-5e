// SPDX-License-Identifier: AGPL-3.0-or-later
import type { components } from "../../api/schema";
import { refLabel } from "../../components/EntitySelect";

export type Relation = components["schemas"]["FreeRelationDto"];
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
