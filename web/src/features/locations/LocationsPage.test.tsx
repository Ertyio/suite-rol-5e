// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { selectAllText, stubEditorLayout } from "../../components/richTextTestUtils";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const ids = {
  reino: "0190a000-0000-7000-8000-0000000000b1",
  puerto: "0190a000-0000-7000-8000-0000000000b2",
  sirena: "0190a000-0000-7000-8000-0000000000b3",
};

// Reino de Marea (root) and Puerto Gris (root) with La Sirena Varada inside.
const tree = [
  { id: ids.reino, name: "Reino de Marea", children: [] },
  {
    id: ids.puerto,
    name: "Puerto Gris",
    children: [{ id: ids.sirena, name: "La Sirena Varada", children: [] }],
  },
];

const puerto = {
  id: ids.puerto,
  name: "Puerto Gris",
  description: "Puerto de pescadores",
  types: ["ciudad"],
  path: [{ id: ids.puerto, name: "Puerto Gris" }],
  children: [{ id: ids.sirena, name: "La Sirena Varada" }],
};

type Handler = (request: Request) => Response | Promise<Response | undefined> | undefined;

function stubApi(extra: Handler = () => undefined) {
  const calls: { method: string; path: string; body?: unknown }[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const text = await request.clone().text();
    const url = new URL(request.url);
    calls.push({
      method: request.method,
      path: url.pathname + url.search,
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
        contents: { NPC: 0, LOCATION: 3 },
      });
    if (url.pathname === `${base}/locations` && request.method === "GET")
      return Response.json(tree);
    if (url.pathname === `${base}/location-types`) return Response.json(["ciudad", "puerto"]);
    if (url.pathname === `${base}/locations/${ids.puerto}/npcs`) return Response.json([]);
    if (url.pathname === `${base}/locations/${ids.puerto}` && request.method === "GET")
      return Response.json(puerto);
    return Response.json({ type: "about:blank", title: "x", status: 404 }, { status: 404 });
  });
  return calls;
}

function problem(slug: string, status: number) {
  return Response.json(
    { type: `urn:suite-rol-5e:problem:${slug}`, title: slug, status },
    { status, headers: { "content-type": "application/problem+json" } },
  );
}

function renderAt(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
  return { router };
}

const dataTransfer = { setData: () => undefined, effectAllowed: "" };

describe("LocationsPage tree", () => {
  afterEach(() => vi.restoreAllMocks());

  it("shows the roots folded and unfolds and folds a node with the keyboard", async () => {
    const user = userEvent.setup();
    stubApi();
    renderAt(`/campaigns/${campaignId}/locations`);

    const node = await screen.findByRole("treeitem", { name: "Puerto Gris" });
    expect(node).toHaveAttribute("aria-expanded", "false");
    expect(screen.queryByRole("treeitem", { name: "La Sirena Varada" })).not.toBeInTheDocument();
    expect(screen.getByRole("treeitem", { name: "Reino de Marea" })).not.toHaveAttribute(
      "aria-expanded",
    );

    node.focus();
    await user.keyboard("{ArrowRight}");
    expect(node).toHaveAttribute("aria-expanded", "true");
    const child = screen.getByRole("treeitem", { name: "La Sirena Varada" });
    expect(child).toHaveAttribute("aria-level", "2");

    await user.keyboard("{ArrowRight}");
    expect(child).toHaveFocus();
    await user.keyboard("{ArrowLeft}");
    expect(node).toHaveFocus();
    await user.keyboard("{ArrowLeft}");
    expect(node).toHaveAttribute("aria-expanded", "false");
    expect(screen.queryByRole("treeitem", { name: "La Sirena Varada" })).not.toBeInTheDocument();
  });

  it("moves with the arrow keys, Home and End, and opens the sheet with Enter", async () => {
    const user = userEvent.setup();
    stubApi();
    const { router } = renderAt(`/campaigns/${campaignId}/locations`);

    const reino = await screen.findByRole("treeitem", { name: "Reino de Marea" });
    const puertoNode = screen.getByRole("treeitem", { name: "Puerto Gris" });
    reino.focus();
    await user.keyboard("{ArrowDown}");
    expect(puertoNode).toHaveFocus();
    await user.keyboard("{Home}");
    expect(reino).toHaveFocus();
    await user.keyboard("{End}");
    expect(puertoNode).toHaveFocus();
    await user.keyboard("{ArrowUp}");
    expect(reino).toHaveFocus();
    await user.keyboard("{ArrowDown}{Enter}");
    await waitFor(() =>
      expect(router.state.location.pathname).toBe(
        `/campaigns/${campaignId}/locations/${ids.puerto}`,
      ),
    );
  });

  it("unfolds the branch of the location opened from a link", async () => {
    stubApi((request) => {
      if (request.url.endsWith(`/locations/${ids.sirena}`))
        return Response.json({
          id: ids.sirena,
          name: "La Sirena Varada",
          types: [],
          parentId: ids.puerto,
          path: [
            { id: ids.puerto, name: "Puerto Gris" },
            { id: ids.sirena, name: "La Sirena Varada" },
          ],
          children: [],
        });
      if (request.url.endsWith(`/locations/${ids.sirena}/npcs`)) return Response.json([]);
    });
    renderAt(`/campaigns/${campaignId}/locations/${ids.sirena}`);

    expect(await screen.findByRole("treeitem", { name: "La Sirena Varada" })).toHaveAttribute(
      "aria-selected",
      "true",
    );
    expect(await screen.findByTestId("location-path")).toHaveTextContent(
      "Ruta: Puerto Gris › La Sirena Varada",
    );
  });

  it("moves a location onto another one by dragging, then opens it", async () => {
    const calls = stubApi((request) => {
      if (request.method === "PATCH") return Response.json({ ...puerto, parentId: ids.reino });
    });
    const { router } = renderAt(`/campaigns/${campaignId}/locations`);

    await screen.findByRole("treeitem", { name: "Puerto Gris" });
    const row = (id: string) => screen.getByTestId(`location-row-${id}`);
    fireEvent.dragStart(row(ids.puerto), { dataTransfer });
    fireEvent.dragOver(row(ids.reino), { dataTransfer });
    fireEvent.drop(row(ids.reino), { dataTransfer });

    await waitFor(() =>
      expect(router.state.location.pathname).toBe(
        `/campaigns/${campaignId}/locations/${ids.puerto}`,
      ),
    );
    expect(calls.find((c) => c.method === "PATCH")).toMatchObject({
      path: `${base}/locations/${ids.puerto}`,
      body: { parentId: ids.reino },
    });
  });

  it("moves a location to the root by dropping it on the root area", async () => {
    const calls = stubApi((request) => {
      if (request.method === "PATCH") return Response.json({ ...puerto, children: [] });
    });
    renderAt(`/campaigns/${campaignId}/locations/${ids.puerto}`);

    const node = await screen.findByRole("treeitem", { name: "Puerto Gris" });
    fireEvent.keyDown(node, { key: "ArrowRight" });
    await screen.findByRole("treeitem", { name: "La Sirena Varada" });
    fireEvent.dragStart(screen.getByTestId(`location-row-${ids.sirena}`), { dataTransfer });
    const rootArea = screen.getByTestId("location-root-drop");
    fireEvent.dragOver(rootArea, { dataTransfer });
    fireEvent.drop(rootArea, { dataTransfer });

    await waitFor(() => expect(calls.some((c) => c.method === "PATCH")).toBe(true));
    expect(calls.find((c) => c.method === "PATCH")?.body).toEqual({ parentId: null });
  });

  it("does not send a move that leaves the location where it is", async () => {
    const calls = stubApi();
    renderAt(`/campaigns/${campaignId}/locations`);

    await screen.findByRole("treeitem", { name: "Puerto Gris" });
    const rootArea = screen.getByTestId("location-root-drop");
    fireEvent.dragStart(screen.getByTestId(`location-row-${ids.puerto}`), { dataTransfer });
    fireEvent.drop(rootArea, { dataTransfer });

    expect(calls.some((c) => c.method === "PATCH")).toBe(false);
  });

  it("explains a cycle when a location is dropped inside itself", async () => {
    stubApi((request) => {
      if (request.method === "PATCH") return problem("location-cycle", 409);
    });
    renderAt(`/campaigns/${campaignId}/locations`);

    await screen.findByRole("treeitem", { name: "Puerto Gris" });
    const row = screen.getByTestId(`location-row-${ids.puerto}`);
    fireEvent.dragStart(row, { dataTransfer });
    fireEvent.drop(row, { dataTransfer });

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Una ubicación no puede estar dentro de sí misma ni de una de las ubicaciones que contiene.",
    );
  });
});

describe("LocationSheet", () => {
  beforeAll(stubEditorLayout);
  afterEach(() => vi.restoreAllMocks());

  it("shows the path, children and fields and saves a description on blur without a button", async () => {
    const user = userEvent.setup();
    const calls = stubApi((request) => {
      if (request.method === "PATCH")
        return Response.json({ ...puerto, description: "**Puerto de pescadores**" });
    });
    renderAt(`/campaigns/${campaignId}/locations/${ids.puerto}`);

    const description = await screen.findByLabelText("Descripción");
    await waitFor(() => expect(description).toHaveTextContent("Puerto de pescadores"));
    expect(screen.getByTestId("location-path")).toHaveTextContent("Ruta: Puerto Gris");
    expect(
      within(screen.getByTestId("location-children")).getByText("La Sirena Varada"),
    ).toBeInTheDocument();
    expect(
      screen.getByLabelText("Quitar el tipo ciudad", { selector: "button" }),
    ).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Guardar" })).not.toBeInTheDocument();

    selectAllText(description);
    await user.click(screen.getByRole("button", { name: "Negrita" }));
    await user.tab();

    await waitFor(() => expect(calls.some((c) => c.method === "PATCH")).toBe(true));
    expect(calls.filter((c) => c.method === "PATCH").map((c) => c.body)).toEqual([
      { description: "**Puerto de pescadores**" },
    ]);
    expect(await screen.findByText("Guardado")).toBeInTheDocument();
  });

  it("opens the duplicate-name dialog on a repeated name and restores the name when cancelled", async () => {
    const user = userEvent.setup();
    stubApi((request) => {
      if (request.method === "PATCH")
        return Response.json(
          {
            type: "urn:suite-rol-5e:problem:duplicate-name",
            title: "dup",
            status: 409,
            matches: [{ id: ids.reino, name: "Reino de Marea" }],
          },
          { status: 409, headers: { "content-type": "application/problem+json" } },
        );
    });
    renderAt(`/campaigns/${campaignId}/locations/${ids.puerto}`);

    const name = await screen.findByLabelText("Nombre");
    await waitFor(() => expect(name).toHaveValue("Puerto Gris"));
    await user.clear(name);
    await user.type(name, "reino de marea{Enter}");

    const dialog = await screen.findByRole("dialog");
    expect(
      within(dialog).getByRole("button", { name: "Abrir Reino de Marea" }),
    ).toBeInTheDocument();
    await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
    await waitFor(() => expect(name).toHaveValue("Puerto Gris"));
  });

  it("saves types as soon as one is added", async () => {
    const user = userEvent.setup();
    const calls = stubApi((request) => {
      if (request.method === "PATCH")
        return Response.json({ ...puerto, types: ["ciudad", "puerto"] });
    });
    renderAt(`/campaigns/${campaignId}/locations/${ids.puerto}`);

    const types = await screen.findByLabelText("Tipos", { exact: true });
    await user.type(types, "puerto{Enter}");

    await waitFor(() =>
      expect(calls.filter((c) => c.method === "PATCH").map((c) => c.body)).toEqual([
        { types: ["ciudad", "puerto"] },
      ]),
    );
  });

  it("moves the location to the root when the Inside selector is cleared", async () => {
    const user = userEvent.setup();
    const inside = {
      ...puerto,
      parentId: ids.reino,
      path: [
        { id: ids.reino, name: "Reino de Marea" },
        { id: ids.puerto, name: "Puerto Gris" },
      ],
    };
    const calls = stubApi((request) => {
      if (request.method === "PATCH") return Response.json({ ...puerto, parentId: null });
      if (request.method === "GET" && request.url.endsWith(`/locations/${ids.puerto}`))
        return Response.json(inside);
    });
    renderAt(`/campaigns/${campaignId}/locations/${ids.puerto}`);

    const select = await screen.findByRole("combobox", { name: "Dentro de" });
    await waitFor(() => expect(select).toHaveValue("Reino de Marea"));
    await user.click(screen.getByLabelText("Quitar la selección"));

    await waitFor(() =>
      expect(calls.filter((c) => c.method === "PATCH").map((c) => c.body)).toEqual([
        { parentId: null },
      ]),
    );
  });

  it("lists the NPCs of the location, with those of contained locations on request, and creates one here", async () => {
    const user = userEvent.setup();
    const calls = stubApi((request) => {
      const url = new URL(request.url);
      if (url.pathname === `${base}/locations/${ids.puerto}/npcs` && request.method === "GET") {
        return Response.json(
          url.searchParams.get("includeContained") === "true"
            ? [
                {
                  npc: { id: "n1", name: "Brunilda" },
                  location: { id: ids.puerto, name: "Puerto Gris" },
                  relativePath: [],
                },
                {
                  npc: { id: "n2", name: "Elira" },
                  location: { id: ids.sirena, name: "La Sirena Varada" },
                  relativePath: [{ id: ids.sirena, name: "La Sirena Varada" }],
                },
              ]
            : [
                {
                  npc: { id: "n1", name: "Brunilda" },
                  location: { id: ids.puerto, name: "Puerto Gris" },
                  relativePath: [],
                },
              ],
        );
      }
      if (url.pathname === `${base}/locations/${ids.puerto}/npcs` && request.method === "POST")
        return Response.json({ id: "n3", name: "Tomás", roles: [] }, { status: 201 });
    });
    renderAt(`/campaigns/${campaignId}/locations/${ids.puerto}`);

    const list = await screen.findByTestId("location-npcs");
    expect(within(list).getByText("Brunilda")).toBeInTheDocument();
    expect(within(list).queryByText("Elira")).not.toBeInTheDocument();

    // The organizations block has a control with the same name (spec 005 FR-015): pick the people's one, above the
    // NPC and PC groups (spec 011 FR-010).
    const organizations = screen.getByRole("region", { name: "Organizaciones que operan aquí" });
    const people = screen
      .getAllByRole("checkbox", { name: "Incluir las ubicaciones contenidas" })
      .filter((box) => !organizations.contains(box));
    expect(people).toHaveLength(1);
    await user.click(people[0]!);
    expect(await screen.findByText("Elira")).toBeInTheDocument();
    expect(screen.getByText("en La Sirena Varada")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Crear PNJ aquí" }));
    const dialog = await screen.findByRole("dialog");
    await user.type(within(dialog).getByLabelText("Nombre"), "Tomás");
    await user.click(within(dialog).getByRole("button", { name: "Crear" }));

    await waitFor(() => expect(calls.some((c) => c.method === "POST")).toBe(true));
    expect(calls.find((c) => c.method === "POST")?.body).toEqual({ name: "Tomás" });
  });
});

describe("LocationsPage create", () => {
  afterEach(() => vi.restoreAllMocks());

  it("creates a location with only its name and opens its sheet", async () => {
    const user = userEvent.setup();
    const calls = stubApi((request) => {
      if (request.method === "POST")
        return Response.json({ ...puerto, id: ids.puerto, name: "Puerto Gris" }, { status: 201 });
    });
    const { router } = renderAt(`/campaigns/${campaignId}/locations`);

    await user.click(await screen.findByRole("button", { name: "Nueva ubicación" }));
    await user.type(await screen.findByLabelText("Nombre"), "Puerto Gris");
    await user.click(screen.getByRole("button", { name: "Crear" }));

    await waitFor(() =>
      expect(router.state.location.pathname).toBe(
        `/campaigns/${campaignId}/locations/${ids.puerto}`,
      ),
    );
    expect(calls.find((c) => c.method === "POST")?.body).toEqual({ name: "Puerto Gris" });
  });
});

describe("LocationsPage type filter (spec 017 FR-019, FR-022, FR-023)", () => {
  afterEach(() => vi.restoreAllMocks());

  it("shows the matches flat with their path while a type is chosen and the tree again without it", async () => {
    Element.prototype.scrollIntoView = () => undefined;
    const user = userEvent.setup();
    const calls = stubApi((request) => {
      const url = new URL(request.url);
      if (url.pathname === `${base}/classification-values`)
        return Response.json({ kind: "TYPE", values: [{ value: "taberna", count: 1 }] });
      if (url.pathname === `${base}/locations` && url.searchParams.has("value"))
        return Response.json([{ id: ids.sirena, name: "La Sirena Varada", children: [] }]);
      return undefined;
    });
    renderAt(`/campaigns/${campaignId}/locations`);

    await screen.findByRole("treeitem", { name: "Puerto Gris" });
    const filter = screen.getByRole("combobox", { name: "Tipo" });
    filter.focus();
    await user.keyboard("{ArrowDown}{Enter}");

    const flat = await screen.findByTestId("location-filtered-list");
    expect(within(flat).getByText("La Sirena Varada")).toBeInTheDocument();
    expect(within(flat).getByText("Puerto Gris › La Sirena Varada")).toBeInTheDocument();
    expect(screen.queryByRole("tree")).not.toBeInTheDocument();
    expect(calls.some((call) => call.path.includes("value=taberna"))).toBe(true);

    // Backspace in the empty search box removes the last chosen value, as a keyboard user would.
    screen.getByRole("combobox", { name: "Tipo" }).focus();
    await user.keyboard("{Backspace}");
    expect(await screen.findByRole("tree")).toBeInTheDocument();
    expect(screen.queryByTestId("location-filtered-list")).not.toBeInTheDocument();
  });

  it("says 'Nada con ese filtro.' and removes the filter with 'Quitar filtros'", async () => {
    Element.prototype.scrollIntoView = () => undefined;
    const user = userEvent.setup();
    stubApi((request) => {
      const url = new URL(request.url);
      if (url.pathname === `${base}/classification-values`)
        return Response.json({ kind: "TYPE", values: [{ value: "taberna", count: 1 }] });
      if (url.pathname === `${base}/locations` && url.searchParams.has("value"))
        return Response.json([]);
      return undefined;
    });
    renderAt(`/campaigns/${campaignId}/locations`);

    await screen.findByRole("treeitem", { name: "Puerto Gris" });
    screen.getByRole("combobox", { name: "Tipo" }).focus();
    await user.keyboard("{ArrowDown}{Enter}");
    expect(await screen.findByText("Nada con ese filtro.")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Quitar filtros" }));
    expect(await screen.findByRole("tree")).toBeInTheDocument();
  });
});
