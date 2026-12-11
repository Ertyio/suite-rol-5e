// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../app/AppProviders";
import { createAppRouter } from "../app/router";
import { selectAllText, stubEditorLayout } from "./richTextTestUtils";

// Spec 008 FR-008-FR-014, FR-016, FR-017: the block, its dialog, the row buttons and the PC's section.

const campaignId = "0190a000-0000-7000-8000-000000000001";
const orgId = "0190a000-0000-7000-8000-0000000000b1";
const classId = "0190a000-0000-7000-8000-0000000000d1";
const puertoId = "0190a000-0000-7000-8000-0000000000e1";
const kael = "0190a000-0000-7000-8000-0000000000c1";
const mira = "0190a000-0000-7000-8000-0000000000c2";
const lyra = "0190a000-0000-7000-8000-0000000000c3";
const base = `/api/campaigns/${campaignId}`;

interface Call {
  method: string;
  path: string;
  body?: unknown;
}

interface World {
  blockText: string | null;
  assignees: { pcId: string; name: string; state: string }[];
  /** What `GET /player-characters/{kael}/common-knowledge` answers. */
  pc: {
    copies: unknown[];
    sources: { sourceId: string; type: string; state: string }[];
  };
}

function stubApi(world: World) {
  const calls: Call[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    const text = request.method === "GET" ? "" : await request.text();
    const body = text ? JSON.parse(text) : undefined;
    const path = url.pathname;
    calls.push({ method: request.method, path, body });
    const block = () => ({
      source: { id: orgId, type: "ORGANIZATION", name: "Gremio de la Marea" },
      text: world.blockText,
      assignees: world.assignees,
    });
    if (path === base)
      return Response.json({
        id: campaignId,
        name: "x",
        createdAt: "x",
        lastUsedAt: "x",
        contents: {},
      });
    if (path === `${base}/common-knowledge/blocks/${orgId}`) {
      if (request.method === "PUT") {
        const next = (body as { text: string | null }).text;
        world.blockText = next;
      }
      return Response.json(block());
    }
    if (path === `${base}/common-knowledge/blocks/${classId}`)
      return Response.json({
        source: { id: classId, type: "CHARACTER_CLASS", name: "Pícaro" },
        assignees: [],
      });
    if (path === `${base}/common-knowledge/blocks/${puertoId}`)
      return Response.json({
        source: { id: puertoId, type: "LOCATION", name: "Puerto Gris" },
        assignees: [],
      });
    if (path === `${base}/common-knowledge/copies` && request.method === "POST") {
      world.assignees = (body as { pcIds: string[] }).pcIds.map((pcId) => ({
        pcId,
        name: pcId === kael ? "Kael" : pcId === mira ? "Mira" : "Lyra",
        state: "UP_TO_DATE",
      }));
      world.pc.sources = world.pc.sources.map((source) => ({ ...source, state: "UP_TO_DATE" }));
      return Response.json(block());
    }
    if (path === `${base}/organizations/${orgId}`)
      return Response.json({
        id: orgId,
        name: "Gremio de la Marea",
        types: [],
        description: null,
        secret: null,
      });
    if (path === `${base}/character-classes/${classId}`)
      return Response.json({ id: classId, name: "Pícaro" });
    if (path === `${base}/locations/${puertoId}`)
      return Response.json({
        id: puertoId,
        name: "Puerto Gris",
        types: [],
        path: [{ id: puertoId, name: "Puerto Gris" }],
        children: [],
      });
    if (path === `${base}/player-characters`)
      return Response.json([
        { id: lyra, name: "Lyra", active: false },
        { id: mira, name: "Mira", active: true },
        { id: kael, name: "Kael", active: true },
      ]);
    if (path === `${base}/player-characters/${kael}` && request.method === "GET")
      return Response.json({ id: kael, name: "Kael", active: true, roles: [] });
    if (path === `${base}/player-characters/${kael}/common-knowledge`)
      return Response.json(world.pc);
    if (path === `${base}/player-characters/${kael}/common-knowledge/classes`) {
      world.pc.sources = world.pc.sources.map((source) => ({ ...source, state: "UP_TO_DATE" }));
      return Response.json(world.pc);
    }
    if (
      path.startsWith(`${base}/player-characters/${kael}/common-knowledge/`) &&
      request.method === "DELETE"
    ) {
      const sourceId = path.split("/").at(-1);
      world.pc.copies = world.pc.copies.filter(
        (copy) => (copy as { source: { id: string } }).source.id !== sourceId,
      );
      return new Response(null, { status: 204 });
    }
    if (path === `${base}/player-characters/${kael}/organizations`)
      return Response.json([
        {
          linkId: "m1",
          organization: { id: orgId, name: "Gremio de la Marea" },
          types: [],
          description: null,
          highlighted: false,
        },
      ]);
    if (path === `${base}/player-characters/${kael}/frequented-locations`)
      return Response.json([
        {
          location: { id: puertoId, name: "Puerto Gris" },
          path: [{ id: puertoId, name: "Puerto Gris" }],
        },
      ]);
    return Response.json([]);
  });
  return calls;
}

function open(path: string) {
  const router = createAppRouter(
    createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/${path}`] }),
  );
  render(<AppProviders router={router} />);
  return router;
}

const copyOf = (id: string, name: string, type: string, text: string, outdated = false) => ({
  source: { id, type, name, exists: true },
  text,
  copiedAt: "2026-12-06T10:00:00Z",
  outdated,
});

const world = (partial: Partial<World> = {}): World => ({
  blockText: "Los miembros se saludan con tres golpes",
  assignees: [],
  pc: { copies: [], sources: [] },
  ...partial,
});

describe("common knowledge", () => {
  beforeAll(() => {
    stubEditorLayout();
    Element.prototype.scrollIntoView = () => undefined;
  });
  afterEach(() => vi.unstubAllGlobals());

  describe("the block", () => {
    it("says Sin asignar when no PC has a copy, and never that a PC does not know it", async () => {
      stubApi(world());
      open(`organizations/${orgId}`);
      const block = await screen.findByRole("region", { name: "Conocimiento común" });
      expect(within(block).getByText("Sin asignar")).toBeInTheDocument();
      expect(within(block).queryByText(/no lo sabe|no conoce/i)).not.toBeInTheDocument();
      expect(
        await within(block).findByRole("textbox", { name: "Conocimiento común" }),
      ).toHaveTextContent("Los miembros se saludan con tres golpes");
    });

    it("counts the assignees and lists them with their states in a drop-down that opens their sheets", async () => {
      stubApi(
        world({
          assignees: [
            { pcId: kael, name: "Kael", state: "UP_TO_DATE" },
            { pcId: mira, name: "Mira", state: "OUTDATED" },
          ],
        }),
      );
      open(`organizations/${orgId}`);
      const user = userEvent.setup();
      const toggle = await screen.findByRole("button", { name: /Asignado a 2 PJs/ });
      expect(toggle).toHaveAttribute("aria-expanded", "false");
      toggle.focus();
      await user.keyboard("{Enter}");
      const list = await screen.findByRole("list", { name: "PJs con copia" });
      const rows = within(list).getAllByRole("listitem");
      expect(rows[0]).toHaveTextContent("Kael");
      expect(rows[0]).toHaveTextContent("Al día");
      expect(rows[1]).toHaveTextContent("Mira");
      expect(rows[1]).toHaveTextContent("Desactualizado");
      expect(within(list).getByRole("link", { name: "Mira" })).toHaveAttribute(
        "href",
        `/campaigns/${campaignId}/player-characters/${mira}`,
      );
    });

    it("keeps Asignado a N PJs when the block is empty and disables the update button", async () => {
      stubApi(
        world({ blockText: null, assignees: [{ pcId: kael, name: "Kael", state: "UP_TO_DATE" }] }),
      );
      open(`organizations/${orgId}`);
      expect(await screen.findByRole("button", { name: /Asignado a 1 PJ$/ })).toBeInTheDocument();
      expect(screen.getByRole("button", { name: "Actualizar conocimiento común" })).toBeDisabled();
    });

    it("saves the text on blur with the rich editor and refreshes the states", async () => {
      const calls = stubApi(world());
      open(`organizations/${orgId}`);
      const block = await screen.findByRole("region", { name: "Conocimiento común" });
      const editor = await within(block).findByRole("textbox", { name: "Conocimiento común" });
      await waitFor(() => expect(editor).toHaveTextContent("Los miembros se saludan"));
      selectAllText(editor);
      await userEvent.click(within(block).getByRole("button", { name: "Negrita" }));
      screen.getByRole("textbox", { name: "Nombre" }).focus();
      await waitFor(() =>
        expect(calls).toContainEqual({
          method: "PUT",
          path: `${base}/common-knowledge/blocks/${orgId}`,
          body: { text: "**Los miembros se saludan con tres golpes**" },
        }),
      );
    });

    it("is on the sheets of a class and of a location too", async () => {
      stubApi(world());
      open(`character-classes/${classId}`);
      expect(await screen.findByRole("region", { name: "Conocimiento común" })).toBeInTheDocument();
    });

    it("is on the sheet of a location", async () => {
      stubApi(world());
      open(`locations/${puertoId}`);
      expect(await screen.findByRole("region", { name: "Conocimiento común" })).toBeInTheDocument();
    });
  });

  describe("the dialog", () => {
    async function openDialog(w: World) {
      const calls = stubApi(w);
      open(`organizations/${orgId}`);
      const user = userEvent.setup();
      await screen.findByRole("textbox", { name: "Conocimiento común" });
      await user.click(screen.getByRole("button", { name: "Actualizar conocimiento común" }));
      const dialog = await screen.findByRole("dialog");
      await within(dialog).findByText("Kael");
      return { calls, user, dialog };
    }

    it("lists every PC unchecked with its state, alphabetical and inactive last", async () => {
      const { dialog } = await openDialog(
        world({
          assignees: [
            { pcId: kael, name: "Kael", state: "OUTDATED" },
            { pcId: lyra, name: "Lyra", state: "UP_TO_DATE" },
          ],
        }),
      );
      const rows = within(dialog).getAllByTestId("common-knowledge-pc");
      expect(rows.map((row) => row.textContent)).toEqual([
        "KaelDesactualizado",
        "MiraSin asignar",
        "LyraInactivoAl día",
      ]);
      expect(
        within(dialog)
          .getAllByRole("checkbox")
          .every((box) => !(box as HTMLInputElement).checked),
      ).toBe(true);
      expect(within(dialog).getAllByTestId("inactive-mark")).toHaveLength(1);
    });

    it("checks the active PCs, then all of them, and gives them the copy, all with the keyboard", async () => {
      const { calls, user, dialog } = await openDialog(world());
      const checked = () =>
        within(dialog)
          .getAllByRole("checkbox")
          .map((box) => (box as HTMLInputElement).checked);
      await user.click(within(dialog).getByRole("button", { name: "Los activos" }));
      expect(checked()).toEqual([true, true, false]);
      await user.click(within(dialog).getByRole("button", { name: "Todos" }));
      expect(checked()).toEqual([true, true, true]);
      const submit = within(dialog).getByRole("button", { name: "Actualizar" });
      submit.focus();
      await user.keyboard("{Enter}");
      await waitFor(() =>
        expect(calls).toContainEqual({
          method: "POST",
          path: `${base}/common-knowledge/copies`,
          body: { sourceId: orgId, pcIds: [kael, mira, lyra] },
        }),
      );
      await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
      expect(await screen.findByRole("button", { name: /Asignado a 3 PJs/ })).toBeInTheDocument();
    });

    it("does not offer to give the copy to nobody and removes nothing when a PC is unchecked", async () => {
      const { calls, user, dialog } = await openDialog(
        world({ assignees: [{ pcId: kael, name: "Kael", state: "UP_TO_DATE" }] }),
      );
      expect(within(dialog).getByRole("button", { name: "Actualizar" })).toBeDisabled();
      await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
      expect(calls.some((call) => call.method === "DELETE")).toBe(false);
    });
  });

  describe("the PC's tabs", () => {
    it("shows the row button of each state in Organizaciones and acts on that PC and source only", async () => {
      const w = world({
        pc: {
          copies: [],
          sources: [{ sourceId: orgId, type: "ORGANIZATION", state: "MISSING" }],
        },
      });
      const calls = stubApi(w);
      open(`player-characters/${kael}`);
      const user = userEvent.setup();
      await user.click(await screen.findByRole("tab", { name: /Organizaciones/ }));
      const row = await screen.findByTestId("pc-membership");
      const add = await within(row).findByRole("button", { name: /Añadir conocimiento común/ });
      add.focus();
      await user.keyboard("{Enter}");
      await waitFor(() =>
        expect(calls).toContainEqual({
          method: "POST",
          path: `${base}/common-knowledge/copies`,
          body: { sourceId: orgId, pcIds: [kael] },
        }),
      );
      expect(await within(row).findByText("Conocimiento común al día")).toBeInTheDocument();
      expect(within(row).queryByRole("button", { name: /conocimiento común/i })).toBeNull();
    });

    it("offers Actualizar when the copy is outdated and nothing when the source has no block", async () => {
      stubApi(
        world({
          pc: {
            copies: [],
            sources: [{ sourceId: orgId, type: "ORGANIZATION", state: "OUTDATED" }],
          },
        }),
      );
      open(`player-characters/${kael}`);
      const user = userEvent.setup();
      await user.click(await screen.findByRole("tab", { name: /Organizaciones/ }));
      expect(
        await screen.findByRole("button", {
          name: "Actualizar conocimiento común de Gremio de la Marea",
        }),
      ).toBeInTheDocument();
      await user.click(screen.getByRole("tab", { name: /Ubicaciones conocidas/ }));
      const row = await screen.findByTestId("pc-locations");
      expect(within(row).queryByRole("button", { name: /conocimiento común/i })).toBeNull();
      expect(within(row).queryByText("Conocimiento común al día")).toBeNull();
    });

    it("has the row button in Ubicaciones conocidas", async () => {
      stubApi(
        world({
          pc: {
            copies: [],
            sources: [{ sourceId: puertoId, type: "LOCATION", state: "MISSING" }],
          },
        }),
      );
      open(`player-characters/${kael}`);
      const user = userEvent.setup();
      await user.click(await screen.findByRole("tab", { name: /Ubicaciones conocidas/ }));
      const list = await screen.findByTestId("pc-locations");
      expect(
        await within(list).findByRole("button", { name: /Añadir conocimiento común/ }),
      ).toBeInTheDocument();
    });
  });

  describe("the PC's Ficha tab", () => {
    async function openSheet(w: World) {
      const calls = stubApi(w);
      open(`player-characters/${kael}`);
      const user = userEvent.setup();
      await user.click(await screen.findByRole("tab", { name: "Ficha" }));
      return { calls, user };
    }

    it("enables the roles button only when some class is missing or outdated", async () => {
      const { calls, user } = await openSheet(
        world({
          pc: {
            copies: [],
            sources: [
              { sourceId: orgId, type: "ORGANIZATION", state: "MISSING" },
              { sourceId: classId, type: "CHARACTER_CLASS", state: "OUTDATED" },
            ],
          },
        }),
      );
      const button = await screen.findByRole("button", { name: "Actualizar conocimiento común" });
      await waitFor(() => expect(button).toBeEnabled());
      await user.click(button);
      await waitFor(() =>
        expect(calls).toContainEqual({
          method: "POST",
          path: `${base}/player-characters/${kael}/common-knowledge/classes`,
          body: undefined,
        }),
      );
      await waitFor(() => expect(button).toBeDisabled());
    });

    it("disables the roles button when only non-class sources are pending", async () => {
      await openSheet(
        world({
          pc: {
            copies: [],
            sources: [{ sourceId: orgId, type: "ORGANIZATION", state: "MISSING" }],
          },
        }),
      );
      const button = await screen.findByRole("button", { name: "Actualizar conocimiento común" });
      expect(button).toBeDisabled();
    });

    it("keeps the roles button off when only a concept is pending: it acts on classes only (spec 014 FR-010)", async () => {
      await openSheet(
        world({
          pc: {
            copies: [
              copyOf(puertoId, "Lengua de las Mareas", "WORLD_CONCEPT", "La usan al cantar", true),
            ],
            sources: [{ sourceId: puertoId, type: "WORLD_CONCEPT", state: "OUTDATED" }],
          },
        }),
      );
      // The count shows that the knowledge of the PC was read: the button is disabled while it loads too.
      await screen.findByRole("button", { name: /Conocimiento común \(1\)/ });
      const button = await screen.findByRole("button", { name: "Actualizar conocimiento común" });
      expect(button).toBeDisabled();
    });

    it("names the copy of a concept's block with the mark Concepto and the out-of-date one Desactualizado (spec 014 FR-009)", async () => {
      const w = world({
        pc: {
          copies: [
            copyOf(puertoId, "Lengua de las Mareas", "WORLD_CONCEPT", "La usan al cantar", false),
            copyOf(orgId, "Mareas Vivas", "WORLD_CONCEPT", "Texto viejo", true),
          ],
          sources: [],
        },
      });
      const { user } = await openSheet(w);
      await user.click(await screen.findByRole("button", { name: /Conocimiento común \(2\)/ }));
      const tabs = await screen.findAllByRole("tab", { name: /Lengua de las Mareas|Mareas Vivas/ });
      expect(tabs.map((tab) => tab.textContent)).toEqual([
        "Lengua de las MareasConcepto",
        "Mareas VivasConcepto",
      ]);
      const panel = screen.getByRole("tabpanel", { name: /Lengua de las Mareas/ });
      expect(panel).toHaveTextContent("La usan al cantar");
      expect(within(panel).queryByText("Desactualizado")).toBeNull();
      await user.click(screen.getByRole("tab", { name: /Mareas Vivas/ }));
      expect(await screen.findByText("Desactualizado")).toBeInTheDocument();
    });

    it("says that nothing is registered, folded by default", async () => {
      const { user } = await openSheet(world());
      const toggle = await screen.findByRole("button", { name: /Conocimiento común \(0\)/ });
      expect(toggle).toHaveAttribute("aria-expanded", "false");
      expect(screen.queryByText("Sin conocimiento común registrado")).toBeNull();
      await user.click(toggle);
      expect(screen.getByText("Sin conocimiento común registrado")).toBeInTheDocument();
    });

    it("folds, then shows one tab per copy alphabetically, the mark and the text; Quitar asks first", async () => {
      const w = world({
        pc: {
          copies: [
            copyOf(puertoId, "Puerto Gris", "LOCATION", "El faro lleva años apagado", true),
            copyOf(orgId, "Gremio de la Marea", "ORGANIZATION", "Se saludan con tres golpes"),
          ],
          sources: [],
        },
      });
      const { calls, user } = await openSheet(w);
      const toggle = await screen.findByRole("button", { name: /Conocimiento común \(2\)/ });
      expect(toggle).toHaveAttribute("aria-expanded", "false");
      expect(screen.queryByRole("tab", { name: /Gremio de la Marea/ })).toBeNull();
      toggle.focus();
      await user.keyboard("{Enter}");
      const tabs = await screen.findAllByRole("tab", { name: /Gremio de la Marea|Puerto Gris/ });
      expect(tabs.map((tab) => tab.textContent)).toEqual([
        "Gremio de la MareaOrganización",
        "Puerto GrisUbicación",
      ]);
      const panel = screen.getByRole("tabpanel", { name: /Gremio de la Marea/ });
      expect(panel).toHaveTextContent("Se saludan con tres golpes");
      expect(within(panel).queryByText("Desactualizado")).toBeNull();
      expect(within(panel).getByRole("button", { name: "Quitar" })).toBeInTheDocument();
      await user.click(screen.getByRole("tab", { name: /Puerto Gris/ }));
      expect(await screen.findByText("Desactualizado")).toBeInTheDocument();

      await user.click(screen.getByRole("tab", { name: /Gremio de la Marea/ }));
      await user.click(await screen.findByRole("button", { name: "Quitar" }));
      const dialog = await screen.findByRole("dialog");
      expect(within(dialog).getByText(/«Gremio de la Marea» de Kael/)).toBeInTheDocument();
      expect(calls.some((call) => call.method === "DELETE")).toBe(false);
      await user.click(within(dialog).getByRole("button", { name: "Quitar" }));
      await waitFor(() =>
        expect(calls).toContainEqual({
          method: "DELETE",
          path: `${base}/player-characters/${kael}/common-knowledge/${orgId}`,
          body: undefined,
        }),
      );
      expect(
        await screen.findByRole("button", { name: /Conocimiento común \(1\)/ }),
      ).toBeInTheDocument();
    });

    it("shows the last name of a deleted source as text", async () => {
      const gone = {
        ...copyOf(orgId, "Hermandad", "ORGANIZATION", "Texto"),
        source: { id: orgId, type: "ORGANIZATION", name: "Hermandad", exists: false },
      };
      const { user } = await openSheet(world({ pc: { copies: [gone], sources: [] } }));
      await user.click(await screen.findByRole("button", { name: /Conocimiento común \(1\)/ }));
      expect(await screen.findByRole("tab", { name: "Hermandad (eliminada)" })).toBeInTheDocument();
    });
  });
});
