// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import { stubEditorLayout } from "../../components/richTextTestUtils";

// "Lo tienen" and "Está en" on the object's sheet (spec 016 FR-012, FR-013, FR-016).

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const aguja = { id: "0190a000-0000-7000-8000-0000000000e1", name: "Aguja del Alba", types: [] };
const elira = { id: "0190a000-0000-7000-8000-0000000000a1", name: "Elira", roles: [] };
const kael = { id: "0190a000-0000-7000-8000-0000000000a3", name: "Kael", active: true };
const puerto = { id: "0190a000-0000-7000-8000-0000000000b1", name: "Puerto Gris" };
const almacen = { id: "0190a000-0000-7000-8000-0000000000b2", name: "Almacén del puerto" };

interface Call {
  method: string;
  path: string;
  body?: unknown;
}

interface Holder {
  linkId: string;
  holder: { id: string; type: string; name: string; inactive: boolean };
  quantity?: string;
  unit?: string;
}
interface Place {
  linkId: string;
  location: { id: string; name: string };
  path: { id: string; name: string }[];
  quantity?: string;
  unit?: string;
}

function stubApi({ holders = [], places = [] }: { holders?: Holder[]; places?: Place[] } = {}) {
  const calls: Call[] = [];
  let heldBy = holders;
  let placedIn = places;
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
    if (url.pathname === `${base}/items`) return Response.json([aguja]);
    if (url.pathname === `${base}/items/${aguja.id}`) return Response.json(aguja);
    if (url.pathname === `${base}/npcs`) return Response.json([elira]);
    if (url.pathname === `${base}/player-characters`) return Response.json([kael]);
    if (url.pathname === `${base}/locations`)
      return Response.json([{ ...puerto, children: [{ ...almacen, children: [] }] }]);
    if (url.pathname === `${base}/items/${aguja.id}/holders` && request.method === "GET")
      return Response.json(heldBy);
    if (url.pathname === `${base}/items/${aguja.id}/locations` && request.method === "GET")
      return Response.json(placedIn);
    const holder = url.pathname.match(/\/holders\/([^/]+)$/);
    if (holder && request.method === "PUT") {
      const who = holder[1] === kael.id ? kael : elira;
      heldBy = [
        ...heldBy,
        {
          linkId: "l-new",
          holder: {
            id: who.id,
            type: who.id === kael.id ? "PC" : "NPC",
            name: who.name,
            inactive: false,
          },
          ...(JSON.parse(text) as object),
        },
      ];
      return new Response(null, { status: 204 });
    }
    const place = url.pathname.match(/\/locations\/([^/]+)$/);
    if (place && request.method === "PUT") {
      placedIn = [
        ...placedIn,
        {
          linkId: "p-new",
          location: almacen,
          path: [puerto, almacen],
          ...(JSON.parse(text) as object),
        },
      ];
      return new Response(null, { status: 204 });
    }
    if (request.method === "DELETE") {
      heldBy = [];
      placedIn = [];
      return new Response(null, { status: 204 });
    }
    return Response.json([]);
  });
  return calls;
}

function renderAt() {
  const router = createAppRouter(
    createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/items/${aguja.id}`] }),
  );
  render(<AppProviders router={router} />);
}

const group = (name: string) => screen.findByRole("region", { name });

describe("Lo tienen and Está en (spec 016 FR-012, FR-013, FR-016)", () => {
  beforeAll(stubEditorLayout);
  afterEach(() => vi.restoreAllMocks());

  it("lists the holders with their type badge and quantity, and offers 'Añadir…', 'Editar' and '×'", async () => {
    stubApi({
      holders: [
        {
          linkId: "l1",
          holder: { id: elira.id, type: "NPC", name: "Elira", inactive: false },
          quantity: "2.5",
          unit: "kg",
        },
        {
          linkId: "l2",
          holder: { id: kael.id, type: "PC", name: "Kael", inactive: false },
        },
      ],
    });
    renderAt();
    const holders = await group("Lo tienen");
    const rows = await within(holders).findAllByRole("listitem");
    expect(rows[0]).toHaveTextContent(/Elira.*PNJ/);
    expect(rows[0]).toHaveTextContent("· 2,5 kg");
    expect(rows[1]).toHaveTextContent(/Kael.*PJ/);
    expect(within(holders).getByRole("button", { name: "Añadir…" })).toBeInTheDocument();
    expect(within(holders).getAllByRole("button", { name: /^Editar / })).toHaveLength(2);
    expect(within(holders).getByRole("button", { name: "Quitar Kael" })).toHaveTextContent("×");
  });

  it("says nobody has it and it is in no location when the groups are empty", async () => {
    stubApi();
    renderAt();
    expect(
      await within(await group("Lo tienen")).findByText("Nadie lo tiene."),
    ).toBeInTheDocument();
    expect(
      await within(await group("Está en")).findByText("No está en ninguna ubicación."),
    ).toBeInTheDocument();
  });

  it("adds a holder with the dialog 'Tiene «…»' and 'Guardar'", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt();
    const holders = await group("Lo tienen");
    await user.click(await within(holders).findByRole("button", { name: "Añadir…" }));
    await user.type(await screen.findByRole("combobox", { name: "PNJ o PJ" }), "Eli");
    await user.click(await screen.findByRole("option", { name: /Elira/, hidden: true }));

    const dialog = await screen.findByRole("dialog", { name: "Tiene «Aguja del Alba»" });
    expect(within(dialog).getByLabelText("Cantidad")).toHaveValue("");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(calls.find((call) => call.method === "PUT")).toMatchObject({
      path: `${base}/items/${aguja.id}/holders/${elira.id}`,
      body: { quantity: null, unit: null },
    });
    expect(await within(holders).findByText("Elira")).toBeInTheDocument();
  });

  it("lists the locations with their quantity and adds one with the dialog 'Está en «…»'", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt();
    const places = await group("Está en");
    await user.click(await within(places).findByRole("button", { name: "Añadir…" }));
    await user.type(await screen.findByRole("combobox", { name: "Ubicación" }), "Alma");
    await user.click(await screen.findByRole("option", { name: /Almacén/, hidden: true }));

    const dialog = await screen.findByRole("dialog", { name: "Está en «Almacén del puerto»" });
    await user.type(within(dialog).getByLabelText("Cantidad"), "120");
    await user.type(within(dialog).getByLabelText("Unidad"), "kg");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(calls.find((call) => call.method === "PUT")).toMatchObject({
      path: `${base}/items/${aguja.id}/locations/${almacen.id}`,
      body: { quantity: "120", unit: "kg" },
    });
    expect(await within(places).findByText("· 120 kg")).toBeInTheDocument();
  });

  it("asks before removing a holder or a location", async () => {
    const user = userEvent.setup();
    stubApi({
      holders: [
        { linkId: "l1", holder: { id: elira.id, type: "NPC", name: "Elira", inactive: false } },
      ],
      places: [{ linkId: "p1", location: almacen, path: [puerto, almacen] }],
    });
    renderAt();
    await user.click(
      await within(await group("Lo tienen")).findByRole("button", { name: "Quitar Elira" }),
    );
    expect(
      await screen.findByRole("dialog", {
        name: "¿Quitar «Aguja del Alba» del inventario de Elira?",
      }),
    ).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Cancelar" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());

    await user.click(
      await within(await group("Está en")).findByRole("button", {
        name: "Quitar Almacén del puerto",
      }),
    );
    expect(
      await screen.findByRole("dialog", {
        name: "¿Quitar «Aguja del Alba» de Almacén del puerto?",
      }),
    ).toBeInTheDocument();
  });
});
