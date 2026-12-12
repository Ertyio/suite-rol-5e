// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../app/AppProviders";
import { createAppRouter } from "../app/router";
import { stubEditorLayout } from "./richTextTestUtils";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const npcId = "0190a000-0000-7000-8000-0000000000a1";
const portId = "0190a000-0000-7000-8000-0000000000b1";
const pcId = "0190a000-0000-7000-8000-0000000000c1";
const base = `/api/campaigns/${campaignId}`;

const noLinks = {
  memberships: 0,
  attitudes: 0,
  frequents: 0,
  operatesIn: 0,
  about: 0,
  highlights: 0,
  freeRelations: 0,
};

/** A small server: an NPC with some links and a location with one location inside it. */
function stubApi(options: { failDelete?: boolean; items?: number } = {}) {
  let npcGone = false;
  let portGone = false;
  const calls: string[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    const call = `${request.method} ${url.pathname}${url.search}`;
    calls.push(call);
    const path = url.pathname;
    if (path === base)
      return Response.json({
        id: campaignId,
        name: "x",
        createdAt: "x",
        lastUsedAt: "x",
        contents: {},
      });
    if (path === `${base}/npcs/${npcId}/deletion-impact`)
      return Response.json({
        name: "Elira",
        links: { ...noLinks, frequents: 1, freeRelations: 2, items: options.items ?? 0 },
        mentionedIn: 2,
      });
    if (path === `${base}/locations/${portId}/deletion-impact`) {
      const all = url.searchParams.get("contained") === "delete";
      return Response.json({
        name: "Puerto Gris",
        links: { ...noLinks, frequents: all ? 3 : 1, items: options.items ?? 0 },
        mentionedIn: all ? 4 : 1,
        commonKnowledgeCopies: all ? 3 : 2,
        contained: 1,
      });
    }
    if (path === `${base}/player-characters/${pcId}/deletion-impact`)
      return Response.json({
        name: "Kael",
        links: { ...noLinks, memberships: 1, freeRelations: 1, items: options.items ?? 0 },
        mentionedIn: 0,
        commonKnowledgeCopies: 2,
      });
    if (path === `${base}/player-characters/${pcId}`)
      return Response.json({ id: pcId, name: "Kael", active: true, roles: [] });
    if (path === `${base}/player-characters/${pcId}/common-knowledge`)
      return Response.json({ copies: [], sources: [] });
    if (path === `${base}/common-knowledge/blocks/${portId}`)
      return Response.json({
        source: { id: portId, type: "LOCATION", name: "Puerto Gris" },
        assignees: [],
      });
    if (request.method === "DELETE" && path === `${base}/npcs/${npcId}`) {
      if (options.failDelete)
        return Response.json(
          { type: "urn:suite-rol-5e:problem:not-found", status: 404, title: "x" },
          { status: 404 },
        );
      npcGone = true;
      return new Response(null, { status: 204 });
    }
    if (request.method === "DELETE" && path === `${base}/locations/${portId}`) {
      portGone = true;
      return new Response(null, { status: 204 });
    }
    if (path === `${base}/npcs/${npcId}`)
      return npcGone
        ? Response.json({ status: 404 }, { status: 404 })
        : Response.json({ id: npcId, name: "Elira", roles: [], motivations: null });
    if (path === `${base}/npcs`)
      return Response.json(npcGone ? [] : [{ id: npcId, name: "Elira", roles: [] }]);
    if (path === `${base}/locations/${portId}`)
      return Response.json({
        id: portId,
        name: "Puerto Gris",
        types: [],
        path: [],
        children: [{ id: "c", name: "Muelle" }],
      });
    if (path === `${base}/locations`)
      return Response.json(portGone ? [] : [{ id: portId, name: "Puerto Gris", children: [] }]);
    return Response.json([]);
  });
  return { calls };
}

function open(path: string) {
  const router = createAppRouter(
    createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/${path}`] }),
  );
  render(<AppProviders router={router} />);
  return router;
}

async function chooseDelete(user: ReturnType<typeof userEvent.setup>) {
  await user.click(await screen.findByRole("button", { name: "Menú de la ficha", hidden: true }));
  await user.click(await screen.findByRole("menuitem", { name: "Eliminar", hidden: true }));
  return screen.findByRole("dialog");
}

describe("DeleteEntityDialog", () => {
  beforeAll(stubEditorLayout);
  afterEach(() => vi.restoreAllMocks());

  it("names the entity, counts the links and the texts, and warns it cannot be undone", async () => {
    stubApi();
    open(`npcs/${npcId}`);
    const dialog = await chooseDelete(userEvent.setup());
    expect(await within(dialog).findByText("1 ubicación frecuentada")).toBeInTheDocument();
    expect(within(dialog).getByText("mencionada en 2 textos")).toBeInTheDocument();
    expect(screen.getByText("Eliminar a Elira")).toBeInTheDocument();
    expect(within(dialog).getByText("Las menciones quedarán como texto.")).toBeInTheDocument();
    expect(within(dialog).getByText("No se puede deshacer.")).toBeInTheDocument();
    expect(within(dialog).queryByText(/actitud/)).not.toBeInTheDocument();
  });

  it("counts the free relations of the entity, in the plural (spec 009 FR-019)", async () => {
    stubApi();
    open(`npcs/${npcId}`);
    const dialog = await chooseDelete(userEvent.setup());
    expect(await within(dialog).findByText("2 relaciones libres")).toBeInTheDocument();
  });

  it("counts a single free relation in the singular (spec 009 FR-019)", async () => {
    stubApi();
    open(`player-characters/${pcId}`);
    const dialog = await chooseDelete(userEvent.setup());
    expect(await within(dialog).findByText("1 relación libre")).toBeInTheDocument();
  });

  it("does not mention free relations when there are none (spec 009 FR-019)", async () => {
    stubApi();
    open(`locations/${portId}`);
    const dialog = await chooseDelete(userEvent.setup());
    await within(dialog).findByText(/Contiene 1 ubicación/);
    expect(within(dialog).queryByText(/relaci/)).not.toBeInTheDocument();
  });

  it("says how many PCs keep their copy of the common knowledge of a location (spec 008 FR-004)", async () => {
    stubApi();
    open(`locations/${portId}`);
    const dialog = await chooseDelete(userEvent.setup());
    expect(
      await within(dialog).findByText("2 PJs conservan su copia del conocimiento común"),
    ).toBeInTheDocument();
    expect(within(dialog).queryByText(/roles/)).not.toBeInTheDocument();
  });

  it("says the common knowledge of a PC goes with it, not that PCs keep it (spec 008 FR-020)", async () => {
    stubApi();
    open(`player-characters/${pcId}`);
    const dialog = await chooseDelete(userEvent.setup());
    expect(
      await within(dialog).findByText("2 conocimientos comunes, que se eliminan con él"),
    ).toBeInTheDocument();
    expect(within(dialog).queryByText(/conserva/)).not.toBeInTheDocument();
  });

  it.each([
    [1, "1 objeto en su inventario"],
    [3, "3 objetos en su inventario"],
  ])("counts the objects in the inventory of an NPC (spec 016 FR-019): %i", async (items, text) => {
    stubApi({ items });
    open(`npcs/${npcId}`);
    const dialog = await chooseDelete(userEvent.setup());
    expect(await within(dialog).findByText(text)).toBeInTheDocument();
  });

  it("counts the objects in the inventory of a PC (spec 016 FR-019)", async () => {
    stubApi({ items: 2 });
    open(`player-characters/${pcId}`);
    const dialog = await chooseDelete(userEvent.setup());
    expect(await within(dialog).findByText("2 objetos en su inventario")).toBeInTheDocument();
  });

  it.each([
    [1, "1 objeto en esta ubicación"],
    [2, "2 objetos en esta ubicación"],
  ])("counts the objects in a location (spec 016 FR-019): %i", async (items, text) => {
    stubApi({ items });
    open(`locations/${portId}`);
    const dialog = await chooseDelete(userEvent.setup());
    expect(await within(dialog).findByText(text)).toBeInTheDocument();
  });

  it("does not mention objects when there are none (spec 016 FR-019)", async () => {
    stubApi();
    open(`npcs/${npcId}`);
    const dialog = await chooseDelete(userEvent.setup());
    await within(dialog).findByText("2 relaciones libres");
    expect(within(dialog).queryByText(/objeto/)).not.toBeInTheDocument();
  });

  it("cancelling deletes nothing", async () => {
    const { calls } = stubApi();
    open(`npcs/${npcId}`);
    const user = userEvent.setup();
    const dialog = await chooseDelete(user);
    await user.click(await within(dialog).findByRole("button", { name: "Cancelar" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(calls.some((call) => call.startsWith("DELETE"))).toBe(false);
    expect(screen.getByTestId("npc-heading")).toHaveTextContent("Elira");
  });

  it("deleting closes the sheet and the NPC leaves the list", async () => {
    const { calls } = stubApi();
    const router = open(`npcs/${npcId}`);
    const user = userEvent.setup();
    const dialog = await chooseDelete(user);
    await user.click(await within(dialog).findByRole("button", { name: "Eliminar" }));
    await waitFor(() => expect(screen.queryByTestId("npc-heading")).not.toBeInTheDocument());
    expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/npcs`);
    expect(calls).toContain(`DELETE ${base}/npcs/${npcId}`);
    await waitFor(() =>
      expect(screen.queryByRole("link", { name: /Elira/ })).not.toBeInTheDocument(),
    );
  });

  it("shows the problem and keeps the sheet when the deletion fails", async () => {
    stubApi({ failDelete: true });
    open(`npcs/${npcId}`);
    const user = userEvent.setup();
    const dialog = await chooseDelete(user);
    await user.click(await within(dialog).findByRole("button", { name: "Eliminar" }));
    expect(await within(dialog).findByRole("alert")).toBeInTheDocument();
    expect(screen.getByTestId("npc-heading")).toBeInTheDocument();
  });

  it("reads the impact again every time it opens (form convention)", async () => {
    const { calls } = stubApi();
    open(`npcs/${npcId}`);
    const user = userEvent.setup();
    for (let round = 0; round < 2; round += 1) {
      const dialog = await chooseDelete(user);
      await within(dialog).findByRole("button", { name: "Cancelar" });
      await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    }
    expect(calls.filter((call) => call.includes("deletion-impact"))).toHaveLength(2);
  });

  it("offers two choices for a location with locations inside and reloads the impact for each", async () => {
    const { calls } = stubApi();
    open(`locations/${portId}`);
    const user = userEvent.setup();
    const dialog = await chooseDelete(user);
    expect(await within(dialog).findByText("1 ubicación frecuentada")).toBeInTheDocument();
    expect(within(dialog).queryByRole("button", { name: "Eliminar" })).not.toBeInTheDocument();
    expect(within(dialog).getByRole("button", { name: "Subirlas un nivel" })).toBeInTheDocument();

    await user.click(
      within(dialog).getByRole("button", { name: "Eliminar también las 1 contenidas" }),
    );
    expect(await within(dialog).findByText("3 ubicaciones frecuentadas")).toBeInTheDocument();
    expect(within(dialog).getByText("mencionada en 4 textos")).toBeInTheDocument();
    expect(calls).toContain(`GET ${base}/locations/${portId}/deletion-impact?contained=delete`);

    await user.click(await within(dialog).findByRole("button", { name: "Eliminar" }));
    await waitFor(() => expect(screen.queryByTestId("location-heading")).not.toBeInTheDocument());
    expect(calls).toContain(`DELETE ${base}/locations/${portId}?contained=delete`);
  });

  it("moves the contained locations up when that choice is confirmed", async () => {
    const { calls } = stubApi();
    open(`locations/${portId}`);
    const user = userEvent.setup();
    const dialog = await chooseDelete(user);
    await user.click(await within(dialog).findByRole("button", { name: "Subirlas un nivel" }));
    await user.click(await within(dialog).findByRole("button", { name: "Eliminar" }));
    await waitFor(() =>
      expect(calls).toContain(`DELETE ${base}/locations/${portId}?contained=moveUp`),
    );
  });
});
