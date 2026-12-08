// SPDX-License-Identifier: AGPL-3.0-or-later
import { $api } from "../api/client";
import type { components } from "../api/schema";
import { useInvalidateWorld } from "./useInvalidateWorld";

export type Image = components["schemas"]["ImageDto"];
export type PortraitKind = "npcs" | "player-characters";

/** The images of the campaign, newest first (plan 012 §2.6). */
export function useImages(campaignId: string) {
  return $api.useQuery("get", "/api/campaigns/{campaignId}/images", {
    params: { path: { campaignId } },
  });
}

/**
 * Uploads one file as `multipart/form-data`; resolves to the image and whether it already was in the campaign
 * (`existing`), rejects with the Problem Details body (`415`, `413`). Every query of the campaign is refreshed.
 */
export function useUploadImage(campaignId: string) {
  const mutation = $api.useMutation("post", "/api/campaigns/{campaignId}/images");
  const invalidate = useInvalidateWorld();
  return async (file: File) => {
    const form = new FormData();
    form.append("file", file, file.name);
    const result = await mutation.mutateAsync({
      params: { path: { campaignId } },
      body: { file: "" },
      bodySerializer: () => form,
    });
    await invalidate();
    return result;
  };
}

/** Renames an image (`PATCH`); rejects with the Problem Details body. The caller refreshes the queries. */
export function useRenameImage(campaignId: string) {
  const mutation = $api.useMutation("patch", "/api/campaigns/{campaignId}/images/{imageId}");
  return (imageId: string, name: string) =>
    mutation.mutateAsync({ params: { path: { campaignId, imageId } }, body: { name } });
}

/** Deletes an image, which clears every portrait that used it (FR-013). The caller refreshes the queries. */
export function useDeleteImage(campaignId: string) {
  const mutation = $api.useMutation("delete", "/api/campaigns/{campaignId}/images/{imageId}");
  return (imageId: string) => mutation.mutateAsync({ params: { path: { campaignId, imageId } } });
}

/** Sets or removes the portrait of an NPC or a PC; the caller refreshes the queries (plan 012 §2.4). */
export function usePortraitWrite(campaignId: string, kind: PortraitKind, id: string) {
  const putNpc = $api.useMutation("put", "/api/campaigns/{campaignId}/npcs/{npcId}/portrait");
  const removeNpc = $api.useMutation("delete", "/api/campaigns/{campaignId}/npcs/{npcId}/portrait");
  const putPc = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/portrait",
  );
  const removePc = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/portrait",
  );
  return {
    set: async (imageId: string): Promise<void> => {
      if (kind === "npcs")
        await putNpc.mutateAsync({
          params: { path: { campaignId, npcId: id } },
          body: { imageId },
        });
      else
        await putPc.mutateAsync({ params: { path: { campaignId, pcId: id } }, body: { imageId } });
    },
    remove: async (): Promise<void> => {
      if (kind === "npcs")
        await removeNpc.mutateAsync({ params: { path: { campaignId, npcId: id } } });
      else await removePc.mutateAsync({ params: { path: { campaignId, pcId: id } } });
    },
  };
}
