// SPDX-License-Identifier: AGPL-3.0-or-later
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { renderHook } from "@testing-library/react";
import type { ReactNode } from "react";
import { describe, expect, it } from "vitest";
import { useInvalidateNpcs } from "./useInvalidateNpcs";

describe("useInvalidateNpcs", () => {
  it("refreshes the NPC lists of locations, so a renamed NPC shows its new name there", async () => {
    const queryClient = new QueryClient();
    const key = ["get", "/api/campaigns/{campaignId}/locations/{locationId}/npcs", {}];
    queryClient.setQueryData(key, []);
    const wrapper = ({ children }: { children: ReactNode }) => (
      <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>
    );
    const { result } = renderHook(() => useInvalidateNpcs(), { wrapper });

    await result.current();

    expect(queryClient.getQueryState(key)?.isInvalidated).toBe(true);
  });
});
