// SPDX-License-Identifier: AGPL-3.0-or-later
import { useQueryClient } from "@tanstack/react-query";

const AFFECTED_PATHS = [
  "/api/campaigns/{campaignId}/npcs",
  "/api/campaigns/{campaignId}/npcs/{npcId}",
  "/api/campaigns/{campaignId}/npc-roles",
  "/api/campaigns/{campaignId}/locations/{locationId}/npcs",
  // A text that mentions entities changes where they are mentioned and the information views (spec 007).
  "/api/campaigns/{campaignId}/entities/{entityId}/mentioned-in",
  "/api/campaigns/{campaignId}/information",
  "/api/campaigns/{campaignId}",
];

/**
 * Refreshes the NPC list, sheets, role suggestions, the NPC lists of locations and the campaign content counts
 * after a write.
 */
export function useInvalidateNpcs() {
  const queryClient = useQueryClient();
  return () =>
    queryClient.invalidateQueries({
      predicate: (query) => AFFECTED_PATHS.includes(String(query.queryKey[1])),
    });
}
