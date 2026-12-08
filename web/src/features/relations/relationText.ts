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
 * The whole line of a row (spec 010 "Line of a row"): both ends, the first one being the entity the list is filtered
 * by, and the label as read from it. "Elira — hermana de → Varo".
 */
export interface Reading {
  first: RelationEnd;
  label: string;
  second: RelationEnd;
}

/**
 * Chooses how `relation` reads when the list is filtered by `fromId`. Without a filter, or when the filtered entity is
 * its source, it keeps its stored direction. From its target it starts with the target and uses the inverse label;
 * without an inverse label it keeps its stored direction.
 */
export function readRelation(relation: Relation, fromId: string | undefined): Reading {
  if (fromId && relation.target.id === fromId && relation.inverseLabel)
    return { first: relation.target, label: relation.inverseLabel, second: relation.source };
  return { first: relation.source, label: relation.label, second: relation.target };
}

/** The reading as plain text, the same words the row shows. */
export function readingText(reading: Reading): string {
  return `${refLabel(reading.first)} — ${reading.label} → ${refLabel(reading.second)}`;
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
