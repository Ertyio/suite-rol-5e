// SPDX-License-Identifier: AGPL-3.0-or-later
import { useRouter } from "@tanstack/react-router";
import { useCallback } from "react";
import { apiClient } from "../api/client";
import { entityTypes } from "../entityTypes";
import type { EntityType, SheetRoute } from "../entityTypes/types";

type NavigateTo = (options: SheetRoute) => unknown;

/** The route of the sheet of an entity, as `useOpenEntity` opens it (spec 015 FR-010). */
export function entityRoute(type: EntityType, campaignId: string, id: string): SheetRoute {
  return entityTypes[type].sheet(campaignId, id);
}

/**
 * A token holds only the id of the entity (ADR-0009), so its type is asked for by id; an id of another campaign
 * is unknown here (NFR-007) and gives null.
 */
export async function findEntityType(campaignId: string, id: string): Promise<EntityType | null> {
  const { data, response } = await apiClient.GET(
    "/api/campaigns/{campaignId}/entities/{entityId}",
    {
      params: { path: { campaignId, entityId: id } },
    },
  );
  return response.ok && data ? data.type : null;
}

/** Opens the sheet of a mentioned entity given only its id (FR-003); does nothing outside a router. */
export function useOpenEntity(campaignId: string | undefined) {
  const router = useRouter({ warn: false });
  return useCallback(
    (id: string) => {
      if (!campaignId || !router) return;
      void findEntityType(campaignId, id).then((type) => {
        if (type)
          void (router.navigate as unknown as NavigateTo)(entityRoute(type, campaignId, id));
      });
    },
    [campaignId, router],
  );
}
