// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../app/AppProviders";
import { createAppRouter } from "../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const elira = { id: "0190a000-0000-7000-8000-0000000000a1", name: "Elira" };
const row = (id: string, displayName: string, draft = false, rumor = false) => ({
  id,
  displayName,
  draft,
  rumor,
  updatedAt: "x",
  about: [],
});

describe("InformationBlock", () => {
  afterEach(() => vi.restoreAllMocks());

  it("lists the linked items with their marks, links an existing one and unlinks another", async () => {
    let linked = [row("i1", "Elira vende secretos", true), row("i2", "Elira es hermana de Kael")];
    const other = row("i3", "El faro está apagado");
    const calls: { method: string; path: string }[] = [];
    vi.stubGlobal("fetch", async (request: Request) => {
      const url = new URL(request.url);
      calls.push({ method: request.method, path: url.pathname });
      if (url.pathname === base)
        return Response.json({
          id: campaignId,
          name: "x",
          createdAt: "x",
          lastUsedAt: "x",
          contents: {},
        });
      if (url.pathname === `${base}/information` && request.method === "GET")
        return Response.json(url.searchParams.get("entityId") ? linked : [...linked, other]);
      const about = url.pathname.match(/\/information\/([^/]+)\/about\//)?.[1];
      if (about && request.method === "PUT") {
        linked = [other, ...linked];
        return new Response(null, { status: 204 });
      }
      if (about && request.method === "DELETE") {
        linked = linked.filter((item) => item.id !== about);
        return new Response(null, { status: 204 });
      }
      if (url.pathname === `${base}/npcs/${elira.id}`)
        return Response.json({ ...elira, roles: [], motivations: null });
      return Response.json([]);
    });
    const router = createAppRouter(
      createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/npcs/${elira.id}`] }),
    );
    render(<AppProviders router={router} />);
    const user = userEvent.setup();

    const block = await screen.findByRole("region", { name: "Información" });
    const items = await within(block).findAllByRole("listitem");
    expect(within(items[0]!).getByText("Borrador")).toBeInTheDocument();
    expect(within(items[1]!).queryByTestId("information-marks")).not.toBeInTheDocument();

    await user.click(within(block).getByRole("button", { name: "Vincular información existente" }));
    await user.click(
      await screen.findByRole("option", { name: "El faro está apagado", hidden: true }),
    );
    await waitFor(() =>
      expect(calls).toContainEqual({
        method: "PUT",
        path: `${base}/information/i3/about/${elira.id}`,
      }),
    );
    expect(await within(block).findByText("El faro está apagado")).toBeInTheDocument();

    await user.click(
      within(block).getByRole("button", { name: "Quitar el vínculo con Elira vende secretos" }),
    );
    await waitFor(() =>
      expect(within(block).queryByText("Elira vende secretos")).not.toBeInTheDocument(),
    );
  });
});
