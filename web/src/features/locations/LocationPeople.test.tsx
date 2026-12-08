// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const puerto = { id: "0190a000-0000-7000-8000-0000000000b1", name: "Puerto Gris" };
const faro = { id: "0190a000-0000-7000-8000-0000000000b2", name: "Faro" };
const elira = { id: "0190a000-0000-7000-8000-0000000000a1", name: "Elira" };
const varo = { id: "0190a000-0000-7000-8000-0000000000a2", name: "Varo" };
const kael = { id: "0190a000-0000-7000-8000-0000000000a3", name: "Kael", active: true };
const mira = { id: "0190a000-0000-7000-8000-0000000000a4", name: "Mira", active: true };

interface Call {
  method: string;
  path: string;
  query: string;
}

function stub(options: { pcs?: string[]; failDelete?: boolean } = {}) {
  const calls: Call[] = [];
  // Elira frequents Puerto Gris; Mira knows the Faro, inside it; Kael is not linked.
  let npcsHere = [elira.id];
  let pcsHere: string[] = options.pcs ?? [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    calls.push({ method: request.method, path: url.pathname, query: url.search });
    const contained = url.searchParams.get("includeContained") === "true";
    if (url.pathname === base)
      return Response.json({
        id: campaignId,
        name: "x",
        createdAt: "x",
        lastUsedAt: "x",
        contents: {},
      });
    if (url.pathname === `${base}/locations/${puerto.id}`)
      return Response.json({
        ...puerto,
        types: [],
        children: [faro],
        parentId: null,
        path: [puerto],
      });
    if (url.pathname === `${base}/locations`)
      return Response.json([{ ...puerto, children: [{ ...faro, children: [] }] }]);
    if (url.pathname === `${base}/locations/${puerto.id}/npcs`) {
      const own = npcsHere.map((id) => ({
        npc: id === elira.id ? elira : varo,
        location: puerto,
        relativePath: [],
      }));
      return Response.json(
        contained ? [...own, { npc: varo, location: faro, relativePath: [faro] }] : own,
      );
    }
    if (url.pathname === `${base}/locations/${puerto.id}/player-characters`) {
      const own = pcsHere.map(() => ({ pc: kael, location: puerto, relativePath: [] }));
      return Response.json(
        contained ? [...own, { pc: mira, location: faro, relativePath: [faro] }] : own,
      );
    }
    if (url.pathname.includes("/common-knowledge/blocks/"))
      return Response.json({
        source: { id: puerto.id, type: "LOCATION", name: "Puerto Gris" },
        assignees: [],
      });
    if (url.pathname === `${base}/npcs`) return Response.json([elira, varo]);
    if (url.pathname === `${base}/player-characters`) return Response.json([kael, mira]);
    const put = url.pathname.match(/\/(npcs|player-characters)\/([^/]+)\/frequented-locations\//);
    if (put && request.method === "PUT") {
      if (put[1] === "npcs") npcsHere = [...npcsHere, put[2] ?? ""];
      else pcsHere = [...pcsHere, put[2] ?? ""];
      return new Response(null, { status: 204 });
    }
    if (put && request.method === "DELETE" && options.failDelete)
      return Response.json(
        { type: "about:blank", title: "boom", status: 500 },
        { status: 500, headers: { "Content-Type": "application/problem+json" } },
      );
    if (put && request.method === "DELETE") {
      npcsHere = npcsHere.filter((id) => id !== put[2]);
      pcsHere = pcsHere.filter((id) => id !== put[2]);
      return new Response(null, { status: 204 });
    }
    if (url.pathname.endsWith("/npc-roles") || url.pathname.endsWith("/location-types"))
      return Response.json([]);
    return Response.json([]);
  });
  return calls;
}

function open() {
  const router = createAppRouter(
    createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/locations/${puerto.id}`] }),
  );
  render(<AppProviders router={router} />);
}

const group = async (name: string) => await screen.findByRole("region", { name });

/** The people's "Incluir las ubicaciones contenidas": the organizations' group has a checkbox with the same name. */
async function containedBox() {
  const organizations = await screen.findByRole("region", {
    name: "Organizaciones que operan aquí",
  });
  const boxes = await screen.findAllByRole("checkbox", {
    name: "Incluir las ubicaciones contenidas",
  });
  const people = boxes.filter((box) => !organizations.contains(box));
  expect(people).toHaveLength(1);
  return people[0]!;
}

describe("The people of a location (spec 011 FR-010, FR-011)", () => {
  it("puts 'PJs que la conocen' after 'PNJs que la frecuentan'", async () => {
    stub();
    open();
    const npcs = await screen.findByRole("region", { name: "PNJs que la frecuentan" });
    const pcs = await screen.findByRole("region", { name: "PJs que la conocen" });
    expect(npcs.compareDocumentPosition(pcs) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it("puts 'Incluir las ubicaciones contenidas' above both groups, outside them (manual test, 2026-12-08)", async () => {
    stub();
    open();
    const npcs = await screen.findByRole("region", { name: "PNJs que la frecuentan" });
    const pcs = await screen.findByRole("region", { name: "PJs que la conocen" });
    const box = await containedBox();
    expect(npcs).not.toContainElement(box);
    expect(pcs).not.toContainElement(box);
    expect(box.compareDocumentPosition(npcs) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it("applies one 'Incluir las ubicaciones contenidas' checkbox to both groups, showing 'en Faro'", async () => {
    const user = userEvent.setup();
    const calls = stub();
    open();
    const npcs = await group("PNJs que la frecuentan");
    await user.click(await containedBox());
    const pcs = await group("PJs que la conocen");
    expect(await within(pcs).findByText("en Faro")).toBeInTheDocument();
    expect(await within(npcs).findByText("en Faro")).toBeInTheDocument();
    expect(
      calls.filter(
        (c) => c.path.endsWith("/player-characters") && c.query.includes("includeContained=true"),
      ),
    ).not.toHaveLength(0);
  });

  it("has '×' on the rows of the location itself and none on those of a contained location", async () => {
    const user = userEvent.setup();
    stub();
    open();
    const npcs = await group("PNJs que la frecuentan");
    await user.click(await containedBox());
    await within(npcs).findByText("en Faro");
    expect(within(npcs).getByRole("button", { name: "Quitar Elira" })).toBeInTheDocument();
    expect(within(npcs).queryByRole("button", { name: "Quitar Varo" })).not.toBeInTheDocument();
    const pcs = await group("PJs que la conocen");
    await within(pcs).findByText("en Faro");
    expect(within(pcs).queryByRole("button", { name: "Quitar Mira" })).not.toBeInTheDocument();
  });

  it("offers NPCs and PCs as 'Varo PNJ' and 'Kael PJ', without those already linked to this location", async () => {
    const user = userEvent.setup();
    stub();
    open();
    const npcs = await group("PNJs que la frecuentan");
    await user.click(await within(npcs).findByRole("button", { name: "Añadir…" }));
    const names = (await screen.findAllByRole("option", { hidden: true })).map(
      (o) => o.textContent,
    );
    expect(names).toContain("VaroPNJ");
    expect(names).toContain("KaelPJ");
    expect(names).not.toContain("EliraPNJ");
  });

  it("makes an NPC frequent the location when it is picked", async () => {
    const user = userEvent.setup();
    const calls = stub();
    open();
    const npcs = await group("PNJs que la frecuentan");
    await user.click(await within(npcs).findByRole("button", { name: "Añadir…" }));
    await user.click(await screen.findByRole("option", { name: "Varo PNJ", hidden: true }));
    await waitFor(() =>
      expect(
        calls.some(
          (c) =>
            c.method === "PUT" &&
            c.path === `${base}/npcs/${varo.id}/frequented-locations/${puerto.id}`,
        ),
      ).toBe(true),
    );
    expect(await within(npcs).findByRole("link", { name: "Varo" })).toBeInTheDocument();
  });

  it("makes a PC know the location when it is picked, and lists it without a common knowledge button", async () => {
    const user = userEvent.setup();
    const calls = stub();
    open();
    const npcs = await group("PNJs que la frecuentan");
    await user.click(await within(npcs).findByRole("button", { name: "Añadir…" }));
    await user.click(await screen.findByRole("option", { name: "Kael PJ", hidden: true }));
    await waitFor(() =>
      expect(
        calls.some(
          (c) =>
            c.method === "PUT" &&
            c.path === `${base}/player-characters/${kael.id}/frequented-locations/${puerto.id}`,
        ),
      ).toBe(true),
    );
    const pcs = await group("PJs que la conocen");
    expect(await within(pcs).findByRole("link", { name: "Kael" })).toBeInTheDocument();
    expect(within(pcs).getByRole("button", { name: "Quitar Kael" })).toBeInTheDocument();
    expect(within(pcs).queryByRole("button", { name: /conocimiento/i })).not.toBeInTheDocument();
  });

  it("asks '¿Quitar a Elira de Puerto Gris?' with 'Quitar' and 'Cancelar' before deleting", async () => {
    const user = userEvent.setup();
    const calls = stub();
    open();
    const npcs = await group("PNJs que la frecuentan");
    await user.click(await within(npcs).findByRole("button", { name: "Quitar Elira" }));
    const dialog = await screen.findByRole("dialog", { name: "¿Quitar a Elira de Puerto Gris?" });
    expect(calls.some((c) => c.method === "DELETE")).toBe(false);
    await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(calls.some((c) => c.method === "DELETE")).toBe(false);
    await user.click(await within(npcs).findByRole("button", { name: "Quitar Elira" }));
    await user.click(
      within(await screen.findByRole("dialog")).getByRole("button", { name: "Quitar" }),
    );
    await waitFor(() => expect(calls.some((c) => c.method === "DELETE")).toBe(true));
  });

  it("shows a failed write of 'PJs que la conocen' in that group, and keeps the name while the confirmation closes", async () => {
    const user = userEvent.setup();
    stub({ pcs: [kael.id], failDelete: true });
    open();
    const pcs = await group("PJs que la conocen");
    await user.click(await within(pcs).findByRole("button", { name: "Quitar Kael" }));
    const dialog = await screen.findByRole("dialog", { name: "¿Quitar a Kael de Puerto Gris?" });
    await user.click(within(dialog).getByRole("button", { name: "Quitar" }));
    expect(await within(pcs).findByText(/Ocurrió un error inesperado/)).toBeInTheDocument();
    const npcs = await group("PNJs que la frecuentan");
    expect(within(npcs).queryByText(/Ocurrió un error inesperado/)).not.toBeInTheDocument();
    expect(screen.queryByText("¿Quitar a  de Puerto Gris?")).not.toBeInTheDocument();
  });
});
