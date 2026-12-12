// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import { stubEditorLayout } from "../../components/richTextTestUtils";
import type { Relation } from "./relationText";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const elira = { id: "0190a000-0000-7000-8000-0000000000a1", type: "NPC" as const, name: "Elira" };
const varo = { id: "0190a000-0000-7000-8000-0000000000a2", type: "NPC" as const, name: "Varo" };
const gremio = {
  id: "0190a000-0000-7000-8000-0000000000d1",
  type: "ORGANIZATION" as const,
  name: "Gremio",
};
const puerto = {
  id: "0190a000-0000-7000-8000-0000000000b1",
  type: "LOCATION" as const,
  name: "Puerto Gris",
};
const lena = { id: "0190a000-0000-7000-8000-0000000000c1", type: "PC" as const, name: "Lena" };
const info = { id: "0190a000-0000-7000-8000-0000000000e1", displayName: "El faro está apagado" };
const clazz = { id: "0190a000-0000-7000-8000-0000000000f1", name: "Herrero" };

function relation(patch: Partial<Relation> & { id: string }): Relation {
  return {
    source: elira,
    target: varo,
    label: "hermana de",
    inverseLabel: "hermano de",
    categories: [],
    validity: "UNSPECIFIED",
    draft: false,
    description: null,
    highlighted: false,
    createdAt: "2026-01-01T00:00:00Z",
    updatedAt: "2026-01-01T00:00:00Z",
    ...patch,
  };
}

interface Stub {
  lists: string[];
  writes: { method: string; path: string; body: unknown }[];
}

/** A small in-memory server for the relation routes; `lists` records the list requests. */
function stubApi(initial: Relation[]): Stub {
  let rows = initial.map((row) => ({ ...row }));
  const stub: Stub = { lists: [], writes: [] };
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    const path = url.pathname;
    if (path === base)
      return Response.json({
        id: campaignId,
        name: "La Costa Rota",
        createdAt: "x",
        lastUsedAt: "x",
        contents: {},
      });
    if (path === `${base}/relations` && request.method === "GET") {
      stub.lists.push(url.search);
      const entityId = url.searchParams.get("entityId");
      const other = url.searchParams.get("otherEntityId");
      const category = url.searchParams.get("category");
      const validity = url.searchParams.get("validity");
      // The list answers rows (spec 010): each free relation with no typed links.
      return Response.json(
        rows
          .filter((row) => !entityId || [row.source.id, row.target.id].includes(entityId))
          .filter((row) => !other || [row.source.id, row.target.id].includes(other))
          .filter((row) => !category || row.categories.includes(category))
          .filter((row) => !validity || row.validity === validity)
          .map((row) => ({ source: row.source, target: row.target, relation: row, typed: [] })),
      );
    }
    if (path === `${base}/relations` && request.method === "POST") {
      const body = (await request.json()) as Record<string, unknown>;
      stub.writes.push({ method: "POST", path, body });
      const ends: Relation["source"][] = [elira, varo, gremio, puerto, lena];
      const created = relation({
        id: `new-${rows.length}`,
        source: ends.find((end) => end.id === body.sourceId) ?? elira,
        target: ends.find((end) => end.id === body.targetId) ?? varo,
        label: String(body.label),
        inverseLabel: (body.inverseLabel as string | undefined) ?? null,
      });
      rows = [created, ...rows];
      return Response.json(created, { status: 201 });
    }
    const id = path.match(/\/relations\/([^/]+)$/)?.[1];
    const row = rows.find((candidate) => candidate.id === id);
    if (row && request.method === "GET") return Response.json(row);
    if (row && request.method === "PATCH") {
      const body = (await request.json()) as Record<string, unknown>;
      stub.writes.push({ method: "PATCH", path, body });
      if (body.invert) {
        [row.source, row.target] = [row.target, row.source];
        [row.label, row.inverseLabel] = [row.inverseLabel as string, row.label];
      }
      if (typeof body.highlighted === "boolean") row.highlighted = body.highlighted;
      if (typeof body.label === "string") row.label = body.label;
      return Response.json(row);
    }
    if (row && request.method === "DELETE") {
      stub.writes.push({ method: "DELETE", path, body: null });
      rows = rows.filter((candidate) => candidate.id !== id);
      return new Response(null, { status: 204 });
    }
    if (path === `${base}/relation-labels`) {
      const q = url.searchParams.get("q") ?? "";
      return Response.json(
        [
          { text: "hermana de", pairedWith: "hermano de", uses: 2 },
          { text: "rival de", uses: 1 },
        ].filter((item) => item.text.includes(q)),
      );
    }
    if (path === `${base}/relation-categories`)
      return Response.json(["parentesco", "amistad", "íntima", "profesional", "Corsarios"]);
    if (path === `${base}/npcs`) return Response.json([elira, varo]);
    if (path === `${base}/player-characters`) return Response.json([{ ...lena, active: true }]);
    if (path === `${base}/locations`) return Response.json([{ ...puerto, children: [] }]);
    if (path === `${base}/organizations`) return Response.json([gremio]);
    if (path === `${base}/information`) return Response.json([info]);
    if (path === `${base}/character-classes`) return Response.json([clazz]);
    return Response.json([]);
  });
  return stub;
}

function open(search = "") {
  const router = createAppRouter(
    createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/relations${search}`] }),
  );
  render(<AppProviders router={router} />);
  return router;
}

function row(title: string) {
  return screen
    .getAllByTestId("relation-row")
    .find((element) => element.getAttribute("data-title") === title);
}

const hermana = relation({ id: "r1" });

/** Opens a combobox and clicks an option of its own list (the page has several lists in the document). */
async function pick(
  user: ReturnType<typeof userEvent.setup>,
  input: HTMLElement,
  option: string | RegExp,
) {
  await user.click(input);
  const list = await waitFor(() => {
    const id = input.getAttribute("aria-controls");
    expect(id).toBeTruthy();
    return screen.getAllByRole("listbox", { hidden: true }).find((list) => list.id === id)!;
  });
  await user.click(await within(list).findByRole("option", { name: option, hidden: true }));
}

describe("Relations section", () => {
  beforeAll(() => {
    stubEditorLayout();
    Element.prototype.scrollIntoView = () => undefined;
  });
  afterEach(() => vi.restoreAllMocks());

  it("has the entry 'Relaciones' right after 'Información' and the button 'Nueva relación'", async () => {
    stubApi([]);
    open();
    const nav = await screen.findByRole("navigation", { name: "Secciones de la campaña" });
    const names = within(nav)
      .getAllByRole("link")
      .map((link) => link.textContent);
    expect(names.indexOf("Relaciones")).toBe(names.indexOf("Información") + 1);
    expect(await screen.findByRole("button", { name: "Nueva relación" })).toBeInTheDocument();
  });

  it("says there are no free relations yet", async () => {
    stubApi([]);
    open();
    expect(await screen.findByText("Aún no hay relaciones")).toBeInTheDocument();
  });

  it("says that no relation meets the filter when there are filters", async () => {
    stubApi([hermana]);
    open("?validity=FUTURE");
    expect(await screen.findByText("Ninguna relación cumple el filtro")).toBeInTheDocument();
  });

  it("shows the header with ends as links with their type, chips and marks, then the body", async () => {
    stubApi([
      relation({
        id: "r1",
        categories: ["parentesco"],
        validity: "PAST",
        draft: true,
        description: "Crecieron juntos",
      }),
    ]);
    open();
    const element = await waitFor(() => {
      const found = row("Elira — hermana de → Varo");
      expect(found).toBeDefined();
      return found!;
    });
    expect(within(element).getByRole("link", { name: "Elira" })).toHaveAttribute(
      "href",
      `/campaigns/${campaignId}/npcs/${elira.id}`,
    );
    expect(within(element).getByRole("link", { name: "Varo" })).toBeInTheDocument();
    expect(within(element).getAllByText("PNJ")).toHaveLength(2);
    expect(within(element).getByText("parentesco")).toBeInTheDocument();
    expect(within(element).getByText("Pasada")).toBeInTheDocument();
    expect(within(element).getByText("Borrador")).toBeInTheDocument();
    expect(within(element).queryByText("Desde Varo: hermano de")).not.toBeInTheDocument();

    const user = userEvent.setup();
    await user.click(
      within(element).getByRole("button", {
        name: "Desplegar la relación Elira — hermana de → Varo",
      }),
    );
    expect(within(element).getByText("Desde Varo: hermano de")).toBeInTheDocument();
    expect(await within(element).findByText("Crecieron juntos")).toBeInTheDocument();
    expect(within(element).getByRole("button", { name: "Editar" })).toBeInTheDocument();
    expect(within(element).getByRole("button", { name: "×" })).toBeInTheDocument();
  });

  it("marks a future relation", async () => {
    stubApi([relation({ id: "r1", validity: "FUTURE" })]);
    open();
    const element = await waitFor(() => row("Elira — hermana de → Varo")!);
    expect(within(element).getByText("Futura")).toBeInTheDocument();
  });

  it("has no body inverse line without an inverse label", async () => {
    stubApi([relation({ id: "r1", inverseLabel: null })]);
    open();
    const element = await waitFor(() => row("Elira — hermana de → Varo")!);
    await userEvent
      .setup()
      .click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
    expect(within(element).queryByText(/Desde Varo/)).not.toBeInTheDocument();
  });

  it("shows the whole line of each row, starting with the filtered entity", async () => {
    stubApi([
      hermana,
      relation({ id: "r2", source: varo, target: elira, label: "teme a", inverseLabel: null }),
      relation({ id: "r3", label: "sirve a", inverseLabel: null }),
    ]);
    open(`?entity=${elira.id}`);
    await waitFor(() => expect(row("Elira — hermana de → Varo")).toBeDefined());
    expect(row("Varo — teme a → Elira")).toBeDefined();
    expect(row("Elira — sirve a → Varo")).toBeDefined();
  });

  it("reads from the target with its inverse label, or keeps the stored direction without one", async () => {
    stubApi([
      hermana,
      relation({ id: "r3", label: "sirve a", inverseLabel: null }),
      relation({ id: "r2", source: varo, target: elira, label: "teme a", inverseLabel: null }),
    ]);
    open(`?entity=${varo.id}`);
    await waitFor(() => expect(row("Varo — hermano de → Elira")).toBeDefined());
    expect(row("Elira — sirve a → Varo")).toBeDefined();
    expect(row("Varo — teme a → Elira")).toBeDefined();
  });

  it("shows both ends of every row as links", async () => {
    stubApi([hermana]);
    open(`?entity=${varo.id}`);
    const element = await waitFor(() => {
      const found = row("Varo — hermano de → Elira");
      expect(found).toBeDefined();
      return found!;
    });
    expect(within(element).getByRole("link", { name: "Varo" })).toBeInTheDocument();
    expect(within(element).getByRole("link", { name: "Elira" })).toBeInTheDocument();
  });

  it("keeps the filters in the URL and sends them to the API, whatever the order of the pair", async () => {
    const stub = stubApi([hermana]);
    const router = open();
    const user = userEvent.setup();
    await screen.findByRole("button", { name: /Desplegar la relación/ });

    await pick(user, screen.getByRole("combobox", { name: "Entidad" }), /Varo/);
    await waitFor(() => expect(router.state.location.search).toEqual({ entity: varo.id }));
    await waitFor(() => expect(stub.lists.at(-1)).toBe(`?entityId=${varo.id}`));

    await pick(user, await screen.findByRole("combobox", { name: "Con la entidad" }), /Elira/);
    await waitFor(() =>
      expect(stub.lists.at(-1)).toBe(`?entityId=${varo.id}&otherEntityId=${elira.id}`),
    );
    await waitFor(() => expect(row("Varo — hermano de → Elira")).toBeDefined());

    await pick(user, screen.getByRole("combobox", { name: "Vigencia" }), "Pasada");
    await waitFor(() => expect(router.state.location.search).toMatchObject({ validity: "PAST" }));
    expect(await screen.findByText("Ninguna relación cumple el filtro")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Quitar filtros" }));
    await waitFor(() => expect(router.state.location.search).toEqual({}));
    expect(await screen.findByText("hermana de", { exact: false })).toBeInTheDocument();
  });

  it("reads the filters from the URL, ignoring what it does not know", async () => {
    const stub = stubApi([hermana]);
    open(`?entity=${varo.id}&other=${elira.id}&category=parentesco&validity=PAST&junk=1&x=`);
    await waitFor(() =>
      expect(stub.lists.at(-1)).toBe(
        `?entityId=${varo.id}&otherEntityId=${elira.id}&category=parentesco&validity=PAST`,
      ),
    );
  });

  it("highlights a relation at once with the star and removes the highlight", async () => {
    const stub = stubApi([hermana]);
    open();
    const user = userEvent.setup();
    const star = await screen.findByRole("button", {
      name: "Destacar la relación Elira — hermana de → Varo",
    });
    await user.click(star);
    expect(
      await screen.findByRole("button", {
        name: "Quitar el destacado de la relación Elira — hermana de → Varo",
      }),
    ).toHaveAttribute("aria-pressed", "true");
    expect(stub.writes).toEqual([
      { method: "PATCH", path: `${base}/relations/r1`, body: { highlighted: true } },
    ]);
    await user.click(
      screen.getByRole("button", {
        name: "Quitar el destacado de la relación Elira — hermana de → Varo",
      }),
    );
    await waitFor(() => expect(stub.writes.at(-1)).toMatchObject({ body: { highlighted: false } }));
  });

  it("asks before deleting, shows the relation as its header, and deletes on confirming", async () => {
    const stub = stubApi([relation({ id: "r1", categories: ["parentesco"] })]);
    open();
    const user = userEvent.setup();
    const element = await waitFor(() => row("Elira — hermana de → Varo")!);
    await user.click(within(element).getByRole("button", { name: /Desplegar/ }));
    await user.click(within(element).getByRole("button", { name: "×" }));
    const dialog = await screen.findByRole("dialog");
    expect(within(dialog).getByText(/Elira/)).toBeInTheDocument();
    expect(within(dialog).getByText("parentesco")).toBeInTheDocument();
    expect(within(dialog).queryByRole("link")).not.toBeInTheDocument();

    await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(stub.writes).toEqual([]);

    await user.click(within(row("Elira — hermana de → Varo")!).getByRole("button", { name: "×" }));
    await user.click(
      within(await screen.findByRole("dialog")).getByRole("button", { name: "Eliminar" }),
    );
    expect(await screen.findByText("Aún no hay relaciones")).toBeInTheDocument();
    expect(stub.writes).toEqual([{ method: "DELETE", path: `${base}/relations/r1`, body: null }]);
  });
});

describe("Relation dialog", () => {
  beforeAll(() => {
    stubEditorLayout();
    Element.prototype.scrollIntoView = () => undefined;
  });
  afterEach(() => vi.restoreAllMocks());

  async function openCreate(search = "") {
    const stub = stubApi([hermana]);
    open(search);
    const user = userEvent.setup();
    await user.click(await screen.findByRole("button", { name: "Nueva relación" }));
    const dialog = await screen.findByRole("dialog");
    return { stub, user, dialog };
  }

  async function choose(
    user: ReturnType<typeof userEvent.setup>,
    dialog: HTMLElement,
    field: string,
    option: string | RegExp,
  ) {
    await pick(user, within(dialog).getByRole("combobox", { name: field }), option);
  }

  it("asks only for the two ends and the label, with 'Enriquecer' folded", async () => {
    const { stub, user, dialog } = await openCreate();
    expect(within(dialog).getByRole("combobox", { name: "Desde" })).toBeInTheDocument();
    expect(within(dialog).getByLabelText(/^Etiqueta/)).toBeInTheDocument();
    expect(within(dialog).getByRole("combobox", { name: "Hacia" })).toBeInTheDocument();
    expect(within(dialog).getByRole("button", { name: /Enriquecer/ })).toHaveAttribute(
      "aria-expanded",
      "false",
    );
    expect(within(dialog).queryByLabelText("Etiqueta inversa")).toBeNull();
    const save = within(dialog).getByRole("button", { name: "Guardar" });
    expect(save).toBeDisabled();

    await choose(user, dialog, "Desde", /Elira/);
    await user.type(within(dialog).getByLabelText(/^Etiqueta( \*)?$/), "rival de");
    expect(save).toBeDisabled();
    await choose(user, dialog, "Hacia", /Varo/);
    expect(save).toBeEnabled();
    await user.click(save);
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(stub.writes).toEqual([
      {
        method: "POST",
        path: `${base}/relations`,
        body: { sourceId: elira.id, targetId: varo.id, label: "rival de" },
      },
    ]);
  });

  it("starts with the filtered entity in 'Desde'", async () => {
    const { dialog } = await openCreate(`?entity=${varo.id}`);
    await waitFor(() =>
      expect(within(dialog).getByRole("combobox", { name: "Desde" })).toHaveValue("Varo"),
    );
  });

  it("offers entities of the six types with their badges", async () => {
    const { user, dialog } = await openCreate();
    await user.click(within(dialog).getByRole("combobox", { name: "Desde" }));
    const options = await screen.findAllByRole("option", { hidden: true });
    const text = options.map((option) => option.textContent);
    expect(text).toEqual(
      expect.arrayContaining([
        "LenaPJ",
        "EliraPNJ",
        "Puerto GrisUbicación",
        "GremioOrganización",
        "El faro está apagadoInformación",
        "HerreroClase u oficio",
      ]),
    );
  });

  it("a label suggestion fills only the label, with its inverse as a hint", async () => {
    const { user, dialog } = await openCreate();
    await user.type(within(dialog).getByLabelText(/^Etiqueta( \*)?$/), "herm");
    await user.click(
      await screen.findByRole("option", { name: "hermana de ↔ hermano de", hidden: true }),
    );
    expect(within(dialog).getByLabelText(/^Etiqueta( \*)?$/)).toHaveValue("hermana de");
    await user.click(within(dialog).getByRole("button", { name: /Enriquecer/ }));
    expect(within(dialog).getByLabelText("Etiqueta inversa")).toHaveValue("");
  });

  it("suggests the categories, accepts any text and reuses an existing spelling", async () => {
    const { stub, user, dialog } = await openCreate();
    await choose(user, dialog, "Desde", /Elira/);
    await choose(user, dialog, "Hacia", /Varo/);
    await user.type(within(dialog).getByLabelText(/^Etiqueta( \*)?$/), "rival de");
    await user.click(within(dialog).getByRole("button", { name: /Enriquecer/ }));
    const categories = within(dialog).getByLabelText("Categorías");
    await user.click(categories);
    const list = await waitFor(() => {
      const id = categories.getAttribute("aria-controls");
      expect(id).toBeTruthy();
      return screen.getAllByRole("listbox", { hidden: true }).find((list) => list.id === id)!;
    });
    const options = await within(list).findAllByRole("option", { hidden: true });
    expect(options.map((option) => option.textContent).slice(0, 3)).toEqual([
      "parentesco",
      "amistad",
      "íntima",
    ]);
    await user.type(categories, "Corsarios{Enter}");
    await user.type(categories, "INTIMA{Enter}");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    await waitFor(() => expect(stub.writes).toHaveLength(1));
    expect(stub.writes[0]!.body).toMatchObject({ categories: ["Corsarios", "íntima"] });
  });

  it("opens 'Enriquecer' by itself when editing a relation with an optional value, with the ends fixed", async () => {
    stubApi([relation({ id: "r1", categories: ["parentesco"] })]);
    open();
    const user = userEvent.setup();
    const element = await waitFor(() => row("Elira — hermana de → Varo")!);
    await user.click(within(element).getByRole("button", { name: /Desplegar/ }));
    await user.click(within(element).getByRole("button", { name: "Editar" }));
    const dialog = await screen.findByRole("dialog");
    expect(await within(dialog).findByLabelText("Etiqueta inversa")).toHaveValue("hermano de");
    expect(within(dialog).getByRole("combobox", { name: "Desde" })).toBeDisabled();
    expect(within(dialog).getByRole("combobox", { name: "Hacia" })).toBeDisabled();
    expect(within(dialog).getByText("parentesco")).toBeInTheDocument();
  });

  it("keeps 'Enriquecer' folded when the relation has no optional value", async () => {
    stubApi([relation({ id: "r1", inverseLabel: null })]);
    open();
    const user = userEvent.setup();
    const element = await waitFor(() => row("Elira — hermana de → Varo")!);
    await user.click(within(element).getByRole("button", { name: /Desplegar/ }));
    await user.click(within(element).getByRole("button", { name: "Editar" }));
    const dialog = await screen.findByRole("dialog");
    expect(await within(dialog).findByRole("button", { name: /Enriquecer/ })).toHaveAttribute(
      "aria-expanded",
      "false",
    );
  });

  it("'Leer desde el otro extremo' swaps the ends and the labels and saves with invert", async () => {
    const stub = stubApi([hermana]);
    open();
    const user = userEvent.setup();
    const element = await waitFor(() => row("Elira — hermana de → Varo")!);
    await user.click(within(element).getByRole("button", { name: /Desplegar/ }));
    await user.click(within(element).getByRole("button", { name: "Editar" }));
    const dialog = await screen.findByRole("dialog");
    await user.click(
      await within(dialog).findByRole("button", { name: "Leer desde el otro extremo" }),
    );
    expect(within(dialog).getByRole("combobox", { name: "Desde" })).toHaveValue("Varo");
    expect(within(dialog).getByRole("combobox", { name: "Hacia" })).toHaveValue("Elira");
    expect(within(dialog).getByLabelText(/^Etiqueta( \*)?$/)).toHaveValue("hermano de");
    expect(within(dialog).getByLabelText("Etiqueta inversa")).toHaveValue("hermana de");
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    await waitFor(() => expect(row("Varo — hermano de → Elira")).toBeDefined());
    expect(stub.writes[0]!.body).toMatchObject({
      label: "hermano de",
      inverseLabel: "hermana de",
      invert: true,
    });
  });

  it("does not offer 'Leer desde el otro extremo' without an inverse label", async () => {
    stubApi([relation({ id: "r1", inverseLabel: null })]);
    open();
    const user = userEvent.setup();
    const element = await waitFor(() => row("Elira — hermana de → Varo")!);
    await user.click(within(element).getByRole("button", { name: /Desplegar/ }));
    await user.click(within(element).getByRole("button", { name: "Editar" }));
    const dialog = await screen.findByRole("dialog");
    await within(dialog).findByRole("button", { name: /Enriquecer/ });
    expect(
      within(dialog).queryByRole("button", { name: "Leer desde el otro extremo" }),
    ).not.toBeInTheDocument();
  });

  async function warningFor(typed: string, existing: Relation[] = [hermana]) {
    stubApi(existing);
    open();
    const user = userEvent.setup();
    await user.click(await screen.findByRole("button", { name: "Nueva relación" }));
    const dialog = await screen.findByRole("dialog");
    await choose(user, dialog, "Desde", /Elira/);
    await choose(user, dialog, "Hacia", /Varo/);
    await user.type(within(dialog).getByLabelText(/^Etiqueta( \*)?$/), typed);
    return dialog;
  }

  it.each(["Hermana", "hermana de mi madre"])(
    "warns, without blocking, that '%s' is similar to an existing label (FR-020)",
    async (typed) => {
      const dialog = await warningFor(typed);
      expect(
        await within(dialog).findByText("Ya existe «hermana de» entre Elira y Varo"),
      ).toBeInTheDocument();
      expect(within(dialog).getByRole("button", { name: "Guardar" })).toBeEnabled();
    },
  );

  it("gives no similar-label warning for an equal label ignoring case, or another pair of words", async () => {
    const equal = await warningFor("HERMANA DE");
    await waitFor(() =>
      expect(within(equal).getByLabelText(/^Etiqueta/)).toHaveValue("HERMANA DE"),
    );
    expect(within(equal).queryByTestId("similar-label-warning")).not.toBeInTheDocument();
    await userEvent.setup().clear(within(equal).getByLabelText(/^Etiqueta( \*)?$/));
    await userEvent.setup().type(within(equal).getByLabelText(/^Etiqueta( \*)?$/), "rival de");
    await new Promise((resolve) => setTimeout(resolve, 100));
    expect(within(equal).queryByTestId("similar-label-warning")).not.toBeInTheDocument();
  });

  it("does not compare the relation being edited with itself", async () => {
    stubApi([hermana]);
    open();
    const user = userEvent.setup();
    const element = await waitFor(() => row("Elira — hermana de → Varo")!);
    await user.click(within(element).getByRole("button", { name: /Desplegar/ }));
    await user.click(within(element).getByRole("button", { name: "Editar" }));
    const dialog = await screen.findByRole("dialog");
    const input = await within(dialog).findByLabelText(/^Etiqueta( \*)?$/);
    await user.type(input, " mayor");
    await new Promise((resolve) => setTimeout(resolve, 100));
    expect(within(dialog).queryByTestId("similar-label-warning")).not.toBeInTheDocument();
  });

  it("offers the typed link, and accepting it only marks the basic category", async () => {
    const stub = stubApi([]);
    open();
    const user = userEvent.setup();
    await user.click(await screen.findByRole("button", { name: "Nueva relación" }));
    const dialog = await screen.findByRole("dialog");
    await choose(user, dialog, "Desde", /Elira/);
    await user.type(within(dialog).getByLabelText(/^Etiqueta( \*)?$/), "Miembro de");
    await choose(user, dialog, "Hacia", /Gremio/);
    expect(
      await within(dialog).findByText(
        "También es una relación de ficha: ¿marcar que Elira es miembro de Gremio?",
      ),
    ).toBeInTheDocument();
    const basic = await within(dialog).findByRole("button", { name: "miembro de" });
    expect(basic).toHaveAttribute("aria-pressed", "false");
    await user.click(within(dialog).getByRole("button", { name: "Marcar la categoría" }));
    expect(within(dialog).getByRole("button", { name: "miembro de" })).toHaveAttribute(
      "aria-pressed",
      "true",
    );
    expect(within(dialog).queryByTestId("typed-relation-hint")).not.toBeInTheDocument();
    expect(screen.getByRole("dialog")).toBeInTheDocument();
    expect(stub.writes).toEqual([]);
  });

  it("can ignore the hint and save the free relation", async () => {
    const stub = stubApi([]);
    open();
    const user = userEvent.setup();
    await user.click(await screen.findByRole("button", { name: "Nueva relación" }));
    const dialog = await screen.findByRole("dialog");
    await choose(user, dialog, "Desde", /Elira/);
    await user.type(within(dialog).getByLabelText(/^Etiqueta( \*)?$/), "miembro de");
    await choose(user, dialog, "Hacia", /Gremio/);
    await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
    await waitFor(() => expect(stub.writes).toHaveLength(1));
    await waitFor(() => expect(row("Elira — miembro de → Gremio")).toBeDefined());
  });

  it("shows no hint in the wrong direction", async () => {
    stubApi([]);
    open();
    const user = userEvent.setup();
    await user.click(await screen.findByRole("button", { name: "Nueva relación" }));
    const dialog = await screen.findByRole("dialog");
    await choose(user, dialog, "Desde", /Gremio/);
    await user.type(within(dialog).getByLabelText(/^Etiqueta( \*)?$/), "miembro de");
    await choose(user, dialog, "Hacia", /Elira/);
    expect(screen.queryByTestId("typed-relation-hint")).not.toBeInTheDocument();
  });
});
