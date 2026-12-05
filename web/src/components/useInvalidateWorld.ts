// SPDX-License-Identifier: AGPL-3.0-or-later
import { useQueryClient } from "@tanstack/react-query";

/**
 * Refreshes every query of the open campaign (lists, sheets, relations, search) after a write that links or
 * renames entities of several kinds. Only the queries being shown are fetched again.
 */
export function useInvalidateWorld() {
  const queryClient = useQueryClient();
  return () =>
    queryClient.invalidateQueries({
      predicate: (query) => String(query.queryKey[1]).startsWith("/api/campaigns/{campaignId}"),
    });
}
