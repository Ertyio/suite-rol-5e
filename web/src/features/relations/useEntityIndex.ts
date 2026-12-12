// SPDX-License-Identifier: AGPL-3.0-or-later
import { useQueries } from "@tanstack/react-query";
import { useMemo } from "react";
import { entityTypes } from "../../entityTypes";
import { registeredTypes } from "../../entityTypes/orders";
import type { EntityType } from "../../entityTypes/types";

export interface IndexedEntity {
  id: string;
  type: EntityType;
  name: string;
}

/** The data of each type's list, in registration order (a stable `combine` keeps the array while nothing changes). */
function listData(results: { data: unknown }[]): unknown[] {
  return results.map((result) => result.data);
}

/**
 * Every entity of the campaign by id, with its type and name. It reads the same lists as `EntitySelect` (the lists
 * of the entity type registry), so the dialog knows the names and types of the ends the selectors only give as ids.
 */
export function useEntityIndex(campaignId: string): Map<string, IndexedEntity> {
  const lists = useQueries({
    queries: registeredTypes().map((type) => entityTypes[type].list(campaignId).query),
    combine: listData,
  });
  return useMemo(() => {
    const index = new Map<string, IndexedEntity>();
    registeredTypes().forEach((type, position) => {
      const data = lists[position];
      if (data === undefined) return;
      entityTypes[type]
        .list(campaignId)
        .rows(data)
        .forEach((row) => index.set(row.id, { id: row.id, type, name: row.name }));
    });
    return index;
  }, [campaignId, lists]);
}
