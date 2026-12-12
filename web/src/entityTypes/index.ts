// SPDX-License-Identifier: AGPL-3.0-or-later
import { characterClassEntityType } from "../features/character-classes/entityType";
import { worldConceptEntityType } from "../features/concepts/entityType";
import { informationEntityType } from "../features/information/entityType";
import { itemEntityType } from "../features/items/entityType";
import { locationEntityType } from "../features/locations/entityType";
import { npcEntityType } from "../features/npcs/entityType";
import { organizationEntityType } from "../features/organizations/entityType";
import { pcEntityType } from "../features/player-characters/entityType";
import type { EntityType, EntityTypeEntry } from "./types";

/**
 * The web registry of entity types (spec 015 FR-009): one line per type, in the registration order of the API.
 * Only this file imports the entries, and no module reads it while it loads (only inside functions and components):
 * an entry imports its creation dialog, which reaches the selectors, which read this registry.
 */
export const entityTypes: Record<EntityType, EntityTypeEntry> = {
  CHARACTER_CLASS: characterClassEntityType,
  LOCATION: locationEntityType,
  ORGANIZATION: organizationEntityType,
  NPC: npcEntityType,
  PC: pcEntityType,
  INFORMATION: informationEntityType,
  WORLD_CONCEPT: worldConceptEntityType,
  ITEM: itemEntityType,
};
