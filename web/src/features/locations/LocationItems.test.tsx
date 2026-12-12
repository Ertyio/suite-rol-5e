// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import { stubEditorLayout } from "../../components/richTextTestUtils";

// "Objetos" on a location's sheet (spec 016 FR-013, FR-016).

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const puerto = { id: "0190a000-0000-7000-8000-0000000000b1", name: "Puerto Gris" };
const almacen = { id: "0190a000-0000-7000-8000-0000000000b2", name: "Almacén del puerto" };
const aguja = { id: "0190a000-0000-7000-8000-0000000000e1", name: "Aguja del Alba", types: [] };
const cuerno = { id: "0190a000-0000-7000-8000-0000000000e2", name: "cuerno de bruma", types: [] };

interface Call {
  method: string;
  path: string;
  query: string;
  body?: unknown;
}

function stubApi(options: { here?: boolean } = {}) {
  const calls: Call[] = [];
  let hereNow = options.here
    ? [{ linkId: "l1", item: cuerno, location: puerto, relativePath: [], quantity: "3" }]
    : [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    const text = request.method === "GET" ? "" : await request.text();
    calls.push({
      method: request.method,
      path: url.pathname,
      query: url.search,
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
    if (url.pathname === `${base}/locations/${puerto.id}`)
      return Response.json({
        ...puerto,
        types: [],
        children: [almacen],
        parentId: null,
        path: [puerto],
      });
    if (url.pathname === `${base}/locations`)
      return Response.json([{ ...puerto, children: [{ ...almacen, children: [] }] }]);
    if (url.pathname.includes("/common-knowledge/blocks/"))
      return Response.json({
        source: { id: puerto.id, type: "LOCATION", name: "Puerto Gris" },
        assignees: [],
      });
    if (url.pathname === `${base}/items`) return Response.json([aguja, cuerno]);
    if (url.pathname === `${base}/locations/${puerto.id}/items`) {
      const contained = url.searchParams.get("includeContained") === "true";
      return Response.json(
        contained
          ? [
              ...hereNow,
              {
                linkId: "l2",
                item: aguja,
                location: almacen,
                relativePath: [almacen],
                unit: "un saco",
              },
            ]
          : hereNow,
      );
    }
    const put = url.pathname.match(/\/items\/([^/]+)\/locations\/([^/]+)$/);
    if (put && request.method === "PUT") {
      const item = [aguja, cuerno].find((candidate) => candidate.id === put[1])!;
      hereNow = [
        ...hereNow,
        { linkId: "l-new", item, location: puerto, relativePath: [], ...JSON.parse(text) },
      ];
      return new Response(null, { status: 204 });
    }
    if (put && request.method === "DELETE") {
      hereNow = [];
      return new Response(null, { status: 204 });
    }
    return Response.json([]);
  });
  return calls;
}

function renderAt() {
  const router = createAppRouter(
    createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/locations/${puerto.id}`] }),
  );
  render(<AppProviders router={router} />);
}

const group = (name: string) => screen.findByRole("region", { name });

describe("The objects of a location (spec 016 FR-013, FR-016)", () => {
  beforeAll(stubEditorLayout);
  afterEach(() => vi.restoreAllMocks());

  it("puts 'Objetos' right after 'PNJs que la frecuentan' and says 'No hay objetos en esta ubicación.'", async () => {
    stubApi();
    renderAt();
    const npcs = await screen.findByRole("region", { name: "PNJs que la frecuentan" });
    const objects = await screen.findByRole("region", { name: "Objetos" });
    const pcs = await screen.findByRole("region", { name: "PJs que la conocen" });
    expect(npcs.compareDocumentPosition(objects) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(objects.compareDocumentPosition(pcs) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(
      await within(objects).findByText("No hay objetos en esta ubicación."),
    ).toBeInTheDocument();
    expect(within(objects).getByRole("button", { name: "Añadir…" })).toBeInTheDocument();
  });

  it("adds an object with the dialog '«…» está aquí', the quantity written with a comma", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt();
    const objects = await group("Objetos");
    await user.click(await within(objects).findByRole("button", { name: "Añadir…" }));
    await user.type(await screen.findByRole("combobox", { name: "Objeto" }), "cuer");
    await user.click(await screen.findByRole("option", { name: "cuerno de bruma", hidden: true }));

    const dialog = await screen.findByRole("dialog", { name: "«cuerno de bruma» está aquí" });
    await user.type(within(dialog).getByLabelText("Cantidad"), "3,5");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(calls.find((call) => call.method === "PUT")).toMatchObject({
      path: `${base}/items/${cuerno.id}/locations/${puerto.id}`,
      body: { quantity: "3.5", unit: null },
    });
    expect(await within(objects).findByText("· 3,5")).toBeInTheDocument();
  });

  it("shows 'en <ruta>' for an object of a contained location, with no actions, after the shared switch", async () => {
    const user = userEvent.setup();
    stubApi({ here: true });
    renderAt();
    const objects = await group("Objetos");
    expect(await within(objects).findByText("cuerno de bruma")).toBeInTheDocument();
    expect(within(objects).queryByText("Aguja del Alba")).toBeNull();

    const boxes = await screen.findAllByRole("checkbox", {
      name: "Incluir las ubicaciones contenidas",
    });
    await user.click(boxes[0]!);
    expect(await within(objects).findByText("en Almacén del puerto")).toBeInTheDocument();
    const rows = within(objects).getAllByRole("listitem");
    expect(rows[1]).toHaveTextContent("Aguja del Alba · un saco");
    expect(within(rows[1]!).queryByRole("button")).toBeNull();
    expect(within(rows[0]!).getByRole("button", { name: "Editar cuerno de bruma" })).toBeVisible();
  });
});
