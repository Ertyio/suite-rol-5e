// SPDX-License-Identifier: AGPL-3.0-or-later
import { useQueryClient } from "@tanstack/react-query";

const AFFECTED_PATHS = [
  "/api/campaigns/{campaignId}/locations",
  "/api/campaigns/{campaignId}/locations/{locationId}",
  "/api/campaigns/{campaignId}/locations/{locationId}/npcs",
  "/api/campaigns/{campaignId}/location-types",
  "/api/campaigns/{campaignId}/npcs",
  "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations",
  // A text that mentions entities changes where they are mentioned and the information views (spec 007).
  "/api/campaigns/{campaignId}/entities/{entityId}/mentioned-in",
  "/api/campaigns/{campaignId}/information",
  "/api/campaigns/{campaignId}",
];

/** Refreshes the location tree and sheets, type suggestions, the NPCs seen from them and the content counts. */
export function useInvalidateLocations() {
  const queryClient = useQueryClient();
  return () =>
    queryClient.invalidateQueries({
      predicate: (query) => AFFECTED_PATHS.includes(String(query.queryKey[1])),
    });
}
