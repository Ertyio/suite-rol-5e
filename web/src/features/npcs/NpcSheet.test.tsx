// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { selectAllText, stubEditorLayout } from "../../components/richTextTestUtils";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const npcId = "0190a000-0000-7000-8000-0000000000a1";
const base = `/api/campaigns/${campaignId}`;

describe("NpcSheet", () => {
  beforeAll(stubEditorLayout);
  afterEach(() => vi.restoreAllMocks());

  it("shows the saved text when the sheet is reopened after closing it before the save ended", async () => {
    let npc = {
      id: npcId,
      name: "Elira",
      roles: [] as string[],
      motivations: null as string | null,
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
        const body = (await request.json()) as { motivations: string | null };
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

    await user.type(await screen.findByLabelText("Motivaciones"), "Contrabandista");
    await user.tab();
    await router.navigate({
      to: "/campaigns/$campaignId/locations/{-$locationId}",
      params: { campaignId },
    });
    await vi.waitFor(() => expect(screen.queryByLabelText("Motivaciones")).not.toBeInTheDocument());
    releasePatch();

    await router.navigate({
      to: "/campaigns/$campaignId/npcs/{-$npcId}",
      params: { campaignId, npcId },
    });
    await vi.waitFor(() =>
      expect(screen.getByLabelText("Motivaciones")).toHaveValue("Contrabandista"),
    );
  });

  it("shows the saved description (rich text) when the sheet is reopened after closing it before the save ended", async () => {
    let npc = {
      id: npcId,
      name: "Elira",
      roles: [] as string[],
      description: "Contrabandista" as string | null,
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

    const field = await screen.findByLabelText("Descripción");
    await vi.waitFor(() => expect(field).toHaveTextContent("Contrabandista"));
    selectAllText(field);
    await user.click(screen.getByRole("button", { name: "Negrita" }));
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
      expect(within(screen.getByLabelText("Descripción")).getByRole("strong")).toHaveTextContent(
        "Contrabandista",
      ),
    );
  });
});
