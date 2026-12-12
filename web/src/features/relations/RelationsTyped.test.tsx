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
const elira = { id: id(1), type: "NPC" as const, name: "Elira" };
const varo = { id: id(2), type: "NPC" as const, name: "Varo" };
const kael = { id: id(3), type: "PC" as const, name: "Kael" };
const gremio = { id: id(4), type: "ORGANIZATION" as const, name: "Gremio" };
const puerto = { id: id(5), type: "LOCATION" as const, name: "Puerto Gris" };
const faro = { id: id(6), type: "LOCATION" as const, name: "Faro" };
const herrero = { id: id(7), type: "CHARACTER_CLASS" as const, name: "Herrero" };
const forjador = { id: id(8), type: "CHARACTER_CLASS" as const, name: "Forjador de ecos" };
const grabador = { id: id(9), type: "CHARACTER_CLASS" as const, name: "Grabador" };
const aguja = { id: id(10), type: "ITEM" as const, name: "Aguja del Alba" };

type End = TypedLink["source"];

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
  /** `GET /character-classes/{id}/specializations` answers by id. */
  lineage?: Record<string, { ancestorIds: string[]; descendantIds: string[] }>;
  /** The answer of `GET /character-classes/{id}/specializations` for this class waits for the promise. */
  lineageHold?: { classId: string; until: Promise<void> };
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
    const freeId = decodeURIComponent(path.match(/\/relations\/([^/]+)$/)?.[1] ?? "");
    if (freeId && request.method === "GET")
      return Response.json(
        (world.rows ?? []).find((candidate) => candidate.relation?.id === freeId)?.relation,
      );
    if (request.method !== "GET") {
      const text = await request.text();
      stub.writes.push({
        method: request.method,
        path: path.replace(base, ""),
        body: text ? JSON.parse(text) : null,
      });
      if (request.method === "POST" && path === `${base}/relations`)
        return Response.json({ id: "new-free" }, { status: 201 });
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
    const lineageOf = path.match(/\/character-classes\/([^/]+)\/specializations$/)?.[1];
    if (lineageOf) {
      if (world.lineageHold?.classId === lineageOf) await world.lineageHold.until;
      return Response.json({
        parents: [],
        specializations: [],
        ancestorIds: [],
        descendantIds: [],
        ...world.lineage?.[lineageOf],
      });
    }
    if (path.endsWith("/attitudes")) return Response.json(world.attitudes ?? []);
    if (path === `${base}/npcs`) return Response.json([elira, varo]);
    if (path === `${base}/player-characters`) return Response.json([{ ...kael, active: true }]);
    if (path === `${base}/locations`)
      return Response.json([puerto, faro].map((place) => ({ ...place, children: [] })));
    if (path === `${base}/organizations`) return Response.json([gremio]);
    if (path === `${base}/items`)
      return Response.json([{ id: aguja.id, name: aguja.name, types: [] }]);
    if (path === `${base}/character-classes`) return Response.json([herrero, forjador, grabador]);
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

/** The basic categories that the dialog offers, as named from "Desde". */
const basics = (dialog: HTMLElement) =>
  within(dialog)
    .queryAllByTestId("basic-category")
    .map((button) => button.textContent);

const fillLabel = (user: User, dialog: HTMLElement, text: string) =>
  user.type(within(dialog).getByLabelText(/^Etiqueta( \*)?$/), text);

const save = (user: User, dialog: HTMLElement) =>
  user.click(within(dialog).getByRole("button", { name: "Guardar" }));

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

    it("reads the typed chip of a free row stored the other way round from the row's first entity", async () => {
      stubApi({
        rows: [freeRow(gremio, elira, "tiene como maestra a", [typed("MEMBER_OF", elira, gremio)])],
      });
      open();
      const element = await findRow("Gremio — tiene como maestra a → Elira");
      expect(within(element).getByTestId("typed-chip")).toHaveTextContent("tiene como miembro");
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
      expect(within(element).getByRole("button", { name: "Editar" })).toBeInTheDocument();
      expect(within(element).getByRole("button", { name: "×" })).toBeInTheDocument();
      expect(within(element).queryByRole("button", { name: "Editar actitud" })).toBeNull();
      expect(within(element).queryByRole("button", { name: "Quitar" })).toBeNull();
    });

    it("starts every line with the filtered entity and reads the chips from it", async () => {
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
      const only = await findRow("Gremio — tiene como miembro → Kael");
      expect(within(only).getByTestId("typed-chip")).toHaveTextContent("tiene como miembro");
      const free = await findRow("Gremio — tiene como maestra → Elira");
      expect(within(free).getByTestId("typed-chip")).toHaveTextContent("tiene como miembro");
    });

    it("reads a typed row from its target when that is the filtered entity", async () => {
      stubApi({
        rows: [typedRow(typed("ATTITUDE_TOWARDS", elira, kael, { attitude: "HOSTILE" }))],
      });
      open(`?entity=${kael.id}`);
      const element = await findRow("Kael — actitud de → Elira");
      expect(within(element).getByTestId("typed-chip")).toHaveTextContent("actitud de · Hostil");
    });

    it("reads a typed row from its source when that is the filtered entity", async () => {
      stubApi({
        rows: [typedRow(typed("ATTITUDE_TOWARDS", elira, kael, { attitude: "HOSTILE" }))],
      });
      open(`?entity=${elira.id}`);
      const element = await findRow("Elira — actitud hacia → Kael");
      expect(within(element).getByTestId("typed-chip")).toHaveTextContent("actitud hacia · Hostil");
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

    it("lists the ten kinds first with their icon, then the free categories, with no group heading", async () => {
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
        "es especialización de",
        "tiene",
        "está en",
        "parentesco",
      ]);
      expect(screen.queryByText("De ficha", { selector: ".mantine-Select-groupLabel" })).toBeNull();
      expect(within(list).getAllByTestId("typed-chip-icon")).toHaveLength(10);
      await user.click(within(list).getByRole("option", { name: "dentro de", hidden: true }));
      await waitFor(() => expect(router.state.location.search).toEqual({ typedKind: "INSIDE" }));
      await waitFor(() => expect(stub.lists.at(-1)).toContain("typedKind=INSIDE"));
    });

    it("offers only the typed kinds with 'De ficha' and only the free categories with 'Libres'", async () => {
      stubApi();
      const router = open("?kind=typed");
      const user = userEvent.setup();
      const category = await screen.findByRole("combobox", { name: "Categoría" });
      const typedList = await openList(user, category);
      expect(
        within(typedList)
          .getAllByRole("option", { hidden: true })
          .map((option) => option.textContent),
      ).toEqual([
        "miembro de",
        "frecuenta",
        "conoce",
        "opera en",
        "dentro de",
        "actitud hacia",
        "rol",
        "es especialización de",
        "tiene",
        "está en",
      ]);
      await user.click(within(typedList).getByRole("option", { name: "rol", hidden: true }));
      await waitFor(() =>
        expect(router.state.location.search).toEqual({ kind: "typed", typedKind: "ROLE" }),
      );
      // Changing the class to "Libres" drops the kind that it does not offer.
      await pick(user, screen.getByRole("combobox", { name: "Clase" }), "Libres");
      await waitFor(() => expect(router.state.location.search).toEqual({ kind: "free" }));
      const freeList = await openList(user, screen.getByRole("combobox", { name: "Categoría" }));
      expect(
        within(freeList)
          .getAllByRole("option", { hidden: true })
          .map((option) => option.textContent),
      ).toEqual(["parentesco"]);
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

  describe("basic categories in the dialog (FR-007)", () => {
    it("offers 'miembro de' between an NPC and an organization, unmarked, and creates only the free relation when left so", async () => {
      const stub = stubApi();
      open();
      const { user, dialog } = await openDialog("Elira", "Gremio");
      await waitFor(() => expect(basics(dialog)).toEqual(["miembro de"]));
      expect(within(dialog).getByRole("button", { name: "miembro de" })).toHaveAttribute(
        "aria-pressed",
        "false",
      );
      await fillLabel(user, dialog, "maestra en");
      await save(user, dialog);
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes.map((write) => `${write.method} ${write.path}`)).toEqual([
        "POST /relations",
      ]);
    });

    it("creates the free relation and the marked typed link in one save", async () => {
      const stub = stubApi();
      open();
      const { user, dialog } = await openDialog("Elira", "Gremio");
      await fillLabel(user, dialog, "es maestra del");
      await user.click(await within(dialog).findByRole("button", { name: "miembro de" }));
      expect(within(dialog).getByRole("button", { name: "miembro de" })).toHaveAttribute(
        "aria-pressed",
        "true",
      );
      await save(user, dialog);
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes).toEqual([
        {
          method: "POST",
          path: "/relations",
          body: { sourceId: elira.id, targetId: gremio.id, label: "es maestra del" },
        },
        { method: "PUT", path: `/organizations/${gremio.id}/members/${elira.id}`, body: null },
      ]);
    });

    it("saves only the typed link when a basic category is marked and the label is empty", async () => {
      const stub = stubApi();
      open();
      const { user, dialog } = await openDialog("Elira", "Gremio");
      const submit = within(dialog).getByRole("button", { name: "Guardar" });
      expect(submit).toBeDisabled();
      expect(within(dialog).getByLabelText(/^Etiqueta \*$/)).toBeInTheDocument();
      await user.click(await within(dialog).findByRole("button", { name: "miembro de" }));
      expect(submit).toBeEnabled();
      expect(within(dialog).getByLabelText(/^Etiqueta$/)).toBeInTheDocument();
      await save(user, dialog);
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes).toEqual([
        { method: "PUT", path: `/organizations/${gremio.id}/members/${elira.id}`, body: null },
      ]);
    });

    it("names the basic category with its reading from 'Desde' and saves it in the stored direction", async () => {
      const stub = stubApi();
      open();
      const { user, dialog } = await openDialog("Gremio", "Elira");
      await waitFor(() => expect(basics(dialog)).toEqual(["tiene como miembro"]));
      await user.click(within(dialog).getByRole("button", { name: "tiene como miembro" }));
      await save(user, dialog);
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes).toEqual([
        { method: "PUT", path: `/organizations/${gremio.id}/members/${elira.id}`, body: null },
      ]);
    });

    it("offers nothing between two NPCs", async () => {
      stubApi();
      open();
      const { dialog } = await openDialog("Elira", "Varo");
      await new Promise((resolve) => setTimeout(resolve, 100));
      expect(basics(dialog)).toEqual([]);
    });

    it("offers the matching kind for each pair of types", async () => {
      stubApi();
      open();
      const { dialog } = await openDialog("Elira", "Puerto Gris");
      await waitFor(() => expect(basics(dialog)).toEqual(["frecuenta"]));
    });

    it("marks an existing typed link, and unmarking it asks for a confirmation that names it before deleting", async () => {
      const stub = stubApi({ rows: [typedRow(typed("MEMBER_OF", elira, gremio))] });
      open();
      const { user, dialog } = await openDialog("Elira", "Gremio");
      const basic = await within(dialog).findByRole("button", { name: "miembro de" });
      expect(basic).toHaveAttribute("aria-pressed", "true");
      await user.click(basic);
      expect(basic).toHaveAttribute("aria-pressed", "false");
      await fillLabel(user, dialog, "espía de");
      await save(user, dialog);
      const confirm = (await screen.findAllByRole("dialog")).at(-1)!;
      expect(within(confirm).getByTestId("unmark-line")).toHaveTextContent(
        /Elira.*— miembro de →.*Gremio/,
      );
      expect(stub.writes).toEqual([]);
      await user.click(within(confirm).getByRole("button", { name: "Cancelar" }));
      expect(stub.writes).toEqual([]);
      await save(user, dialog);
      await user.click(
        within((await screen.findAllByRole("dialog")).at(-1)!).getByRole("button", {
          name: "Quitar y guardar",
        }),
      );
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes.map((write) => `${write.method} ${write.path}`)).toEqual([
        "POST /relations",
        `DELETE /organizations/${gremio.id}/members/${elira.id}`,
      ]);
    });

    it("offers 'dentro de' only for a location with no parent other than the other end, and not inside it", async () => {
      stubApi({
        locations: {
          [puerto.id]: { parentId: null, path: [puerto] },
          [faro.id]: { parentId: null, path: [faro] },
        },
      });
      open();
      const { dialog } = await openDialog("Puerto Gris", "Faro");
      await waitFor(() => expect(basics(dialog)).toEqual(["dentro de", "contiene"]));
    });

    it("does not offer 'dentro de' to a location that has another parent, nor when the other end is inside it", async () => {
      stubApi({
        locations: {
          [puerto.id]: { parentId: id(99), path: [puerto] },
          [faro.id]: { parentId: puerto.id, path: [puerto, faro] },
        },
      });
      open();
      const { dialog } = await openDialog("Puerto Gris", "Faro");
      // Puerto Gris has another parent; Faro is inside Puerto Gris, so only "contiene" is left.
      await waitFor(() => expect(basics(dialog)).toEqual(["contiene"]));
    });

    it("offers neither direction when both are impossible", async () => {
      stubApi({
        locations: {
          [puerto.id]: { parentId: id(98), path: [puerto] },
          [faro.id]: { parentId: id(99), path: [faro] },
        },
      });
      open();
      const { dialog } = await openDialog("Puerto Gris", "Faro");
      await new Promise((resolve) => setTimeout(resolve, 100));
      expect(basics(dialog)).toEqual([]);
    });

    it("marks only one basic category of a pair at a time", async () => {
      stubApi({
        locations: {
          [puerto.id]: { parentId: null, path: [puerto] },
          [faro.id]: { parentId: null, path: [faro] },
        },
      });
      open();
      const { user, dialog } = await openDialog("Puerto Gris", "Faro");
      await user.click(await within(dialog).findByRole("button", { name: "dentro de" }));
      await user.click(within(dialog).getByRole("button", { name: "contiene" }));
      expect(within(dialog).getByRole("button", { name: "dentro de" })).toHaveAttribute(
        "aria-pressed",
        "false",
      );
      expect(within(dialog).getByRole("button", { name: "contiene" })).toHaveAttribute(
        "aria-pressed",
        "true",
      );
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
      await user.click(await within(dialog).findByRole("button", { name: "dentro de" }));
      await save(user, dialog);
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]).toEqual({
        method: "PATCH",
        path: `/locations/${puerto.id}`,
        body: { parentId: faro.id },
      });
    });

    it("sends 'contiene' as the PATCH of the other location", async () => {
      const stub = stubApi({
        locations: {
          [puerto.id]: { parentId: null, path: [puerto] },
          [faro.id]: { parentId: null, path: [faro] },
        },
      });
      open();
      const { user, dialog } = await openDialog("Puerto Gris", "Faro");
      await user.click(await within(dialog).findByRole("button", { name: "contiene" }));
      await save(user, dialog);
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]).toEqual({
        method: "PATCH",
        path: `/locations/${faro.id}`,
        body: { parentId: puerto.id },
      });
    });

    it("asks the value of an attitude in the dialog, then creates it with its note", async () => {
      const stub = stubApi();
      open();
      const { user, dialog } = await openDialog("Elira", "Kael");
      await waitFor(() => expect(basics(dialog)).toEqual(["actitud hacia"]));
      expect(within(dialog).queryByLabelText("Valor")).toBeNull();
      await user.click(within(dialog).getByRole("button", { name: "actitud hacia" }));
      const value = within(dialog).getByLabelText(/^Valor/);
      expect(value).toBeRequired();
      expect(within(dialog).getByRole("button", { name: "Guardar" })).toBeDisabled();
      expect(stub.writes).toEqual([]);
      await user.selectOptions(value, "TRUSTS");
      await user.type(within(dialog).getByLabelText("Nota"), "Le debe un favor");
      await save(user, dialog);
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
      await user.click(await within(dialog).findByRole("button", { name: "actitud hacia" }));
      await user.selectOptions(within(dialog).getByLabelText(/^Valor/), "HOSTILE");
      await save(user, dialog);
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]!.body).toEqual({ value: "HOSTILE", note: null });
    });

    it("keeps the chip when the ends are read from the other end, now with the other reading", async () => {
      stubApi({
        rows: [
          withInverse(
            freeRow(elira, gremio, "maestra en", [typed("MEMBER_OF", elira, gremio)]),
            "tiene como maestra",
          ),
        ],
      });
      open();
      const user = userEvent.setup();
      const element = await findRow("Elira — maestra en → Gremio");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      await user.click(within(element).getByRole("button", { name: "Editar" }));
      const dialog = await screen.findByRole("dialog");
      const basic = await within(dialog).findByRole("button", { name: "miembro de" });
      expect(basic).toHaveAttribute("aria-pressed", "true");
      await user.click(within(dialog).getByRole("button", { name: "Leer desde el otro extremo" }));
      const other = await within(dialog).findByRole("button", { name: "tiene como miembro" });
      expect(other).toHaveAttribute("aria-pressed", "true");
    });

    it("marks the basic category that the label names when the hint is accepted, and saves it with the free relation", async () => {
      const stub = stubApi();
      open();
      const { user, dialog } = await openDialog("Elira", "Gremio");
      await fillLabel(user, dialog, "miembro de");
      await user.click(await within(dialog).findByRole("button", { name: "Marcar la categoría" }));
      expect(stub.writes).toEqual([]);
      expect(within(dialog).getByRole("button", { name: "miembro de" })).toHaveAttribute(
        "aria-pressed",
        "true",
      );
      await save(user, dialog);
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes.map((write) => `${write.method} ${write.path}`)).toEqual([
        "POST /relations",
        `PUT /organizations/${gremio.id}/members/${elira.id}`,
      ]);
    });

    it("shows the error and keeps what was not saved when the typed link fails", async () => {
      stubApi();
      const original = globalThis.fetch;
      vi.stubGlobal("fetch", async (request: Request) =>
        request.method === "PUT"
          ? Response.json({ status: 404 }, { status: 404 })
          : original(request),
      );
      open();
      const { user, dialog } = await openDialog("Elira", "Gremio");
      await fillLabel(user, dialog, "maestra en");
      await user.click(await within(dialog).findByRole("button", { name: "miembro de" }));
      await save(user, dialog);
      expect(await within(dialog).findByRole("alert")).toBeInTheDocument();
      expect(screen.getByRole("dialog")).toBeInTheDocument();
      expect(within(dialog).getByRole("button", { name: "miembro de" })).toHaveAttribute(
        "aria-pressed",
        "true",
      );
    });
  });

  describe("the notice of existing typed links (FR-009)", () => {
    it("names the typed link that already joins the two ends, marked, and never blocks saving", async () => {
      stubApi({ rows: [typedRow(typed("MEMBER_OF", elira, gremio))] });
      open();
      const { dialog } = await openDialog("Elira", "Gremio");
      const notice = await within(dialog).findByTestId("typed-notice");
      expect(notice).toHaveTextContent(
        "Elira ya es miembro de Gremio. Añade lo que esta relación tiene de propio.",
      );
      expect(within(dialog).getByRole("button", { name: "miembro de" })).toHaveAttribute(
        "aria-pressed",
        "true",
      );
      await userEvent.setup().type(within(dialog).getByLabelText(/^Etiqueta/), "maestra en");
      expect(within(dialog).getByRole("button", { name: "Guardar" })).toBeEnabled();
    });

    it("reads the notice from 'Desde' when that is the target of the typed link", async () => {
      stubApi({ rows: [typedRow(typed("MEMBER_OF", elira, gremio))] });
      open();
      const { dialog } = await openDialog("Gremio", "Elira");
      const notice = await within(dialog).findByTestId("typed-notice");
      expect(notice).toHaveTextContent(
        "Gremio ya tiene como miembro a Elira. Añade lo que esta relación tiene de propio.",
      );
      expect(within(dialog).getByRole("button", { name: "tiene como miembro" })).toHaveAttribute(
        "aria-pressed",
        "true",
      );
    });

    it("says nothing about other ends", async () => {
      stubApi({ rows: [typedRow(typed("MEMBER_OF", varo, gremio))] });
      open();
      const { dialog } = await openDialog("Elira", "Gremio");
      await waitFor(() => expect(basics(dialog)).toEqual(["miembro de"]));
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
    it("fills the attitude of the dialog with the value and note read after it opened", async () => {
      const stub = stubApi({
        rows: [
          typedRow(typed("ATTITUDE_TOWARDS", elira, kael, { attitude: "TRUSTS", note: "viejo" })),
        ],
      });
      open();
      const user = userEvent.setup();
      const element = await findRow("Elira — actitud hacia → Kael");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      await user.click(within(element).getByRole("button", { name: "Editar" }));
      const dialog = await screen.findByRole("dialog");
      await waitFor(() => expect(within(dialog).getByLabelText("Nota")).toHaveValue("viejo"));
      expect(within(dialog).getByLabelText(/^Valor/)).toHaveValue("TRUSTS");
      expect(within(dialog).getByLabelText(/^Etiqueta$/)).toHaveValue("");
      await user.selectOptions(within(dialog).getByLabelText(/^Valor/), "HOSTILE");
      await save(user, dialog);
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes).toEqual([
        {
          method: "PUT",
          path: `/npcs/${elira.id}/attitudes/${kael.id}`,
          body: { value: "HOSTILE", note: "viejo" },
        },
      ]);
    });

    it("lets the typed-only row save without a label when its typed link is unmarked, after confirming", async () => {
      const stub = stubApi({ rows: [typedRow(typed("MEMBER_OF", elira, gremio))] });
      open();
      const user = userEvent.setup();
      const element = await findRow("Elira — miembro de → Gremio");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      await user.click(within(element).getByRole("button", { name: "Editar" }));
      const dialog = await screen.findByRole("dialog");
      await user.click(await within(dialog).findByRole("button", { name: "miembro de" }));
      expect(within(dialog).getByRole("button", { name: "Guardar" })).toBeEnabled();
      await save(user, dialog);
      await user.click(
        within((await screen.findAllByRole("dialog")).at(-1)!).getByRole("button", {
          name: "Quitar y guardar",
        }),
      );
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]).toEqual({
        method: "DELETE",
        path: `/organizations/${gremio.id}/members/${elira.id}`,
        body: null,
      });
    });

    it("opens a typed-only row with an empty label and fixed ends, and a label creates a free relation", async () => {
      const stub = stubApi({ rows: [typedRow(typed("MEMBER_OF", elira, gremio))] });
      open();
      const user = userEvent.setup();
      const element = await findRow("Elira — miembro de → Gremio");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      await user.click(within(element).getByRole("button", { name: "Editar" }));
      const dialog = await screen.findByRole("dialog");
      expect(within(dialog).getByRole("combobox", { name: "Desde" })).toBeDisabled();
      expect(within(dialog).getByRole("combobox", { name: "Hacia" })).toBeDisabled();
      expect(within(dialog).getByLabelText(/^Etiqueta/)).toHaveValue("");
      expect(await within(dialog).findByRole("button", { name: "miembro de" })).toHaveAttribute(
        "aria-pressed",
        "true",
      );
      await fillLabel(user, dialog, "es maestra del");
      await save(user, dialog);
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes).toEqual([
        {
          method: "POST",
          path: "/relations",
          body: { sourceId: elira.id, targetId: gremio.id, label: "es maestra del" },
        },
      ]);
    });

    it("confirms '×' on a typed-only row with its line and deletes its typed link", async () => {
      const stub = stubApi({ rows: [typedRow(typed("MEMBER_OF", elira, gremio))] });
      open();
      const user = userEvent.setup();
      const element = await findRow("Elira — miembro de → Gremio");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      await user.click(within(element).getByRole("button", { name: "×" }));
      const dialog = await screen.findByRole("dialog");
      expect(within(dialog).getByTestId("typed-removal-header")).toHaveTextContent(
        /Elira.*— miembro de →.*Gremio/,
      );
      expect(stub.writes).toEqual([]);
      await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
      expect(stub.writes).toEqual([]);
      await user.click(within(element).getByRole("button", { name: "×" }));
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
      await user.click(within(element).getByRole("button", { name: "×" }));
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

    it("deletes only the free relation with '×' on a free row, leaving its typed link", async () => {
      const stub = stubApi({
        rows: [freeRow(elira, puerto, "vive cerca de", [typed("FREQUENTS", elira, puerto)])],
      });
      open();
      const user = userEvent.setup();
      const element = await findRow("Elira — vive cerca de → Puerto Gris");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      await user.click(within(element).getByRole("button", { name: "×" }));
      await user.click(
        within(await screen.findByRole("dialog")).getByRole("button", { name: "Eliminar" }),
      );
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]).toEqual({
        method: "DELETE",
        path: "/relations/free-vive%20cerca%20de",
        body: null,
      });
    });
  });
  describe("specializations (spec 014 FR-018, FR-017)", () => {
    // Forjador de ecos is a specialization of Herrero; Grabador is unrelated.
    const lineage = {
      [herrero.id]: { ancestorIds: [], descendantIds: [forjador.id] },
      [forjador.id]: { ancestorIds: [herrero.id], descendantIds: [] },
      [grabador.id]: { ancestorIds: [], descendantIds: [] },
    };
    const existing = typed("SPECIALIZES", forjador, herrero);

    it("reads the chip from the specialization", async () => {
      stubApi({ rows: [typedRow(existing)], lineage });
      open();
      const element = await findRow("Forjador de ecos — es especialización de → Herrero");
      expect(within(element).getByTestId("typed-chip")).toHaveTextContent("es especialización de");
    });

    it("reads the chip from the parent when the list is filtered by it", async () => {
      stubApi({ rows: [typedRow(existing)], lineage });
      open(`?entity=${herrero.id}`);
      const element = await findRow("Herrero — tiene como especialización → Forjador de ecos");
      expect(within(element).getByTestId("typed-chip")).toHaveTextContent(
        "tiene como especialización",
      );
    });

    it("offers the category in both directions between two unrelated classes", async () => {
      stubApi({ rows: [], lineage });
      open();
      const { dialog } = await openDialog("Forjador de ecos", "Grabador");
      await waitFor(() =>
        expect(basics(dialog)).toEqual(["es especialización de", "tiene como especialización"]),
      );
    });

    it("does not offer to close a cycle, in either direction, and keeps the stored link", async () => {
      stubApi({ rows: [typedRow(existing)], lineage });
      open();
      const { dialog } = await openDialog("Forjador de ecos", "Herrero");
      await waitFor(() => expect(basics(dialog)).toEqual(["es especialización de"]));
      expect(
        within(dialog).getByRole("button", { name: "es especialización de", pressed: true }),
      ).toBeInTheDocument();
    });

    it("blocks Guardar while the lineage of the marked category is loading", async () => {
      let release!: () => void;
      const until = new Promise<void>((resolve) => (release = resolve));
      const stub = stubApi({ rows: [], lineage, lineageHold: { classId: forjador.id, until } });
      open();
      const { user, dialog } = await openDialog("Grabador", "Forjador de ecos");
      await user.click(
        await within(dialog).findByRole("button", {
          name: "es especialización de",
          pressed: false,
        }),
      );
      expect(within(dialog).getByRole("button", { name: "Guardar" })).toBeEnabled();

      // Choosing the "Hacia" class as "Desde" swaps the ends: the lineage of the new "Desde" is read and the marked
      // category is not offered meanwhile.
      await pick(user, within(dialog).getByRole("combobox", { name: "Desde" }), /^Forjador/);
      await waitFor(() =>
        expect(within(dialog).getByRole("button", { name: "Guardar" })).toBeDisabled(),
      );
      await user.click(within(dialog).getByRole("button", { name: "Guardar" }));
      expect(stub.writes).toEqual([]);
      expect(screen.getByRole("dialog")).toBeInTheDocument();

      release();
      await waitFor(() =>
        expect(within(dialog).getByRole("button", { name: "Guardar" })).toBeEnabled(),
      );
    });

    it("creates the link on the route of the class and refuses nothing else", async () => {
      const stub = stubApi({ rows: [], lineage });
      open();
      const { user, dialog } = await openDialog("Grabador", "Forjador de ecos");
      await waitFor(() => expect(basics(dialog)).toContain("es especialización de"));
      await user.click(
        within(dialog).getByRole("button", { name: "es especialización de", pressed: false }),
      );
      await save(user, dialog);
      await waitFor(() =>
        expect(stub.writes).toContainEqual({
          method: "PUT",
          path: `/character-classes/${grabador.id}/parents/${forjador.id}`,
          body: null,
        }),
      );
    });
  });
  describe("Tiene and Está en (spec 016 FR-018)", () => {
    it("offers 'tiene' from the holder and not 'está en', and asks the optional quantity and unit once marked", async () => {
      const stub = stubApi();
      open();
      const { user, dialog } = await openDialog("Elira", "Aguja del Alba");
      await waitFor(() => expect(basics(dialog)).toEqual(["tiene"]));
      expect(within(dialog).queryByLabelText("Cantidad")).toBeNull();
      await user.click(within(dialog).getByRole("button", { name: "tiene" }));
      expect(within(dialog).getByLabelText("Cantidad")).toHaveValue("");
      expect(within(dialog).getByLabelText("Unidad")).toHaveValue("");
      await user.type(within(dialog).getByLabelText("Cantidad"), "2,5");
      await user.type(within(dialog).getByLabelText("Unidad"), "kg");
      await save(user, dialog);
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes).toEqual([
        {
          method: "PUT",
          path: `/items/${aguja.id}/holders/${elira.id}`,
          body: { quantity: "2.5", unit: "kg" },
        },
      ]);
    });

    it("offers 'está en' first from the object toward a location", async () => {
      const stub = stubApi();
      open();
      const { user, dialog } = await openDialog("Aguja del Alba", "Faro");
      await waitFor(() => expect(basics(dialog)).toEqual(["está en"]));
      await user.click(within(dialog).getByRole("button", { name: "está en" }));
      expect(within(dialog).getByLabelText("Cantidad")).toBeInTheDocument();
      await save(user, dialog);
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]).toEqual({
        method: "PUT",
        path: `/items/${aguja.id}/locations/${faro.id}`,
        body: { quantity: null, unit: null },
      });
    });

    it("reads each kind from both ends: 'tiene' and 'en manos de', 'está en' and 'alberga'", async () => {
      stubApi({
        rows: [
          typedRow(typed("HOLDS", elira, aguja, { quantity: "2.5", unit: "kg" })),
          typedRow(typed("LOCATED_IN", aguja, faro)),
        ],
      });
      open();
      const holds = await findRow("Elira — tiene → Aguja del Alba");
      expect(within(holds).getByTestId("typed-chip")).toHaveTextContent("tiene · 2,5 kg");
      const located = await findRow("Aguja del Alba — está en → Faro");
      expect(within(located).getByTestId("typed-chip")).toHaveTextContent(/^está en$/);
    });

    it("shows the chip from the other end with its quantity: 'en manos de · 3' and 'alberga · un saco'", async () => {
      stubApi({
        rows: [
          typedRow(typed("HOLDS", elira, aguja, { quantity: "3" })),
          typedRow(typed("LOCATED_IN", aguja, faro, { unit: "un saco" })),
        ],
      });
      open(`?entity=${aguja.id}`);
      const holds = await findRow("Aguja del Alba — en manos de → Elira");
      expect(within(holds).getByTestId("typed-chip")).toHaveTextContent("en manos de · 3");
      const located = await findRow("Aguja del Alba — está en → Faro");
      expect(within(located).getByTestId("typed-chip")).toHaveTextContent("está en · un saco");
    });

    it("fills the dialog of an existing 'tiene' with the quantity and unit, and rejects a point", async () => {
      const stub = stubApi({
        rows: [typedRow(typed("HOLDS", elira, aguja, { quantity: "2.50", unit: "kg" }))],
      });
      open();
      const user = userEvent.setup();
      const element = await findRow("Elira — tiene → Aguja del Alba");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      await user.click(within(element).getByRole("button", { name: "Editar" }));
      const dialog = await screen.findByRole("dialog");
      await waitFor(() => expect(within(dialog).getByLabelText("Cantidad")).toHaveValue("2,50"));
      expect(within(dialog).getByLabelText("Unidad")).toHaveValue("kg");
      await user.clear(within(dialog).getByLabelText("Cantidad"));
      await user.type(within(dialog).getByLabelText("Cantidad"), "2.5");
      await save(user, dialog);
      expect(
        await within(dialog).findByText(
          "Escribe un número mayor que cero, con coma para los decimales (hasta 12 cifras y 6 decimales).",
        ),
      ).toBeInTheDocument();
      expect(stub.writes).toEqual([]);
      await user.clear(within(dialog).getByLabelText("Cantidad"));
      await user.type(within(dialog).getByLabelText("Cantidad"), "4");
      await save(user, dialog);
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(stub.writes).toEqual([
        {
          method: "PUT",
          path: `/items/${aguja.id}/holders/${elira.id}`,
          body: { quantity: "4", unit: "kg" },
        },
      ]);
    });

    it("removes a 'tiene' through the holder route of the object", async () => {
      const stub = stubApi({ rows: [typedRow(typed("HOLDS", elira, aguja))] });
      open();
      const user = userEvent.setup();
      const element = await findRow("Elira — tiene → Aguja del Alba");
      await user.click(within(element).getByRole("button", { name: /Desplegar la relación/ }));
      await user.click(within(element).getByRole("button", { name: "×" }));
      await user.click(
        within(await screen.findByRole("dialog")).getByRole("button", { name: /^Quitar|Eliminar/ }),
      );
      await waitFor(() => expect(stub.writes).toHaveLength(1));
      expect(stub.writes[0]).toEqual({
        method: "DELETE",
        path: `/items/${aguja.id}/holders/${elira.id}`,
        body: null,
      });
    });
  });
});
