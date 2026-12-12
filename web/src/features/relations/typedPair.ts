// SPDX-License-Identifier: AGPL-3.0-or-later
import { useState } from "react";
import { $api } from "../../api/client";
import type { LinkQuantity } from "../../components/holdingApi";
import {
  admittedKinds,
  moveInside,
  putAttitude,
  putTypedLink,
  removeTypedLink,
  type TypedKind,
  type TypedLink,
} from "./typedKinds";
import type { IndexedEntity } from "./useEntityIndex";

/**
 * A basic category of the dialog (spec 010 FR-007): a typed kind that the two ends admit, in one of the two directions.
 * `key` identifies it by the kind and the entity it starts from, so it survives "Leer desde el otro extremo".
 */
export interface BasicOption {
  key: string;
  kind: TypedKind;
  source: IndexedEntity;
  target: IndexedEntity;
}

export function optionKey(kind: string, sourceId: string): string {
  return `${kind}:${sourceId}`;
}

/** The kinds that the two ends admit, in either direction. A pair admits at most one typed link in total. */
export function admittedOptions(a: IndexedEntity, b: IndexedEntity): BasicOption[] {
  return [
    ...admittedKinds(a.type, b.type).map((kind) => ({
      key: optionKey(kind, a.id),
      kind,
      source: a,
      target: b,
    })),
    ...admittedKinds(b.type, a.type).map((kind) => ({
      key: optionKey(kind, b.id),
      kind,
      source: b,
      target: a,
    })),
  ];
}

interface Desired {
  pair: string;
  keys: string[];
}

export interface TypedPair {
  /** The typed links the two ends already have, read after the dialog opened. */
  existing: TypedLink[];
  /** The basic categories to offer: the existing ones and the admitted ones whose rules allow them. */
  options: BasicOption[];
  /** False until the typed links of the pair were read after the dialog opened. */
  ready: boolean;
  /** The keys of the marked basic categories. */
  marked: string[];
  toggle: (key: string) => void;
  mark: (key: string) => void;
}

/**
 * The typed side of the relation dialog (spec 010 FR-007, FR-009): what the pair admits, what it already has, and
 * what the game master marked. The existing typed links come from a read made after the dialog mounted, so a form
 * never starts from a cached read that may predate a pending save. A pair has at most one typed link in total, so
 * marking one basic category unmarks the others.
 */
export function useTypedPair(
  campaignId: string,
  source: IndexedEntity | undefined,
  target: IndexedEntity | undefined,
): TypedPair {
  const both = source !== undefined && target !== undefined;
  const pair = both ? [source.id, target.id].sort().join("|") : "";
  const rows = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/relations",
    {
      params: {
        path: { campaignId },
        query: { entityId: source?.id ?? "", otherEntityId: target?.id ?? "" },
      },
    },
    { enabled: both, staleTime: 0 },
  );
  const bothLocations = both && source.type === "LOCATION" && target.type === "LOCATION";
  const sourceLocation = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations/{locationId}",
    { params: { path: { campaignId, locationId: source?.id ?? "" } } },
    { enabled: bothLocations, staleTime: 0 },
  );
  const targetLocation = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations/{locationId}",
    { params: { path: { campaignId, locationId: target?.id ?? "" } } },
    { enabled: bothLocations, staleTime: 0 },
  );
  // A specialization between two classes must not close a cycle (spec 014 FR-017): the lineage of "Desde" says which
  // direction is left.
  const bothClasses =
    both && source.type === "CHARACTER_CLASS" && target.type === "CHARACTER_CLASS";
  const lineage = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/character-classes/{classId}/specializations",
    { params: { path: { campaignId, classId: source?.id ?? "" } } },
    { enabled: bothClasses, staleTime: 0 },
  );
  const [desired, setDesired] = useState<Desired | null>(null);

  const ready = both && rows.isFetchedAfterMount && rows.data !== undefined;
  const existing: TypedLink[] = [];
  if (ready)
    for (const link of (rows.data ?? []).flatMap((row) => row.typed))
      if (!existing.some((other) => other.key === link.key)) existing.push(link);
  const existingKeys = existing.map((link) => optionKey(link.kind, link.source.id));

  let options: BasicOption[] = [];
  if (ready) {
    const locationsReady =
      !bothLocations ||
      (sourceLocation.isFetchedAfterMount &&
        targetLocation.isFetchedAfterMount &&
        sourceLocation.data !== undefined &&
        targetLocation.data !== undefined);
    // "Dentro de" needs the location that would be inside to have no parent other than the other end, and the other
    // end not to be inside it (a cycle would be refused).
    const insideAllowed = (option: BasicOption) => {
      if (!locationsReady) return false;
      const child = option.source.id === source?.id ? sourceLocation.data : targetLocation.data;
      const parent = option.source.id === source?.id ? targetLocation.data : sourceLocation.data;
      if (!child || !parent) return false;
      return (
        (!child.parentId || child.parentId === option.target.id) &&
        !parent.path.some((place) => place.id === child.id)
      );
    };
    const lineageReady =
      !bothClasses || (lineage.isFetchedAfterMount && lineage.data !== undefined);
    // From "Desde" to "Hacia" closes a cycle when "Hacia" descends from "Desde"; the other way, when "Hacia" is an
    // ancestor of "Desde".
    const specializesAllowed = (option: BasicOption) => {
      if (!lineageReady || !lineage.data) return false;
      return option.source.id === source?.id
        ? !lineage.data.descendantIds.includes(option.target.id)
        : !lineage.data.ancestorIds.includes(option.source.id);
    };
    options = admittedOptions(source!, target!).filter(
      (option) =>
        existingKeys.includes(option.key) ||
        (option.kind !== "INSIDE" && option.kind !== "SPECIALIZES") ||
        (option.kind === "INSIDE" ? insideAllowed(option) : specializesAllowed(option)),
    );
  }

  const marked = desired?.pair === pair ? desired.keys : existingKeys;
  const change = (keys: string[]) => setDesired({ pair, keys });
  return {
    existing,
    options,
    ready,
    marked,
    toggle: (key) => change(marked.includes(key) ? marked.filter((k) => k !== key) : [key]),
    mark: (key) => change([key]),
  };
}

/** Creates the typed link of a marked basic category through the route that owns it (no new route). */
export async function createBasic(
  campaignId: string,
  option: BasicOption,
  attitude: { value: string; note: string },
  quantity: LinkQuantity = { quantity: null, unit: null },
) {
  const { kind, source, target } = option;
  const result =
    kind === "INSIDE"
      ? await moveInside(campaignId, source.id, target.id)
      : kind === "ATTITUDE_TOWARDS"
        ? await putAttitude(campaignId, source.id, target.id, attitude.value, attitude.note)
        : await putTypedLink(campaignId, kind, source, target.id, quantity);
  if (result.error) throw result.error;
}

/** Removes the typed link of an unmarked basic category. */
export async function removeBasic(campaignId: string, link: TypedLink) {
  const { error } = await removeTypedLink(campaignId, link);
  if (error) throw error;
}
