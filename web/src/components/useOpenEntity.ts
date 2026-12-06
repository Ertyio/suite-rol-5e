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
    default:
      return {
        to: "/campaigns/$campaignId/locations/{-$locationId}",
        params: { campaignId, locationId: id },
      };
  }
}

/**
 * A token holds only the id of the entity (ADR-0009), so its type is found by asking for its sheet in each
 * resource: only the right one answers 200 (an id of another campaign answers 404 everywhere, NFR-007).
 */
export async function findEntityType(campaignId: string, id: string): Promise<string | null> {
  const probes: [string, () => Promise<{ response: Response }>][] = [
    [
      "NPC",
      () =>
        apiClient.GET("/api/campaigns/{campaignId}/npcs/{npcId}", {
          params: { path: { campaignId, npcId: id } },
        }),
    ],
    [
      "PC",
      () =>
        apiClient.GET("/api/campaigns/{campaignId}/player-characters/{pcId}", {
          params: { path: { campaignId, pcId: id } },
        }),
    ],
    [
      "LOCATION",
      () =>
        apiClient.GET("/api/campaigns/{campaignId}/locations/{locationId}", {
          params: { path: { campaignId, locationId: id } },
        }),
    ],
    [
      "ORGANIZATION",
      () =>
        apiClient.GET("/api/campaigns/{campaignId}/organizations/{organizationId}", {
          params: { path: { campaignId, organizationId: id } },
        }),
    ],
    [
      "INFORMATION",
      () =>
        apiClient.GET("/api/campaigns/{campaignId}/information/{infoId}", {
          params: { path: { campaignId, infoId: id } },
        }),
    ],
  ];
  const attempts = probes.map(async ([type, probe]) => {
    const { response } = await probe();
    if (!response.ok) throw new Error("not this type");
    return type;
  });
  try {
    return await Promise.any(attempts);
  } catch {
    return null;
  }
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
