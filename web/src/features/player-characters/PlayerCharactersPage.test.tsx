// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const kael = { id: "0190a000-0000-7000-8000-0000000000c1", name: "Kael", active: true };
const lyra = { id: "0190a000-0000-7000-8000-0000000000c2", name: "Lyra", active: false };
const elira = { id: "0190a000-0000-7000-8000-0000000000a1", name: "Elira" };
const gremio = { id: "0190a000-0000-7000-8000-0000000000d1", name: "Gremio de la Marea" };

type Handler = (request: Request) => Response | Promise<Response | undefined> | undefined;

function stubApi(extra: Handler = () => undefined) {
  const calls: { method: string; path: string; body?: unknown }[] = [];
  let attitudeHighlighted = false;
  vi.stubGlobal("fetch", async (request: Request) => {
    const text = await request.clone().text();
    const url = new URL(request.url);
    calls.push({
      method: request.method,
      path: url.pathname,
      body: text ? JSON.parse(text) : undefined,
    });
    const custom = await extra(request);
    if (custom) return custom;
    if (url.pathname === base)
      return Response.json({
        id: campaignId,
        name: "La Costa Rota",
        createdAt: "x",
        lastUsedAt: "x",
        contents: { pcs: 2, npcs: 1, locations: 0, organizations: 1 },
      });
    if (url.pathname === `${base}/player-characters` && request.method === "GET")
      return Response.json([kael, lyra]);
    const pc = [kael, lyra].find(
      (candidate) => url.pathname === `${base}/player-characters/${candidate.id}`,
    );
    if (pc && request.method === "GET") return Response.json(pc);
    if (url.pathname.endsWith("/attitudes"))
      return Response.json([
        {
          linkId: "link-att",
          npc: elira,
          value: "DISTRUSTS",
          note: "Le debe dinero",
          highlighted: attitudeHighlighted,
        },
      ]);
    if (url.pathname.endsWith("/player-characters/" + kael.id + "/organizations"))
      return Response.json([
        {
          linkId: "link-org",
          organization: gremio,
          types: ["gremio"],
          description: "Comerciantes del puerto",
          highlighted: false,
        },
      ]);
    if (url.pathname.endsWith("/organizations") && request.method === "GET")
      return Response.json([]);
    if (url.pathname.endsWith("/highlights/link-att")) {
      attitudeHighlighted = request.method === "PUT";
      return new Response(null, { status: 204 });
    }
    return Response.json({ type: "about:blank", title: "x", status: 404 }, { status: 404 });
  });
  return calls;
}

function renderAt(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
  return { router };
}

describe("PlayerCharactersPage", () => {
  it("lists the active PCs and keeps the inactive ones in a folded group that opens with the keyboard", async () => {
    const user = userEvent.setup();
    stubApi();
    renderAt(`/campaigns/${campaignId}/player-characters`);

    const active = await screen.findByTestId("pc-list-active");
    expect(within(active).getByText("Kael")).toBeInTheDocument();
    const group = screen.getByRole("button", { name: /Inactivos/ });
    expect(group).toHaveAttribute("aria-expanded", "false");
    expect(screen.queryByText("Lyra")).not.toBeInTheDocument();

    group.focus();
    await user.keyboard("{Enter}");
    expect(await screen.findByText("Lyra")).toBeInTheDocument();
    expect(within(active).queryByText("Lyra")).not.toBeInTheDocument();
  });

  it("opens the sheet on Destacadas with the header, counted tabs and the instructions when nothing is highlighted", async () => {
    stubApi();
    renderAt(`/campaigns/${campaignId}/player-characters/${kael.id}`);

    expect(await screen.findByTestId("pc-heading")).toHaveTextContent("Kael");
    expect(screen.getByRole("checkbox", { name: "Activo" })).toBeChecked();
    expect(
      within(screen.getByTestId("pc-header")).getByTestId("portrait-slot"),
    ).toBeInTheDocument();
    expect(await screen.findByRole("tab", { name: "PNJs (1)" })).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: "Organizaciones (1)" })).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: "Destacadas" })).toHaveAttribute(
      "aria-selected",
      "true",
    );
    expect(await screen.findByTestId("highlights-empty")).toHaveTextContent("estrella");
  });

  it("gives each tab that holds a group its kind as accessible description, and a tooltip on keyboard focus (spec 011 FR-002, NFR-005)", async () => {
    const user = userEvent.setup();
    stubApi();
    renderAt(`/campaigns/${campaignId}/player-characters/${kael.id}`);

    const kinds: [string, string][] = [
      ["PNJs (1)", "Relación del mundo"],
      ["Organizaciones (1)", "Relación del mundo"],
      ["Información (0)", "Referencia"],
    ];
    expect(await screen.findByRole("tab", { name: "PNJs (1)" })).toBeInTheDocument();
    for (const [name, kind] of kinds) {
      const tab = screen.getByRole("tab", {
        name: new RegExp(`^${name.replace(/[()]/g, "\\$&")}`),
      });
      expect(tab).toHaveAccessibleDescription(kind);
    }
    // The tab list owns only tabs: the kind descriptions live outside it (review N1).
    const tablist = screen.getByRole("tablist", { name: "Secciones de la ficha del PJ" });
    expect(tablist).not.toHaveTextContent(/Relación del mundo|Relación libre|Referencia/);
    expect(screen.getByRole("tab", { name: /^Relaciones/ })).toHaveAccessibleDescription(
      "Relación libre",
    );
    await user.tab();
    screen.getByRole("tab", { name: "PNJs (1)" }).focus();
    expect(await screen.findByRole("tooltip")).toHaveTextContent("Relación del mundo");
  });

  it("shows the relations folded, highlights one from the tab and never shows a secret part", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt(`/campaigns/${campaignId}/player-characters/${kael.id}`);

    await user.click(await screen.findByRole("tab", { name: "PNJs (1)" }));
    const item = await screen.findByTestId("pc-attitude");
    expect(within(item).getByRole("button", { name: "Elira Desconfía" })).toHaveAttribute(
      "aria-expanded",
      "false",
    );
    expect(within(item).getByText("Desconfía")).toBeInTheDocument();
    expect(within(item).queryByText("Le debe dinero")).not.toBeInTheDocument();
    await user.click(within(item).getByRole("button", { name: "Elira Desconfía" }));
    expect(within(item).getByText("Le debe dinero")).toBeInTheDocument();
    expect(within(item).getByRole("link", { name: "Abrir la ficha de Elira" })).toBeInTheDocument();

    await user.click(within(item).getByRole("button", { name: /Destacar la relación con Elira/ }));
    await waitFor(() =>
      expect(
        calls.some((call) => call.method === "PUT" && call.path.endsWith("/highlights/link-att")),
      ).toBe(true),
    );

    await user.click(screen.getByRole("tab", { name: "Destacadas" }));
    const highlighted = await screen.findByTestId("pc-attitude");
    expect(within(highlighted).getByText("Le debe dinero")).toBeInTheDocument();
    expect(screen.queryByTestId("highlights-empty")).not.toBeInTheDocument();

    await user.click(screen.getByRole("tab", { name: "Organizaciones (1)" }));
    const membership = await screen.findByTestId("pc-membership");
    expect(within(membership).getByText("gremio")).toBeInTheDocument();
    expect(screen.queryByTestId("secret-part")).not.toBeInTheDocument();
  });

  it("opens on Ficha right after creating the PC", async () => {
    const user = userEvent.setup();
    const calls = stubApi((request) => {
      if (request.method === "POST" && request.url.endsWith("/player-characters"))
        return Response.json(kael, { status: 201 });
    });
    const { router } = renderAt(`/campaigns/${campaignId}/player-characters`);

    await user.click(await screen.findByRole("button", { name: "Nuevo PJ" }));
    await user.type(await screen.findByLabelText("Nombre"), "Kael");
    await user.click(screen.getByRole("button", { name: "Crear" }));

    await waitFor(() =>
      expect(router.state.location.pathname).toBe(
        `/campaigns/${campaignId}/player-characters/${kael.id}`,
      ),
    );
    expect(calls.find((call) => call.method === "POST")?.body).toEqual({ name: "Kael" });
    expect(await screen.findByRole("tab", { name: "Ficha" })).toHaveAttribute(
      "aria-selected",
      "true",
    );
    expect(screen.getByLabelText("Jugador")).toBeInTheDocument();
  });

  it("marks a PC inactive from the sheet", async () => {
    const user = userEvent.setup();
    const calls = stubApi((request) => {
      if (request.method === "PATCH") return Response.json({ ...kael, active: false });
    });
    renderAt(`/campaigns/${campaignId}/player-characters/${kael.id}`);

    await user.click(await screen.findByRole("checkbox", { name: "Activo" }));

    await waitFor(() =>
      expect(calls.find((call) => call.method === "PATCH")?.body).toEqual({ active: false }),
    );
    expect(await screen.findByRole("checkbox", { name: "Activo" })).not.toBeChecked();
  });
});
