// SPDX-License-Identifier: AGPL-3.0-or-later
import { $api } from "../api/client";

/** The texts that mention one entity, newest change first, without the items already linked to it (FR-006). */
export function useMentionedIn(campaignId: string, entityId: string) {
  return $api.useQuery("get", "/api/campaigns/{campaignId}/entities/{entityId}/mentioned-in", {
    params: { path: { campaignId, entityId } },
  });
}
