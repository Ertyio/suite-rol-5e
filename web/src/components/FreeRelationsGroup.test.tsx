// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { AppProviders } from "../app/AppProviders";
import { createAppRouter } from "../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const elira = { id: "0190a000-0000-7000-8000-0000000000a1", type: "NPC", name: "Elira" };
const varo = { id: "0190a000-0000-7000-8000-0000000000a2", type: "NPC", name: "Varo" };
const kael = { id: "0190a000-0000-7000-8000-0000000000a3", type: "PC", name: "Kael" };

function rel(id: string, over: Record<string, unknown>) {
  return {
    id,
    source: elira,
    target: varo,
    label: "hermana de",
    inverseLabel: null,
    categories: ["parentesco"],
    validity: "UNSPECIFIED",
    draft: false,
    description: "Una descripción",
    highlighted: false,
    createdAt: "x",
    updatedAt: "x",
    ...over,
  };
}

function stub(rows: ReturnType<typeof rel>[]) {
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
    if (url.pathname === `${base}/relations`) {
      const id = url.searchParams.get("entityId");
      return Response.json(
        rows
          .filter((row) => row.source.id === id || row.target.id === id)
          .map((row) => ({ source: row.source, target: row.target, relation: row, typed: [] })),
      );
    }
    if (url.pathname === `${base}/npcs`)
      return Response.json([
        { ...elira, roles: [] },
        { ...varo, roles: [] },
      ]);
    if (url.pathname === `${base}/npcs/${elira.id}`) return Response.json({ ...elira, roles: [] });
    if (url.pathname === `${base}/npcs/${varo.id}`) return Response.json({ ...varo, roles: [] });
    if (url.pathname === `${base}/player-characters/${kael.id}`)
      return Response.json({ ...kael, active: true, roles: [] });
    if (url.pathname.endsWith("/npc-roles") || url.pathname.endsWith("/roles"))
      return Response.json([]);
    return Response.json([]);
  });
}

function open(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
  return router;
}

async function group() {
  return await screen.findByRole("region", { name: "Relaciones" });
}

describe("FreeRelationsGroup (spec 011 FR-005 to FR-007)", () => {
  it("reads from the source as 'hermana de → Varo', with the other end as a link and no extras", async () => {
    stub([rel("r1", { highlighted: true })]);
    open(`/campaigns/${campaignId}/npcs/${elira.id}`);
    const g = await group();
    const row = await within(g).findByTestId("free-relation");
    expect(row).toHaveTextContent("★ hermana de → Varo");
    expect(within(row).getByRole("link", { name: "Varo" })).toBeInTheDocument();
    expect(within(g).queryByText("parentesco")).not.toBeInTheDocument();
    expect(within(g).queryByText("Una descripción")).not.toBeInTheDocument();
    expect(within(g).queryByRole("button", { name: /estrella|Destacar/i })).not.toBeInTheDocument();
  });

  it("reads from the target with an inverse label as 'hermano de → Elira'", async () => {
    stub([rel("r1", { inverseLabel: "hermano de" })]);
    open(`/campaigns/${campaignId}/npcs/${varo.id}`);
    expect(await within(await group()).findByTestId("free-relation")).toHaveTextContent(
      "hermano de → Elira",
    );
  });

  it("reads from the target without an inverse label as 'Elira → hermana de'", async () => {
    stub([rel("r1", {})]);
    open(`/campaigns/${campaignId}/npcs/${varo.id}`);
    expect(await within(await group()).findByTestId("free-relation")).toHaveTextContent(
      "Elira → hermana de",
    );
  });

  it("adds the marks Pasada, Futura and Borrador after the text, in the order the API sends", async () => {
    stub([
      rel("r1", { label: "rival de", target: kael, validity: "PAST" }),
      rel("r2", { label: "aliada de", target: varo, validity: "FUTURE" }),
      rel("r3", { label: "amiga de", draft: true }),
    ]);
    open(`/campaigns/${campaignId}/npcs/${elira.id}`);
    const rows = await within(await group()).findAllByTestId("free-relation");
    expect(rows.map((row) => row.textContent)).toEqual([
      "rival de → Kael · Pasada",
      "aliada de → Varo · Futura",
      "amiga de → Varo · Borrador",
    ]);
  });

  it("offers 'Gestionar en Relaciones' as a link to the section filtered by the entity", async () => {
    stub([rel("r1", {})]);
    open(`/campaigns/${campaignId}/npcs/${elira.id}`);
    const link = await within(await group()).findByRole("link", {
      name: "Gestionar en Relaciones",
    });
    expect(link).toHaveAttribute("href", expect.stringContaining(`entity=${elira.id}`));
  });

  it("always has 'Añadir relación' and never 'Añadir en Relaciones' (spec 017 FR-027, FR-029)", async () => {
    stub([]);
    open(`/campaigns/${campaignId}/npcs/${elira.id}`);
    const g = await group();
    expect(await within(g).findByRole("button", { name: "Añadir relación" })).toBeInTheDocument();
    expect(
      within(g).queryByRole("button", { name: "Añadir en Relaciones" }),
    ).not.toBeInTheDocument();
    expect(
      within(g).queryByRole("link", { name: "Gestionar en Relaciones" }),
    ).not.toBeInTheDocument();
  });

  it("keeps 'Añadir relación' beside 'Gestionar en Relaciones' when there are relations (FR-029)", async () => {
    stub([rel("r1", {})]);
    open(`/campaigns/${campaignId}/npcs/${elira.id}`);
    const g = await group();
    expect(await within(g).findByRole("button", { name: "Añadir relación" })).toBeInTheDocument();
    expect(within(g).getByRole("link", { name: "Gestionar en Relaciones" })).toBeInTheDocument();
  });

  it("opens 'Nueva relación' over the sheet from this entity, and gives the focus back when it is cancelled (FR-028)", async () => {
    Element.prototype.scrollIntoView = () => undefined;
    const user = userEvent.setup();
    stub([]);
    const router = open(`/campaigns/${campaignId}/npcs/${elira.id}`);
    const g = await group();
    await user.click(await within(g).findByRole("button", { name: "Añadir relación" }));
    const dialog = await screen.findByRole("dialog", { name: "Nueva relación" });
    await vi.waitFor(() =>
      expect(within(dialog).getByRole("combobox", { name: "Desde" })).toHaveValue("Elira"),
    );
    await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
    await vi.waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/npcs/${elira.id}`);
    await vi.waitFor(() =>
      expect(within(g).getByRole("button", { name: "Añadir relación" })).toHaveFocus(),
    );
  });

  it("shows on the PC sheet as a tab 'Relaciones (1)' after 'PNJs' with the uncut group", async () => {
    const user = userEvent.setup();
    stub([rel("r1", { source: elira, target: kael, label: "rival de", validity: "PAST" })]);
    open(`/campaigns/${campaignId}/player-characters/${kael.id}`);
    const tabs = await screen.findAllByRole("tab");
    const names = tabs.map((tab) => tab.textContent);
    expect(names.indexOf("Relaciones (1)")).toBe(names.indexOf("PNJs (0)") + 1);
    await user.click(screen.getByRole("tab", { name: "Relaciones (1)" }));
    expect(await screen.findByTestId("free-relation")).toHaveTextContent(
      "Elira → rival de · Pasada",
    );
    expect(screen.getByRole("link", { name: "Gestionar en Relaciones" })).toBeInTheDocument();
  });

  it("shows 'Añadir relación' in the PC's tab 'Relaciones (0)'", async () => {
    const user = userEvent.setup();
    stub([]);
    open(`/campaigns/${campaignId}/player-characters/${kael.id}`);
    await user.click(await screen.findByRole("tab", { name: "Relaciones (0)" }));
    expect(await screen.findByRole("button", { name: "Añadir relación" })).toBeInTheDocument();
  });

  it("lists the highlighted free relations in 'Destacadas' of the PC, read-only", async () => {
    stub([
      rel("r1", {
        source: elira,
        target: kael,
        label: "rival de",
        validity: "PAST",
        highlighted: true,
      }),
      rel("r2", { source: kael, target: elira, label: "primo de" }),
    ]);
    open(`/campaigns/${campaignId}/player-characters/${kael.id}`);
    const item = await screen.findByTestId("pc-free-relation");
    expect(item).toHaveTextContent("★ Elira → rival de · Pasada");
    expect(screen.queryByText(/primo de/)).not.toBeInTheDocument();
    expect(within(item).queryByRole("button")).not.toBeInTheDocument();
  });
});
