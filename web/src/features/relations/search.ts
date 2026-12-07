// SPDX-License-Identifier: AGPL-3.0-or-later

/** The filters of the "Relaciones" section, kept in the URL (spec 009 FR-008). */
export interface RelationsSearch {
  entity?: string;
  other?: string;
  category?: string;
  validity?: Validity;
}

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
  if (typeof raw.validity === "string" && (VALIDITIES as readonly string[]).includes(raw.validity))
    result.validity = raw.validity as Validity;
  return result;
}
