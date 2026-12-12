// SPDX-License-Identifier: AGPL-3.0-or-later
import { apiClient } from "../api/client";

/** The attributes of a "Tiene" or an "Está en", as the API takes them: text with a point, or none. */
export interface LinkQuantity {
  quantity: string | null;
  unit: string | null;
}

async function settle(result: Promise<{ error?: unknown }>): Promise<void> {
  const { error } = await result;
  if (error) throw error;
}

/** Creates the "Tiene" of a PC or NPC, or replaces its quantity and unit (spec 016 FR-012). */
export function putHolding(
  campaignId: string,
  itemId: string,
  holderId: string,
  value: LinkQuantity,
): Promise<void> {
  return settle(
    apiClient.PUT("/api/campaigns/{campaignId}/items/{itemId}/holders/{holderId}", {
      params: { path: { campaignId, itemId, holderId } },
      body: value,
    }),
  );
}

export function removeHolding(campaignId: string, itemId: string, holderId: string) {
  return settle(
    apiClient.DELETE("/api/campaigns/{campaignId}/items/{itemId}/holders/{holderId}", {
      params: { path: { campaignId, itemId, holderId } },
    }),
  );
}

/** Creates the "Está en" of an object, or replaces its quantity and unit (spec 016 FR-013). */
export function putLocatedIn(
  campaignId: string,
  itemId: string,
  locationId: string,
  value: LinkQuantity,
): Promise<void> {
  return settle(
    apiClient.PUT("/api/campaigns/{campaignId}/items/{itemId}/locations/{locationId}", {
      params: { path: { campaignId, itemId, locationId } },
      body: value,
    }),
  );
}

export function removeLocatedIn(campaignId: string, itemId: string, locationId: string) {
  return settle(
    apiClient.DELETE("/api/campaigns/{campaignId}/items/{itemId}/locations/{locationId}", {
      params: { path: { campaignId, itemId, locationId } },
    }),
  );
}
