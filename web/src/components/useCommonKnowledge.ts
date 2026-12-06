// SPDX-License-Identifier: AGPL-3.0-or-later
import { $api } from "../api/client";
import type { components } from "../api/schema";
import { useInvalidateWorld } from "./useInvalidateWorld";

export type CommonKnowledgeBlockData = components["schemas"]["CommonKnowledgeBlockDto"];
export type PcCommonKnowledgeData = components["schemas"]["PcCommonKnowledgeDto"];

/** The block of a source (organization, location or class) with its assignees (spec 008 FR-008, FR-009). */
export function useCommonKnowledgeBlock(campaignId: string, sourceId: string) {
  return $api.useQuery("get", "/api/campaigns/{campaignId}/common-knowledge/blocks/{sourceId}", {
    params: { path: { campaignId, sourceId } },
  });
}

/** The copies of a PC and the state of each of its sources (spec 008 FR-012, FR-013, FR-017). */
export function usePcCommonKnowledge(campaignId: string, pcId: string) {
  return $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/common-knowledge",
    { params: { path: { campaignId, pcId } } },
  );
}

/**
 * Adds or updates the copies of one source for some PCs. Every query of the campaign is refreshed afterwards, so
 * the blocks, the PC sections and the row buttons show the new states without a reload.
 */
export function useCopyToPcs(campaignId: string) {
  const copy = $api.useMutation("post", "/api/campaigns/{campaignId}/common-knowledge/copies");
  const invalidate = useInvalidateWorld();
  return {
    isPending: copy.isPending,
    async run(sourceId: string, pcIds: string[]) {
      await copy.mutateAsync({ params: { path: { campaignId } }, body: { sourceId, pcIds } });
      await invalidate();
    },
  };
}
