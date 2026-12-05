// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const npcId = "0190a000-0000-7000-8000-0000000000a1";
const base = `/api/campaigns/${campaignId}`;

describe("NpcSheet", () => {
  afterEach(() => vi.restoreAllMocks());

  it("shows the saved text when the sheet is reopened after closing it before the save ended", async () => {
    let npc = {
      id: npcId,
      name: "Elira",
      roles: [] as string[],
      description: null as string | null,
    };
    let releasePatch: () => void = () => {};
    vi.stubGlobal("fetch", async (request: Request) => {
      const url = new URL(request.url);
      if (url.pathname === base)
        return Response.json({
          id: campaignId,
          name: "La Costa Rota",
          createdAt: "x",
          lastUsedAt: "x",
          contents: { npcs: 1, locations: 0 },
        });
      if (url.pathname === `${base}/npcs`) return Response.json([npc]);
      if (url.pathname === `${base}/npcs/${npcId}` && request.method === "PATCH") {
        const body = (await request.json()) as { description: string | null };
        // The save ends only after the sheet has been closed.
        await new Promise<void>((resolve) => (releasePatch = resolve));
        npc = { ...npc, ...body };
        return Response.json(npc);
      }
      if (url.pathname === `${base}/npcs/${npcId}`) return Response.json(npc);
      return Response.json([]);
    });
    const router = createAppRouter(
      createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/npcs/${npcId}`] }),
    );
    render(<AppProviders router={router} />);
    const user = userEvent.setup();

    await user.type(await screen.findByLabelText("Descripción"), "Contrabandista");
    await user.tab();
    await router.navigate({
      to: "/campaigns/$campaignId/locations/{-$locationId}",
      params: { campaignId },
    });
    await vi.waitFor(() => expect(screen.queryByLabelText("Descripción")).not.toBeInTheDocument());
    releasePatch();

    await router.navigate({
      to: "/campaigns/$campaignId/npcs/{-$npcId}",
      params: { campaignId, npcId },
    });
    await vi.waitFor(() =>
      expect(screen.getByLabelText("Descripción")).toHaveValue("Contrabandista"),
    );
  });
});
