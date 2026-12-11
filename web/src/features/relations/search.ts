// SPDX-License-Identifier: AGPL-3.0-or-later
import { isTypedKind, type TypedKind } from "./typedKinds";

/** The filters of the "Relaciones" section, kept in the URL (spec 009 FR-008). */
export interface RelationsSearch {
  entity?: string;
  other?: string;
  category?: string;
  /** One of the eight relations of a sheet; each link of that kind has its own row (spec 010 FR-004). */
  typedKind?: TypedKind;
  /** "Clase": free relations only, or typed links only; absent means both (spec 010 FR-004). */
  kind?: RelationClass;
  validity?: Validity;
  /** Opens "Nueva relación" with the filtered entity as "Desde" (spec 011 FR-006); removed on closing the dialog. */
  new?: true;
}

export const RELATION_CLASSES = ["free", "typed"] as const;
export type RelationClass = (typeof RELATION_CLASSES)[number];

export const VALIDITIES = ["CURRENT", "PAST", "FUTURE", "UNSPECIFIED"] as const;
export type Validity = (typeof VALIDITIES)[number];

function text(value: unknown): string | undefined {
  return typeof value === "string" && value.trim() !== "" ? value : undefined;
}

/** Keeps only the known filters with a usable value, so a hand-written address cannot break the page. */
export function parseRelationsSearch(raw: Record<string, unknown>): RelationsSearch {
  const result: RelationsSearch = {};
  const entity = text(raw.entity);
  const other = text(raw.other);
  const category = text(raw.category);
  if (entity) result.entity = entity;
  if (other) result.other = other;
  if (category) result.category = category;
  if (isTypedKind(raw.typedKind)) result.typedKind = raw.typedKind;
  if (typeof raw.kind === "string" && (RELATION_CLASSES as readonly string[]).includes(raw.kind))
    result.kind = raw.kind as RelationClass;
  if (typeof raw.validity === "string" && (VALIDITIES as readonly string[]).includes(raw.validity))
    result.validity = raw.validity as Validity;
  if (raw.new === true || raw.new === "true") result.new = true;
  return result;
}
