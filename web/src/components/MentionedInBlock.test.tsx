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

const source = (type: string, id: string, name: string, extra = {}) => ({
  type,
  id,
  name,
  draft: false,
  rumor: false,
  ...extra,
});

function stubApi(initial: unknown[]) {
  let rows = initial;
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
    if (url.pathname === `${base}/entities/${elira.id}/mentioned-in`) return Response.json(rows);
    if (request.method === "PUT" && url.pathname.includes("/about/")) {
      rows = rows.filter(
        (row) => (row as { source: { type: string } }).source.type !== "INFORMATION",
      );
      return new Response(null, { status: 204 });
    }
    if (url.pathname === `${base}/npcs/${elira.id}`)
      return Response.json({ ...elira, roles: [], motivations: null });
    if (url.pathname === `${base}/player-characters/${elira.id}`)
      return Response.json({
        ...elira,
        active: true,
        player: null,
        description: null,
        bonds: null,
      });
    return Response.json([]);
  });
  return calls;
}

function open(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
}

describe("MentionedInBlock", () => {
  afterEach(() => vi.restoreAllMocks());

  it("lists the texts that mention the entity with type, name, field and marks, and links an information row", async () => {
    const calls = stubApi([
      { source: source("INFORMATION", "i1", "Aviso", { draft: true, rumor: true }), field: "text" },
      { source: source("NPC", "n1", "Valther", { disambiguator: "el herrero" }), field: "secret" },
      { source: source("LOCATION", "l1", "Puerto Gris"), field: "description" },
    ]);
    open(`/campaigns/${campaignId}/npcs/${elira.id}`);
    const block = await screen.findByRole("region", { name: "Mencionada en" });
    const rows = within(block).getAllByRole("listitem");
    expect(rows).toHaveLength(3);
    expect(rows[0]).toHaveTextContent("Información");
    expect(rows[0]).toHaveTextContent("Aviso");
    expect(rows[0]).toHaveTextContent("Borrador");
    expect(rows[0]).toHaveTextContent("Rumor");
    // An information item has one text: its row names no field (spec 015 FR-009).
    expect(rows[0]).not.toHaveTextContent("texto");
    expect(within(rows[0]!).getByRole("link", { name: "Aviso" })).toBeInTheDocument();
    expect(rows[1]).toHaveTextContent("PNJ");
    expect(rows[1]).toHaveTextContent("Valther (el herrero)");
    expect(rows[1]).toHaveTextContent("parte secreta");
    expect(rows[2]).toHaveTextContent("Ubicación");
    expect(rows[2]).toHaveTextContent("descripción");
    expect(within(rows[1]!).queryByRole("button", { name: /Vincular/ })).not.toBeInTheDocument();

    await userEvent
      .setup()
      .click(within(rows[0]!).getByRole("button", { name: "Vincular Aviso a esta ficha" }));
    await waitFor(() =>
      expect(calls).toContainEqual({
        method: "PUT",
        path: `${base}/information/i1/about/${elira.id}`,
      }),
    );
    await waitFor(() => expect(within(block).queryByText("Aviso")).not.toBeInTheDocument());
  });

  it("opens a class or trade row on its own sheet with its type badge", async () => {
    stubApi([{ source: source("CHARACTER_CLASS", "k1", "Pícaro"), field: "commonKnowledge" }]);
    open(`/campaigns/${campaignId}/npcs/${elira.id}`);
    const block = await screen.findByRole("region", { name: "Mencionada en" });
    const row = within(block).getByRole("listitem");
    expect(row).toHaveTextContent("Clase u oficio");
    expect(within(row).getByRole("link", { name: "Pícaro" })).toHaveAttribute(
      "href",
      `/campaigns/${campaignId}/character-classes/k1`,
    );
  });

  it("opens a world concept row on its own sheet with its badge (spec 014 FR-006)", async () => {
    stubApi([
      { source: source("WORLD_CONCEPT", "w1", "Lengua de las Mareas"), field: "description" },
      { source: source("WORLD_CONCEPT", "w2", "Mareas Vivas"), field: "secret" },
      { source: source("WORLD_CONCEPT", "w3", "Cantos del Puerto"), field: "commonKnowledge" },
    ]);
    open(`/campaigns/${campaignId}/npcs/${elira.id}`);
    const block = await screen.findByRole("region", { name: "Mencionada en" });
    const rows = within(block).getAllByRole("listitem");
    expect(rows[0]).toHaveTextContent("Concepto");
    expect(rows[0]).toHaveTextContent("Lengua de las Mareas");
    expect(rows[0]).toHaveTextContent("descripción");
    expect(rows[1]).toHaveTextContent("parte secreta");
    expect(rows[2]).toHaveTextContent("conocimiento común");
    expect(within(rows[0]!).getByRole("link", { name: "Lengua de las Mareas" })).toHaveAttribute(
      "href",
      `/campaigns/${campaignId}/concepts/w1`,
    );
  });

  it("names the field of a mention in a common knowledge block", async () => {
    stubApi([
      { source: source("ORGANIZATION", "o1", "Gremio de la Marea"), field: "commonKnowledge" },
    ]);
    open(`/campaigns/${campaignId}/npcs/${elira.id}`);
    const block = await screen.findByRole("region", { name: "Mencionada en" });
    expect(within(block).getByRole("listitem")).toHaveTextContent("conocimiento común");
  });

  it("is not shown when nothing mentions the entity", async () => {
    stubApi([]);
    open(`/campaigns/${campaignId}/npcs/${elira.id}`);
    await screen.findByRole("region", { name: "Información" });
    expect(screen.queryByRole("region", { name: "Mencionada en" })).not.toBeInTheDocument();
  });

  it("is a tab with its count on the PC sheet, which stays with 0 rows", async () => {
    stubApi([{ source: source("NPC", "n1", "Valther"), field: "description" }]);
    open(`/campaigns/${campaignId}/player-characters/${elira.id}`);
    const tab = await screen.findByRole("tab", { name: "Mencionada en (1)" });
    await userEvent.setup().click(tab);
    expect(await screen.findByRole("link", { name: "Valther" })).toBeInTheDocument();
  });

  it("keeps the PC tab with count 0 and says that nothing mentions the character", async () => {
    stubApi([]);
    open(`/campaigns/${campaignId}/player-characters/${elira.id}`);
    const tab = await screen.findByRole("tab", { name: "Mencionada en (0)" });
    await userEvent.setup().click(tab);
    expect(await screen.findByText("Ningún texto la menciona.")).toBeInTheDocument();
  });
});
