// SPDX-License-Identifier: AGPL-3.0-or-later
import { useRouter } from "@tanstack/react-router";
import { useCallback } from "react";
import { apiClient } from "../api/client";

type NavigateTo = (options: { to: string; params: Record<string, string> }) => unknown;

/** The route of the sheet of each entity type, as `SearchOverlay` and `EntitySelect` results open it. */
export function entityRoute(
  type: string,
  campaignId: string,
  id: string,
): { to: string; params: Record<string, string> } {
  switch (type) {
    case "NPC":
      return { to: "/campaigns/$campaignId/npcs/{-$npcId}", params: { campaignId, npcId: id } };
    case "PC":
      return {
        to: "/campaigns/$campaignId/player-characters/{-$pcId}",
        params: { campaignId, pcId: id },
      };
    case "ORGANIZATION":
      return {
        to: "/campaigns/$campaignId/organizations/{-$organizationId}",
        params: { campaignId, organizationId: id },
      };
    case "INFORMATION":
      return {
        to: "/campaigns/$campaignId/information/{-$infoId}",
        params: { campaignId, infoId: id },
      };
    case "CHARACTER_CLASS":
      return {
        to: "/campaigns/$campaignId/character-classes/{-$classId}",
        params: { campaignId, classId: id },
      };
    case "WORLD_CONCEPT":
      return {
        to: "/campaigns/$campaignId/concepts/{-$conceptId}",
        params: { campaignId, conceptId: id },
      };
    default:
      return {
        to: "/campaigns/$campaignId/locations/{-$locationId}",
        params: { campaignId, locationId: id },
      };
  }
}

/**
 * A token holds only the id of the entity (ADR-0009), so its type is asked for by id; an id of another campaign
 * is unknown here (NFR-007) and gives null.
 */
export async function findEntityType(campaignId: string, id: string): Promise<string | null> {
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
