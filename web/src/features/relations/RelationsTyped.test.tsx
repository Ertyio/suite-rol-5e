// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import { stubEditorLayout } from "../../components/richTextTestUtils";
import type { SectionRow, TypedLink } from "./typedKinds";

// The typed links of the sheets in the "Relaciones" section (spec 010 FR-002 to FR-009).

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const id = (n: number) => `0190a000-0000-7000-8000-00000000${String(n).padStart(4, "0")}`;
const elira = { id: id(1), type: "NPC", name: "Elira" };
const varo = { id: id(2), type: "NPC", name: "Varo" };
const kael = { id: id(3), type: "PC", name: "Kael" };
const gremio = { id: id(4), type: "ORGANIZATION", name: "Gremio" };
const puerto = { id: id(5), type: "LOCATION", name: "Puerto Gris" };
const faro = { id: id(6), type: "LOCATION", name: "Faro" };
const herrero = { id: id(7), type: "CHARACTER_CLASS", name: "Herrero" };

type End = typeof elira;

function typed(kind: string, source: End, target: End, extra: Partial<TypedLink> = {}): TypedLink {
  return {
    key: `${kind}-${source.id}-${target.id}`,
    kind,
    linkId: kind === "INSIDE" ? null : `link-${kind}`,
    source,
    target,
    changedAt: "2026-01-01T00:00:00Z",
    ...extra,
  };
}

function freeRow(source: End, target: End, label: string, links: TypedLink[] = []): SectionRow {
  return {
    source,
    target,
    relation: {
      id: `free-${label}`,
      source,
      target,
      label,
      inverseLabel: null,
      categories: [],
      validity: "UNSPECIFIED",
      draft: false,
      description: null,
      highlighted: false,
      createdAt: "2026-01-01T00:00:00Z",
      updatedAt: "2026-01-01T00:00:00Z",
    },
    typed: links,
  } as SectionRow;
}

function withInverse(row: SectionRow, inverseLabel: string): SectionRow {
  return { ...row, relation: { ...row.relation!, inverseLabel } } as SectionRow;
}

function typedRow(link: TypedLink): SectionRow {
  return { source: link.source, target: link.target, typed: [link] };
}

interface Stub {
  lists: string[];
  writes: { method: string; path: string; body: unknown }[];
}

interface World {
  rows?: SectionRow[];
  /** `GET /locations/{id}` answers by id. */
  locations?: Record<string, { parentId: string | null; path: End[] }>;
  attitudes?: { pc: End; value: string; note: string | null }[];
}

function stubApi(world: World = {}): Stub {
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
      const entity = url.searchParams.get("entityId");
      const other = url.searchParams.get("otherEntityId");
      const ends = (row: SectionRow) => [row.source.id, row.target.id];
      return Response.json(
        (world.rows ?? [])
          .filter((row) => !entity || ends(row).includes(entity))
          .filter((row) => !other || ends(row).includes(other)),
      );
    }
    if (request.method !== "GET") {
      const text = await request.text();
      stub.writes.push({
        method: request.method,
        path: path.replace(base, ""),
        body: text ? JSON.parse(text) : null,
      });
      return request.method === "DELETE"
        ? new Response(null, { status: 204 })
        : new Response(request.method === "PUT" && path.includes("/attitudes/") ? "{}" : null, {
            status: request.method === "PUT" ? 200 : 204,
            headers: { "content-type": "application/json" },
          });
    }
    const location = path.match(/\/locations\/([^/]+)$/)?.[1];
    if (location && world.locations?.[location])
      return Response.json({
        id: location,
        name: "x",
        types: [],
        children: [],
        ...world.locations[location],
      });
    if (path.endsWith("/attitudes")) return Response.json(world.attitudes ?? []);
    if (path === `${base}/npcs`) return Response.json([elira, varo]);
    if (path === `${base}/player-characters`) return Response.json([{ ...kael, active: true }]);
    if (path === `${base}/locations`)
      return Response.json([puerto, faro].map((place) => ({ ...place, children: [] })));
    if (path === `${base}/organizations`) return Response.json([gremio]);
    if (path === `${base}/character-classes`) return Response.json([herrero]);
    if (path === `${base}/relation-categories`) return Response.json(["parentesco"]);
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

async function findRow(title: string) {
  return waitFor(() => {
    const found = row(title);
    expect(found).toBeDefined();
    return found!;
  });
}

type User = ReturnType<typeof userEvent.setup>;

/** Opens a selector and returns its own list (the page has several lists in the document). */
async function openList(user: User, input: HTMLElement) {
  await user.click(input);
  return waitFor(() => {
    const listId = input.getAttribute("aria-controls");
    expect(listId).toBeTruthy();
    return screen.getAllByRole("listbox", { hidden: true }).find((item) => item.id === listId)!;
  });
}

async function pick(user: User, input: HTMLElement, option: string | RegExp) {
  const list = await openList(user, input);
  await user.click(await within(list).findByRole("option", { name: option, hidden: true }));
}

async function openDialog(from: string, to: string) {
  const user = userEvent.setup();
  await user.click(await screen.findByRole("button", { name: "Nueva relación" }));
  const dialog = await screen.findByRole("dialog");
  await pick(user, within(dialog).getByRole("combobox", { name: "Desde" }), new RegExp(`^${from}`));
  await pick(user, within(dialog).getByRole("combobox", { name: "Hacia" }), new RegExp(`^${to}`));
  return { user, dialog };
}

const lineButtons = (dialog: HTMLElement) =>
  within(dialog)
    .queryAllByTestId("typed-button")
    .map((button) => button.textContent);

describe("Typed relations in the section", () => {
  beforeAll(() => {
    stubEditorLayout();
    Element.prototype.scrollIntoView = () => undefined;
  });
  afterEach(() => vi.restoreAllMocks());

  describe("rows and chips (FR-002, FR-003)", () => {
    it("shows the typed chip filled, with its icon, before the categories of a free row", async () => {
      const link = typed("MEMBER_OF", elira, gremio);
      const free = freeRow(elira, gremio, "maestra en", [link]);
      free.relation = { ...free.relation!, categories: ["gremios"] } as never;
      stubApi({ rows: [free] });
      open();
      const element = await findRow("Elira — maestra en → Gremio");
      const chip = within(element).getByTestId("typed-chip");
      expect(chip).toHaveTextContent("miembro de");
      expect(chip.className).toContain("mantine-Badge-root");
      expect(chip).toHaveAttribute("data-variant", "filled");
      expect(within(chip).getByTestId("typed-chip-icon")).toBeInTheDocument();
      const category = within(element).getByTestId("relation-category");
      expect(
        chip.compareDocumentPosition(category) & Node.DOCUMENT_POSITION_FOLLOWING,
      ).toBeTruthy();
      expect(row("Elira — miembro de → Gremio")).toBeUndefined();
    });

    it("gives a typed link with no free row its own row, without star, validity or draft", async () => {
      stubApi({
        rows: [
          typedRow(
            typed("ATTITUDE_TOWARDS", elira, kael, {
              attitude: "TRUSTS",
              note: "Le debe un favor",
            }),
          ),
        ],
      });
      open();
      const element = await findRow("Elira — actitud hacia → Kael");
      expect(within(element).getByTestId("typed-chip")).toHaveTextContent("actitud hacia · Confía");
      expect(within(element).queryByRole("button", { name: /Destacar/ })).toBeNull();
      expect(within(element).queryByText(/Borrador|Vigente|Pasada|Futura/)).toBeNull();
      await userEvent
        .setup()
        .click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      expect(within(element).getByText("Le debe un favor")).toBeInTheDocument();
      expect(within(element).getByRole("button", { name: "Editar actitud" })).toBeInTheDocument();
      expect(within(element).getByRole("button", { name: "Quitar" })).toBeInTheDocument();
    });

    it("reads every row and chip from the filtered entity", async () => {
      stubApi({
        rows: [
          typedRow(typed("MEMBER_OF", kael, gremio)),
          withInverse(
            freeRow(elira, gremio, "maestra en", [typed("MEMBER_OF", elira, gremio)]),
            "tiene como maestra",
          ),
        ],
      });
      open(`?entity=${gremio.id}`);
      const only = await findRow("tiene como miembro: Kael");
      expect(within(only).getByTestId("typed-chip")).toHaveTextContent("tiene como miembro");
      const free = await findRow("tiene como maestra: Elira");
      expect(within(free).getByTestId("typed-chip")).toHaveTextContent("tiene como miembro");
    });

    it("reads a typed row from its source when that is the filtered entity", async () => {
      stubApi({
        rows: [typedRow(typed("ATTITUDE_TOWARDS", elira, kael, { attitude: "HOSTILE" }))],
      });
      open(`?entity=${kael.id}`);
      const element = await findRow("actitud de: Elira");
      expect(within(element).getByTestId("typed-chip")).toHaveTextContent("actitud de · Hostil");
    });

    it("has no icon library: each kind draws its own icon", async () => {
      stubApi({
        rows: [
          typedRow(typed("FREQUENTS", elira, puerto)),
          typedRow(typed("ROLE", elira, herrero)),
        ],
      });
      open();
      await findRow("Elira — frecuenta → Puerto Gris");
      const row2 = await findRow("Elira — tiene el rol → Herrero");
      expect(within(row2).getByTestId("typed-chip")).toHaveTextContent("rol");
    });
  });

  describe("filters (FR-004)", () => {
    it("offers 'Clase' with Todas, Libres and De ficha, defaulting to Todas, and keeps it in the URL", async () => {
      const stub = stubApi({ rows: [typedRow(typed("MEMBER_OF", elira, gremio))] });
      const router = open();
      const user = userEvent.setup();
      const clase = await screen.findByRole("combobox", { name: "Clase" });
      expect(clase).toHaveValue("Todas");
      const list = await openList(user, clase);
      const options = within(list).getAllByRole("option", { hidden: true });
      expect(options.map((option) => option.textContent)).toEqual(["Todas", "Libres", "De ficha"]);
      await user.click(within(list).getByRole("option", { name: "De ficha", hidden: true }));
      await waitFor(() => expect(router.state.location.search).toEqual({ kind: "typed" }));
      await waitFor(() => expect(stub.lists.at(-1)).toContain("kind=TYPED"));
      expect(screen.getByRole("button", { name: "Quitar filtros" })).toBeInTheDocument();
    });

    it("starts from a 'kind' in the address and ignores a wrong one", async () => {
      const stub = stubApi();
      open("?kind=free");
      await screen.findByRole("combobox", { name: "Clase" });
      await waitFor(() => expect(stub.lists[0]).toContain("kind=FREE"));
      expect(screen.getByRole("combobox", { name: "Clase" })).toHaveValue("Libres");
    });

    it("lists the group 'De ficha' with the seven kinds before the free categories", async () => {
      const stub = stubApi();
      const router = open();
      const user = userEvent.setup();
      const list = await openList(user, await screen.findByRole("combobox", { name: "Categoría" }));
      const options = within(list)
        .getAllByRole("option", { hidden: true })
        .map((option) => option.textContent);
      expect(options).toEqual([
        "miembro de",
        "frecuenta",
        "conoce",
        "opera en",
        "dentro de",
        "actitud hacia",
        "rol",
        "parentesco",
      ]);
      expect(
        screen.getByText("De ficha", { selector: ".mantine-Select-groupLabel" }),
      ).toBeInTheDocument();
      await user.click(within(list).getByRole("option", { name: "dentro de", hidden: true }));
      await waitFor(() => expect(router.state.location.search).toEqual({ typedKind: "INSIDE" }));
      await waitFor(() => expect(stub.lists.at(-1)).toContain("typedKind=INSIDE"));
    });

    it("sends a free category as 'category' and a typed kind as 'typedKind'", async () => {
      const stub = stubApi();
      open("?category=parentesco");
      await waitFor(() => expect(stub.lists[0]).toContain("category=parentesco"));
      expect(stub.lists[0]).not.toContain("typedKind");
    });

    it("says that no relation meets the filter when the filters leave nothing", async () => {
      stubApi({ rows: [] });
      open("?kind=typed");
      expect(await screen.findByText("Ninguna relación cumple el filtro")).toBeInTheDocument();
    });
  });

  describe("the line 'Relación de ficha:' (FR-007)", () => {
    it("offers 'miembro de' between an NPC and an organization and creates it", async () => {
      const stub = stubApi();
      open();
      const { user, dialog } = await openDialog("Elira", "Gremio");
      await waitFor(() => expect(lineButtons(dialog)).toEqual(["miembro de"]));
      expect(within(dialog).getByText("Relación de ficha:")).toBeInTheDocument();
      await user.click(within(dialog).getByRole("button", { name: "miembro de" }));
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes).toEqual([
        { method: "PUT", path: `/organizations/${gremio.id}/members/${elira.id}`, body: null },
      ]);
    });

    it.each([
      ["Gremio", "Elira"],
      ["Elira", "Varo"],
    ])("offers nothing from %s to %s", async (from, to) => {
      stubApi();
      open();
      const { dialog } = await openDialog(from, to);
      await new Promise((resolve) => setTimeout(resolve, 100));
      expect(within(dialog).queryByText("Relación de ficha:")).toBeNull();
    });

    it("does not offer the kind that already exists in that direction", async () => {
      stubApi({ rows: [typedRow(typed("MEMBER_OF", elira, gremio))] });
      open();
      const { dialog } = await openDialog("Elira", "Gremio");
      await screen.findByTestId("typed-notice");
      expect(lineButtons(dialog)).toEqual([]);
    });

    it("offers the matching kind for each pair of types", async () => {
      stubApi();
      open();
      const { dialog } = await openDialog("Elira", "Puerto Gris");
      await waitFor(() => expect(lineButtons(dialog)).toEqual(["frecuenta"]));
    });

    it("offers 'dentro de' only for a source without parent and a target not inside it", async () => {
      stubApi({
        locations: {
          [puerto.id]: { parentId: null, path: [puerto] },
          [faro.id]: { parentId: null, path: [faro] },
        },
      });
      open();
      const { user, dialog } = await openDialog("Puerto Gris", "Faro");
      await waitFor(() => expect(lineButtons(dialog)).toEqual(["dentro de"]));
      await user.click(within(dialog).getByRole("button", { name: "dentro de" }));
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    });

    it("does not offer 'dentro de' to a location that has a parent", async () => {
      stubApi({
        locations: {
          [puerto.id]: { parentId: faro.id, path: [faro, puerto] },
          [faro.id]: { parentId: null, path: [faro] },
        },
      });
      open();
      const { dialog } = await openDialog("Puerto Gris", "Faro");
      await new Promise((resolve) => setTimeout(resolve, 100));
      expect(lineButtons(dialog)).toEqual([]);
    });

    it("does not offer 'dentro de' when the target is inside the source", async () => {
      stubApi({
        locations: {
          [puerto.id]: { parentId: null, path: [puerto] },
          [faro.id]: { parentId: puerto.id, path: [puerto, faro] },
        },
      });
      open();
      const { dialog } = await openDialog("Puerto Gris", "Faro");
      await new Promise((resolve) => setTimeout(resolve, 100));
      expect(lineButtons(dialog)).toEqual([]);
    });

    it("sends 'dentro de' as the location PATCH with its parent", async () => {
      const stub = stubApi({
        locations: {
          [puerto.id]: { parentId: null, path: [puerto] },
          [faro.id]: { parentId: null, path: [faro] },
        },
      });
      open();
      const { user, dialog } = await openDialog("Puerto Gris", "Faro");
      await waitFor(() => expect(lineButtons(dialog)).toEqual(["dentro de"]));
      await user.click(within(dialog).getByRole("button", { name: "dentro de" }));
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]).toEqual({
        method: "PATCH",
        path: `/locations/${puerto.id}`,
        body: { parentId: faro.id },
      });
    });

    it("asks the value of an attitude first, then creates it and closes", async () => {
      const stub = stubApi();
      open();
      const { user, dialog } = await openDialog("Elira", "Kael");
      await waitFor(() => expect(lineButtons(dialog)).toEqual(["actitud hacia"]));
      await user.click(within(dialog).getByRole("button", { name: "actitud hacia" }));
      const attitude = (await screen.findAllByRole("dialog")).at(-1)!;
      const save = within(attitude).getByRole("button", { name: "Guardar" });
      expect(save).toBeDisabled();
      expect(stub.writes).toEqual([]);
      await user.selectOptions(within(attitude).getByLabelText(/^Actitud/), "TRUSTS");
      await user.type(within(attitude).getByLabelText("Nota"), "Le debe un favor");
      await user.click(save);
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes).toEqual([
        {
          method: "PUT",
          path: `/npcs/${elira.id}/attitudes/${kael.id}`,
          body: { value: "TRUSTS", note: "Le debe un favor" },
        },
      ]);
    });

    it("sends no note when the note of the attitude is empty", async () => {
      const stub = stubApi();
      open();
      const { user, dialog } = await openDialog("Elira", "Kael");
      await waitFor(() => expect(lineButtons(dialog)).toEqual(["actitud hacia"]));
      await user.click(within(dialog).getByRole("button", { name: "actitud hacia" }));
      const attitude = (await screen.findAllByRole("dialog")).at(-1)!;
      await user.selectOptions(within(attitude).getByLabelText(/^Actitud/), "HOSTILE");
      await user.type(within(attitude).getByLabelText("Nota"), "{Enter}");
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]!.body).toEqual({ value: "HOSTILE", note: null });
    });
  });

  describe("the notice of existing typed links (FR-009)", () => {
    it("names the typed link that already joins the two ends and never blocks saving", async () => {
      stubApi({ rows: [typedRow(typed("MEMBER_OF", elira, gremio))] });
      open();
      const { dialog } = await openDialog("Elira", "Gremio");
      const notice = await within(dialog).findByTestId("typed-notice");
      expect(notice).toHaveTextContent(
        "Elira ya es miembro de Gremio. Añade lo que esta relación tiene de propio.",
      );
      expect(within(dialog).getByRole("button", { name: "Guardar" })).toBeDisabled();
      await userEvent.setup().type(within(dialog).getByLabelText(/^Etiqueta( \*)?$/), "maestra en");
      expect(within(dialog).getByRole("button", { name: "Guardar" })).toBeEnabled();
    });

    it("says nothing about a typed link in the other direction or about other ends", async () => {
      stubApi({ rows: [typedRow(typed("MEMBER_OF", varo, gremio))] });
      open();
      const { dialog } = await openDialog("Elira", "Gremio");
      await waitFor(() => expect(lineButtons(dialog)).toEqual(["miembro de"]));
      expect(within(dialog).queryByTestId("typed-notice")).toBeNull();
    });

    it("joins several sentences with a comma and 'y'", async () => {
      stubApi({
        rows: [
          {
            source: elira,
            target: gremio,
            typed: [typed("MEMBER_OF", elira, gremio), typed("OPERATES_IN", elira, gremio)],
          },
        ],
      });
      open();
      const { dialog } = await openDialog("Elira", "Gremio");
      const notice = await within(dialog).findByTestId("typed-notice");
      expect(notice).toHaveTextContent(
        "Elira ya es miembro de Gremio y Elira ya opera en Gremio. Añade lo que esta relación tiene de propio.",
      );
    });

    it("can be reached with the keyboard", async () => {
      stubApi({ rows: [typedRow(typed("FREQUENTS", elira, puerto))] });
      open();
      const { dialog } = await openDialog("Elira", "Puerto Gris");
      const notice = await within(dialog).findByTestId("typed-notice");
      expect(notice).toHaveAttribute("tabindex", "0");
      expect(notice).toHaveTextContent("Elira ya frecuenta Puerto Gris.");
    });
  });

  describe("editing and removing (FR-008)", () => {
    it("edits an attitude with the value and note read after the dialog opened", async () => {
      const stub = stubApi({
        rows: [
          typedRow(typed("ATTITUDE_TOWARDS", elira, kael, { attitude: "TRUSTS", note: "viejo" })),
        ],
        attitudes: [{ pc: kael, value: "NEUTRAL", note: "fresco" }],
      });
      open();
      const user = userEvent.setup();
      const element = await findRow("Elira — actitud hacia → Kael");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      await user.click(within(element).getByRole("button", { name: "Editar actitud" }));
      const dialog = await screen.findByRole("dialog");
      await waitFor(() => expect(within(dialog).getByLabelText("Nota")).toHaveValue("fresco"));
      expect(within(dialog).getByLabelText(/^Actitud/)).toHaveValue("NEUTRAL");
      await user.selectOptions(within(dialog).getByLabelText(/^Actitud/), "HOSTILE");
      await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes).toEqual([
        {
          method: "PUT",
          path: `/npcs/${elira.id}/attitudes/${kael.id}`,
          body: { value: "HOSTILE", note: "fresco" },
        },
      ]);
    });

    it("confirms 'Quitar' with the typed link as a row header and deletes it", async () => {
      const stub = stubApi({ rows: [typedRow(typed("MEMBER_OF", elira, gremio))] });
      open();
      const user = userEvent.setup();
      const element = await findRow("Elira — miembro de → Gremio");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      expect(within(element).queryByRole("button", { name: "Editar actitud" })).toBeNull();
      await user.click(within(element).getByRole("button", { name: "Quitar" }));
      const dialog = await screen.findByRole("dialog");
      expect(within(dialog).getByTestId("typed-removal-header")).toHaveTextContent(
        /Elira.*— miembro de →.*Gremio/,
      );
      expect(stub.writes).toEqual([]);
      await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
      expect(stub.writes).toEqual([]);
      await user.click(within(element).getByRole("button", { name: "Quitar" }));
      await user.click(
        within(await screen.findByRole("dialog")).getByRole("button", { name: "Quitar" }),
      );
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]).toEqual({
        method: "DELETE",
        path: `/organizations/${gremio.id}/members/${elira.id}`,
        body: null,
      });
    });

    it("removes 'dentro de' with the location PATCH and a null parent", async () => {
      const stub = stubApi({ rows: [typedRow(typed("INSIDE", faro, puerto))] });
      open();
      const user = userEvent.setup();
      const element = await findRow("Faro — dentro de → Puerto Gris");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      await user.click(within(element).getByRole("button", { name: "Quitar" }));
      await user.click(
        within(await screen.findByRole("dialog")).getByRole("button", { name: "Quitar" }),
      );
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]).toEqual({
        method: "PATCH",
        path: `/locations/${faro.id}`,
        body: { parentId: null },
      });
    });

    it("removes the typed link of a free row without touching the free relation", async () => {
      const stub = stubApi({
        rows: [freeRow(elira, puerto, "vive cerca de", [typed("FREQUENTS", elira, puerto)])],
      });
      open();
      const user = userEvent.setup();
      const element = await findRow("Elira — vive cerca de → Puerto Gris");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      await user.click(within(element).getByRole("button", { name: "Quitar" }));
      await user.click(
        within(await screen.findByRole("dialog")).getByRole("button", { name: "Quitar" }),
      );
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]!.path).toBe(`/npcs/${elira.id}/frequented-locations/${puerto.id}`);
    });
  });
});
