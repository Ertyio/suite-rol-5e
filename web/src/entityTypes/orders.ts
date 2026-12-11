// SPDX-License-Identifier: AGPL-3.0-or-later
import { entityTypes } from "./index";
import type { EntityType, EntityTypeEntry } from "./types";

/** Every type, in the registration order of the registry. */
export function registeredTypes(): EntityType[] {
  return Object.keys(entityTypes) as EntityType[];
}

function ordered(position: (entry: EntityTypeEntry) => number): EntityType[] {
  return registeredTypes().sort((a, b) => position(entityTypes[a]) - position(entityTypes[b]));
}

/** The type filters of the search, in their order (spec 006 FR-021). */
export function filterTypes(): EntityType[] {
  return ordered((entry) => entry.filterOrder);
}

/** The types of the `entity` and `any` selectors, in their order. */
export function selectorTypes(): EntityType[] {
  return ordered((entry) => entry.selectorOrder);
}

/** The types of the contents sentence of the campaign deletion dialog, in its order. */
export function contentsTypes(): EntityType[] {
  return ordered((entry) => entry.contentsOrder);
}

/** Whether a value the API sent as a string is an entity type of the registry. */
export function isEntityType(value: string): value is EntityType {
  return Object.hasOwn(entityTypes, value);
}
