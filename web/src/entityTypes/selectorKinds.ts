// SPDX-License-Identifier: AGPL-3.0-or-later
import { entityTypes } from "./index";
import { registeredTypes, selectorTypes } from "./orders";
import type { EntityType } from "./types";

/**
 * What an `EntitySelect` offers: one entity type, or a group defined over the registry (spec 015 FR-011): `member`,
 * the people (NPCs and PCs, organization members); `entity`, the entities of the world (spec 014 FR-013); `any`,
 * those plus information items (spec 009 FR-011).
 */
export type EntityKind = EntityType | "member" | "entity" | "any";

/** The types a selector of a kind lists, in the order it lists them. */
export function kindTypes(kind: EntityKind): EntityType[] {
  switch (kind) {
    case "member":
      return registeredTypes().filter((type) => entityTypes[type].personal);
    case "entity":
      return selectorTypes().filter((type) => entityTypes[type].world);
    case "any":
      return selectorTypes();
    default:
      return [kind];
  }
}

/** Whether the options of a kind show their type badge (`member` only when asked, spec 011 FR-011). */
export function kindShowsBadges(kind: EntityKind, typeBadges: boolean): boolean {
  return kind === "entity" || kind === "any" || (kind === "member" && typeBadges);
}
