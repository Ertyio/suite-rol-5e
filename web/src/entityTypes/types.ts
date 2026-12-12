// SPDX-License-Identifier: AGPL-3.0-or-later
import type { UseQueryOptions } from "@tanstack/react-query";
import type { ReactNode } from "react";
import type { components } from "../api/schema";

/** An entity type as the API names it (`NPC`, `WORLD_CONCEPT`…), from the generated contract (spec 015 FR-011). */
export type EntityType = components["schemas"]["RelationEndDto"]["type"];

type Impact = components["schemas"]["DeletionImpactDto"];

/** The route of a sheet and its parameters; without an id it is the type's list with no sheet open. */
export interface SheetRoute {
  to: string;
  params: Record<string, string | undefined>;
}

/** One entity of a type's list, as the selectors and the entity index read it. */
export interface EntityRow {
  id: string;
  /** The plain name (the entity index). */
  name: string;
  /** The text of its option in a selector: the name with its disambiguator, or a location's path. */
  label: string;
  /** A PC that no longer plays: listed after the active ones and marked "Inactivo". */
  inactive?: boolean;
}

/** How to list a type's entities: the query (same key as the type's own pages use) and how its data become rows. */
export interface EntityList {
  query: UseQueryOptions<unknown, unknown, unknown, readonly unknown[]>;
  rows: (data: unknown) => EntityRow[];
}

/** What a selector asks for when the game master chooses "Crear <tipo> «texto»" (FR-027 of spec 004). */
export interface CreateDialogProps {
  campaignId: string;
  name: string;
  /** Called with the id of the created entity, or of the existing one chosen in the duplicate-name flow. */
  onCreated: (id: string) => void;
  onClose: () => void;
}

/** i18n keys of a type (`entityTypes.<TYPE>.*`). */
export interface EntityTypeLabels {
  /** Singular name, as its badge shows it. */
  name: string;
  /** The button of the search filter. */
  filter: string;
  /** "N <name>", with plural forms, in the contents sentence of the campaign deletion dialog. */
  count: string;
  /** "Crear <tipo> «{{name}}»", for a type with a creation dialog. */
  create?: string;
  /** What a selector of only this type says when nothing matches. */
  nothingFound?: string;
}

/** The web wiring of one entity type (spec 015 FR-009), contributed by the type's own feature folder. */
export interface EntityTypeEntry {
  /** The path segment of the type's REST resource (`npcs`, `player-characters`…). */
  resource: string;
  /** The route of the type's sheet for an id, or of its list without one. */
  sheet: (campaignId: string, id: string | undefined) => SheetRoute;
  labels: EntityTypeLabels;
  /** Mantine colour of its badge. */
  color: string;
  /** A person (NPC, PC): one of the `member` selector group. */
  personal: boolean;
  /** One of the entities of the world (the `entity` selector group): every type but information items. */
  world: boolean;
  /** Whether a mention from this type names, in «Mencionado en», the field it comes from (spec 015 FR-009). */
  showsMentionField: boolean;
  /** The creation dialog opened from a selector, when the type has one. */
  createDialog?: (props: CreateDialogProps) => ReactNode;
  /** Reads a deletion impact whose shape is not the common one. */
  deletionImpact?: (data: unknown) => Impact;
  list: (campaignId: string) => EntityList;
  /** Whether its entities have free types or roles, so its lists and the search filter by them (spec 017 FR-024). */
  classified?: boolean;
  /** Position among the type filters of the search (FR-021 of spec 006). */
  filterOrder: number;
  /** Position in the `entity` and `any` selectors. */
  selectorOrder: number;
  /** Position in the contents sentence of the campaign deletion dialog. */
  contentsOrder: number;
}

/** Builds a list from typed query options (`$api.queryOptions`); the registry keeps the data as `unknown`. */
export function entityList<TData>(
  query: { queryKey: readonly unknown[]; queryFn: (...args: never[]) => Promise<TData> | TData },
  rows: (data: TData) => EntityRow[],
): EntityList {
  return {
    query: query as EntityList["query"],
    rows: (data) => rows(data as TData),
  };
}
