// SPDX-License-Identifier: AGPL-3.0-or-later
import { $api } from "../api/client";

/** The information items linked to one entity, newest change first (FR-006). */
export function useEntityInformation(campaignId: string, entityId: string) {
  return $api.useQuery("get", "/api/campaigns/{campaignId}/information", {
    params: { path: { campaignId }, query: { entityId } },
  });
}
