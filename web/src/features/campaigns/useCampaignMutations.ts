// SPDX-License-Identifier: AGPL-3.0-or-later
import { useQueryClient } from "@tanstack/react-query";
import { $api } from "../../api/client";

/** Invalidates the campaign list after a write. */
export function useInvalidateCampaigns() {
  const queryClient = useQueryClient();
  return () =>
    queryClient.invalidateQueries({
      queryKey: $api.queryOptions("get", "/api/campaigns").queryKey,
    });
}
