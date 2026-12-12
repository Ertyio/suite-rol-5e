// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../app/AppProviders";
import { createAppRouter } from "../app/router";
import { stubEditorLayout } from "./richTextTestUtils";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const elira = { id: "0190a000-0000-7000-8000-0000000000a1", name: "Elira", roles: [] };
const kael = { id: "0190a000-0000-7000-8000-0000000000a3", name: "Kael", active: true, roles: [] };
const aguja = { id: "0190a000-0000-7000-8000-0000000000e1", name: "Aguja del Alba", types: [] };
const lingotes = {
  id: "0190a000-0000-7000-8000-0000000000e2",
  name: "lingotes de vidriacanto",
  types: [],
};

interface Held {
  linkId: string;
  item: { id: string; name: string };
  quantity?: string;
  unit?: string;
}

interface Call {
  method: string;
  path: string;
  body?: unknown;
}

function stubApi(options: { held?: Held[]; rejectQuantity?: boolean } = {}) {
  const calls: Call[] = [];
  let held = options.held ?? [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    const text = request.method === "GET" ? "" : await request.text();
    calls.push({
      method: request.method,
      path: url.pathname,
      body: text ? JSON.parse(text) : undefined,
    });
    if (url.pathname === base)
      return Response.json({
        id: campaignId,
        name: "x",
        createdAt: "x",
        lastUsedAt: "x",
        contents: {},
      });
    if (url.pathname === `${base}/npcs/${elira.id}`) return Response.json(elira);
    if (url.pathname === `${base}/player-characters/${kael.id}`) return Response.json(kael);
    if (url.pathname === `${base}/npcs`) return Response.json([elira]);
    if (url.pathname === `${base}/player-characters`) return Response.json([kael]);
    if (url.pathname === `${base}/items`) return Response.json([aguja, lingotes]);
    if (url.pathname.endsWith(`/${elira.id}/items`) || url.pathname.endsWith(`/${kael.id}/items`))
      return Response.json(held);
    const holder = url.pathname.match(/\/items\/([^/]+)\/holders\/([^/]+)$/);
    if (holder && request.method === "PUT") {
      if (options.rejectQuantity)
        return Response.json(
          {
            type: "urn:suite-rol-5e:problem:validation-failed",
            title: "x",
            status: 400,
            errors: [{ field: "quantity", code: "too-long" }],
          },
          { status: 400, headers: { "content-type": "application/problem+json" } },
        );
      const item = [aguja, lingotes].find((candidate) => candidate.id === holder[1])!;
      const body = JSON.parse(text) as { quantity?: string; unit?: string };
      held = [
        ...held.filter((row) => row.item.id !== item.id),
        { linkId: `link-${item.id}`, item: { id: item.id, name: item.name }, ...body },
      ];
      return new Response(null, { status: 204 });
    }
    if (holder && request.method === "DELETE") {
      held = held.filter((row) => row.item.id !== holder[1]);
      return new Response(null, { status: 204 });
    }
    return Response.json([]);
  });
  return calls;
}

function renderAt(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
}

const npcPath = `/campaigns/${campaignId}/npcs/${elira.id}`;
const pcPath = `/campaigns/${campaignId}/player-characters/${kael.id}?tab=inventory`;

function block() {
  return screen.findByRole("region", { name: "Inventario" });
}

async function openAdd(user: ReturnType<typeof userEvent.setup>, name: string) {
  const inventory = await block();
  await user.click(await within(inventory).findByRole("button", { name: "Añadir al inventario" }));
  await user.type(await screen.findByRole("combobox", { name: "Objeto" }), name.slice(0, 5));
  await user.click(await screen.findByRole("option", { name, hidden: true }));
}

describe("InventoryBlock (spec 016 FR-014, FR-015)", () => {
  beforeAll(stubEditorLayout);
  afterEach(() => vi.restoreAllMocks());

  it("says 'Sin objetos en el inventario.' and offers 'Añadir al inventario' on the NPC's sheet", async () => {
    stubApi();
    renderAt(npcPath);
    const inventory = await block();
    expect(await within(inventory).findByText("Sin objetos en el inventario.")).toBeInTheDocument();
    expect(
      within(inventory).getByRole("button", { name: "Añadir al inventario" }),
    ).toBeInTheDocument();
    expect(
      within(inventory).getByRole("heading", { name: "Inventario", level: 3 }),
    ).toBeInTheDocument();
  });

  it("is the same block, with the same texts, in the PC's tab 'Inventario' after 'Ubicaciones conocidas'", async () => {
    stubApi({ held: [{ linkId: "l1", item: aguja, quantity: "2.5", unit: "kg" }] });
    renderAt(pcPath);
    const inventory = await block();
    expect(await within(inventory).findByText("Aguja del Alba")).toBeInTheDocument();
    expect(
      within(inventory).getByRole("button", { name: "Añadir al inventario" }),
    ).toBeInTheDocument();
    const tabs = (await screen.findAllByRole("tab")).map((tab) => tab.textContent);
    expect(tabs.indexOf("Inventario (1)")).toBe(tabs.indexOf("Ubicaciones conocidas (0)") + 1);
  });

  it("lists each object with its quantity and unit: ' · 2,5 kg', ' · 3', ' · un saco' or nothing", async () => {
    stubApi({
      held: [
        { linkId: "l1", item: { id: "a", name: "Aguja" }, quantity: "2.5", unit: "kg" },
        { linkId: "l2", item: { id: "b", name: "Bolsa" }, quantity: "3" },
        { linkId: "l3", item: { id: "c", name: "Cuerda" }, unit: "un saco" },
        { linkId: "l4", item: { id: "d", name: "Daga" } },
      ],
    });
    renderAt(npcPath);
    const items = within(await screen.findByTestId("inventory")).getAllByRole("listitem");
    expect(items.map((item) => item.textContent?.replace(/Editar|×/g, ""))).toEqual([
      "Aguja · 2,5 kg",
      "Bolsa · 3",
      "Cuerda · un saco",
      "Daga",
    ]);
  });

  it("opens the dialog 'Tiene «…»' with empty 'Cantidad' and 'Unidad' and saves with a point", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt(npcPath);
    await openAdd(user, "lingotes de vidriacanto");

    const dialog = await screen.findByRole("dialog", { name: "Tiene «lingotes de vidriacanto»" });
    expect(within(dialog).getByLabelText("Cantidad")).toHaveValue("");
    expect(within(dialog).getByLabelText("Unidad")).toHaveValue("");
    await user.type(within(dialog).getByLabelText("Cantidad"), "2,50");
    await user.type(within(dialog).getByLabelText("Unidad"), "kg");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));

    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    const put = calls.find((call) => call.method === "PUT");
    expect(put?.path).toBe(`${base}/items/${lingotes.id}/holders/${elira.id}`);
    expect(put?.body).toEqual({ quantity: "2.50", unit: "kg" });
    expect(await screen.findByText("· 2,50 kg")).toBeInTheDocument();
  });

  it("'Cancelar' writes nothing", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt(npcPath);
    await openAdd(user, "lingotes de vidriacanto");
    const dialog = await screen.findByRole("dialog", { name: "Tiene «lingotes de vidriacanto»" });
    await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));

    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(calls.some((call) => call.method === "PUT")).toBe(false);
  });

  it("does not offer the objects already in the inventory", async () => {
    const user = userEvent.setup();
    stubApi({ held: [{ linkId: "l1", item: aguja }] });
    renderAt(npcPath);
    const inventory = await block();
    await user.click(
      await within(inventory).findByRole("button", { name: "Añadir al inventario" }),
    );
    await user.click(await screen.findByRole("combobox", { name: "Objeto" }));
    expect(
      await screen.findByRole("option", { name: "lingotes de vidriacanto", hidden: true }),
    ).toBeInTheDocument();
    expect(screen.queryByRole("option", { name: "Aguja del Alba", hidden: true })).toBeNull();
  });

  it("offers 'Crear objeto «…»' only while no object matches the typed text (FR-015)", async () => {
    const user = userEvent.setup();
    stubApi();
    renderAt(npcPath);
    const inventory = await block();
    await user.click(
      await within(inventory).findByRole("button", { name: "Añadir al inventario" }),
    );
    const box = await screen.findByRole("combobox", { name: "Objeto" });

    await user.type(box, "cuerno de bruma");
    expect(
      await screen.findByRole("option", { name: "Crear objeto «cuerno de bruma»", hidden: true }),
    ).toBeInTheDocument();

    await user.clear(box);
    await user.type(box, "aguja");
    expect(
      await screen.findByRole("option", { name: "Aguja del Alba", hidden: true }),
    ).toBeInTheDocument();
    expect(screen.queryByRole("option", { name: /^Crear objeto/, hidden: true })).toBeNull();
  });

  it("refuses a quantity with a point or zero, and a unit over 20 characters, under their fields", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt(npcPath);
    await openAdd(user, "lingotes de vidriacanto");
    const dialog = await screen.findByRole("dialog", { name: "Tiene «lingotes de vidriacanto»" });
    const message =
      "Escribe un número mayor que cero, con coma para los decimales (hasta 12 cifras y 6 decimales).";

    await user.type(within(dialog).getByLabelText("Cantidad"), "2.5");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    expect(await within(dialog).findByText(message)).toBeInTheDocument();

    await user.clear(within(dialog).getByLabelText("Cantidad"));
    await user.type(within(dialog).getByLabelText("Cantidad"), "0");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    expect(await within(dialog).findByText(message)).toBeInTheDocument();

    await user.clear(within(dialog).getByLabelText("Cantidad"));
    await user.type(within(dialog).getByLabelText("Cantidad"), "2,50");
    await user.type(
      within(dialog).getByLabelText("Unidad"),
      "un cargamento muy pero que muy largo",
    );
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    expect(await within(dialog).findByText("Hasta 20 caracteres.")).toBeInTheDocument();
    expect(within(dialog).queryByText(message)).toBeNull();
    expect(calls.some((call) => call.method === "PUT")).toBe(false);
    expect(dialog).toBeInTheDocument();
  });

  it("shows the same message under 'Cantidad' when the server answers 400", async () => {
    const user = userEvent.setup();
    stubApi({ rejectQuantity: true });
    renderAt(npcPath);
    await openAdd(user, "lingotes de vidriacanto");
    const dialog = await screen.findByRole("dialog", { name: "Tiene «lingotes de vidriacanto»" });
    await user.type(within(dialog).getByLabelText("Cantidad"), "3");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));

    expect(
      await within(dialog).findByText(
        "Escribe un número mayor que cero, con coma para los decimales (hasta 12 cifras y 6 decimales).",
      ),
    ).toBeInTheDocument();
    expect(screen.getByRole("dialog")).toBeInTheDocument();
  });

  it("edits a row with the dialog filled in, the quantity with a comma", async () => {
    const user = userEvent.setup();
    const calls = stubApi({
      held: [{ linkId: "l1", item: aguja, quantity: "0.75", unit: "barras" }],
    });
    renderAt(npcPath);
    const inventory = await block();
    await user.click(
      await within(inventory).findByRole("button", { name: "Editar Aguja del Alba" }),
    );

    const dialog = await screen.findByRole("dialog", { name: "Tiene «Aguja del Alba»" });
    await waitFor(() => expect(within(dialog).getByLabelText("Cantidad")).toHaveValue("0,75"));
    expect(within(dialog).getByLabelText("Unidad")).toHaveValue("barras");
    await user.clear(within(dialog).getByLabelText("Unidad"));
    await user.type(within(dialog).getByLabelText("Unidad"), "piezas");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(calls.find((call) => call.method === "PUT")?.body).toEqual({
      quantity: "0.75",
      unit: "piezas",
    });
  });

  it("asks '¿Quitar «…» del inventario de …?' before removing, and 'Cancelar' keeps the object", async () => {
    const user = userEvent.setup();
    const calls = stubApi({ held: [{ linkId: "l1", item: aguja }] });
    renderAt(npcPath);
    const inventory = await block();
    await user.click(
      await within(inventory).findByRole("button", { name: "Quitar Aguja del Alba" }),
    );

    const dialog = await screen.findByRole("dialog", {
      name: "¿Quitar «Aguja del Alba» del inventario de Elira?",
    });
    await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(calls.some((call) => call.method === "DELETE")).toBe(false);

    await user.click(within(inventory).getByRole("button", { name: "Quitar Aguja del Alba" }));
    await user.click(
      within(await screen.findByRole("dialog")).getByRole("button", { name: "Quitar" }),
    );
    await waitFor(() =>
      expect(calls.find((call) => call.method === "DELETE")?.path).toBe(
        `${base}/items/${aguja.id}/holders/${elira.id}`,
      ),
    );
    expect(await within(inventory).findByText("Sin objetos en el inventario.")).toBeInTheDocument();
  });
});
