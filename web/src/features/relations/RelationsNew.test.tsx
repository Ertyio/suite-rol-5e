// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const mira = { id: "0190a000-0000-7000-8000-0000000000a4", name: "Mira", active: true };

describe("The section with new=true (spec 011 FR-006)", () => {
  it("opens 'Nueva relación' with 'Desde' set to the entity, and closing it keeps the filter without new", async () => {
    const user = userEvent.setup();
    vi.stubGlobal("fetch", async (request: Request) => {
      const url = new URL(request.url);
      if (url.pathname === base)
        return Response.json({
          id: campaignId,
          name: "x",
          createdAt: "x",
          lastUsedAt: "x",
          contents: {},
        });
      if (url.pathname === `${base}/player-characters`) return Response.json([mira]);
      return Response.json([]);
    });
    const router = createAppRouter(
      createMemoryHistory({
        initialEntries: [`/campaigns/${campaignId}/relations?entity=${mira.id}&new=true`],
      }),
    );
    render(<AppProviders router={router} />);
    const dialog = await screen.findByRole("dialog", { name: "Nueva relación" });
    expect(await within(dialog).findByRole("combobox", { name: "Desde" })).toHaveValue("Mira");
    await user.keyboard("{Escape}");
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(router.state.location.search).toEqual({ entity: mira.id });
  });
});
