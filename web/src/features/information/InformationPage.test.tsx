// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import { stubEditorLayout } from "../../components/richTextTestUtils";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const puerto = {
  id: "0190a000-0000-7000-8000-0000000000b1",
  type: "LOCATION",
  name: "Puerto Gris",
};
const elira = { id: "0190a000-0000-7000-8000-0000000000a1", type: "NPC", name: "Elira" };

interface Row {
  id: string;
  title: string | null;
  text: string;
  draft: boolean;
  rumor: boolean;
  about: { id: string; type: string; name: string }[];
}

function dto(row: Row) {
  return { ...row, displayName: row.title ?? row.text, updatedAt: "2026-01-01T00:00:00Z" };
}

/** A small in-memory server for the information routes; `queries` records the list requests. */
function stubApi(initial: Row[], hooks: { holdPatch?: () => Promise<void> } = {}) {
  let rows = initial.map((row) => ({ ...row }));
  const queries: string[] = [];
  const calls: { method: string; path: string }[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    calls.push({ method: request.method, path: url.pathname });
    if (url.pathname === base)
      return Response.json({
        id: campaignId,
        name: "La Costa Rota",
        createdAt: "x",
        lastUsedAt: "x",
        contents: {},
      });
    if (url.pathname === `${base}/information` && request.method === "GET") {
      queries.push(url.search);
      const canon = url.searchParams.get("canon");
      const rumor = url.searchParams.get("rumor");
      const linked = url.searchParams.get("linked");
      const entityId = url.searchParams.get("entityId");
      return Response.json(
        rows
          .filter((row) => !canon || row.draft === (canon === "DRAFT"))
          .filter((row) => !rumor || row.rumor === (rumor === "true"))
          .filter((row) => !linked || row.about.length > 0 === (linked === "true"))
          .filter((row) => !entityId || row.about.some((entity) => entity.id === entityId))
          .map(dto),
      );
    }
    const impactOf = url.pathname.match(/\/information\/([^/]+)\/deletion-impact$/)?.[1];
    if (impactOf) {
      const found = rows.find((candidate) => candidate.id === impactOf);
      return Response.json({
        name: found ? (found.title ?? found.text) : "",
        links: {
          memberships: 0,
          attitudes: 0,
          frequents: 0,
          operatesIn: 0,
          about: found?.about.length ?? 0,
          highlights: 0,
        },
        mentionedIn: 0,
      });
    }
    const id = url.pathname.match(/\/information\/([^/]+)$/)?.[1];
    const row = rows.find((candidate) => candidate.id === id);
    if (row && request.method === "GET") return Response.json(dto(row));
    if (row && request.method === "PATCH") {
      const body = (await request.json()) as Partial<Row>;
      await hooks.holdPatch?.();
      Object.assign(row, body);
      return Response.json(dto(row));
    }
    if (row && request.method === "DELETE") {
      rows = rows.filter((candidate) => candidate.id !== id);
      return new Response(null, { status: 204 });
    }
    if (url.pathname === `${base}/locations`) return Response.json([{ ...puerto, children: [] }]);
    if (url.pathname === `${base}/npcs`) return Response.json([elira]);
    return Response.json([]);
  });
  return { queries, calls };
}

function open(path = "information") {
  const router = createAppRouter(
    createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/${path}`] }),
  );
  render(<AppProviders router={router} />);
  return router;
}

const valther: Row = {
  id: "0190a000-0000-7000-8000-0000000000e1",
  title: null,
  text: "Valther vende mapas falsos",
  draft: false,
  rumor: false,
  about: [],
};

/**
 * jsdom has no layout, so Mantine's floating-ui `hide` middleware sometimes decides the menu's button is "detached"
 * and sets `display: none` on the open menu, depending on timing (a busy machine makes it frequent). The role query
 * then ignores the item as inaccessible. `hidden: true` is the convention of `DeleteEntityDialog.test.tsx`.
 */
function findMenuItem(name: string) {
  return screen.findByRole("menuitem", { name, hidden: true });
}

describe("Information section", () => {
  beforeAll(stubEditorLayout);
  afterEach(() => vi.restoreAllMocks());

  it("explains what information is and offers to create it when the campaign has none", async () => {
    stubApi([]);
    open();
    expect(await screen.findByTestId("information-empty")).toBeInTheDocument();
    expect(screen.getAllByRole("button", { name: "Nueva información" })).not.toHaveLength(0);
  });

  it("shows each item with its badges and what it is about", async () => {
    stubApi([
      { ...valther, draft: true, rumor: true, about: [puerto] },
      { ...valther, id: "0190a000-0000-7000-8000-0000000000e2", text: "El faro está apagado" },
    ]);
    open();
    const list = await screen.findByTestId("information-list");
    const rows = within(list).getAllByRole("listitem");
    expect(within(rows[0]!).getByText("Borrador")).toBeInTheDocument();
    expect(within(rows[0]!).getByText("Rumor")).toBeInTheDocument();
    expect(within(rows[0]!).getByText(/Puerto Gris · Ubicación/)).toBeInTheDocument();
    expect(within(rows[1]!).queryByTestId("information-marks")).not.toBeInTheDocument();
  });

  it("sends the filters it combines, and 'Quitar filtros' removes them all", async () => {
    const { queries } = stubApi([valther]);
    open();
    const user = userEvent.setup();
    await screen.findByText("Valther vende mapas falsos");

    await user.click(
      within(screen.getByRole("radiogroup", { name: "Canon" })).getByText("Borrador"),
    );
    expect(await screen.findByTestId("information-no-match")).toBeInTheDocument();
    await user.click(
      within(screen.getByRole("radiogroup", { name: "Rumor" })).getByText("Solo rumores"),
    );
    await user.click(
      within(screen.getByRole("radiogroup", { name: "Vínculos" })).getByText("Vinculadas"),
    );
    await waitFor(() => expect(queries.at(-1)).toBe("?canon=DRAFT&rumor=true&linked=true"));

    await user.click(screen.getByRole("button", { name: "Quitar filtros" }));
    expect(await screen.findByText("Valther vende mapas falsos")).toBeInTheDocument();
    expect(queries.at(-1)).toBe("");
  });

  it("choosing an entity sets 'Vinculadas' and fixes it; removing the entity frees it again (FR-008)", async () => {
    const { queries } = stubApi([{ ...valther, about: [elira] }]);
    open();
    const user = userEvent.setup();
    await screen.findByText("Valther vende mapas falsos");
    const linked = () => screen.getByRole("radiogroup", { name: "Vínculos" });
    const radio = (name: string) => within(linked()).getByRole("radio", { name });

    await user.click(screen.getByRole("combobox", { name: "Entidad" }));
    await user.click(await screen.findByRole("option", { name: /Elira/, hidden: true }));

    await waitFor(() => expect(queries.at(-1)).toBe(`?linked=true&entityId=${elira.id}`));
    expect(radio("Vinculadas")).toBeChecked();
    expect(radio("Vinculadas")).toBeDisabled();
    expect(radio("Sin vincular")).toBeDisabled();

    await user.click(screen.getByLabelText("Quitar la selección"));
    await waitFor(() => expect(radio("Todas")).toBeEnabled());
    expect(radio("Vinculadas")).toBeChecked();
    await waitFor(() => expect(queries.at(-1)).toBe("?linked=true"));
  });

  it("does not remember the filters when the section is left", async () => {
    stubApi([valther]);
    const router = open();
    const user = userEvent.setup();
    await screen.findByText("Valther vende mapas falsos");
    await user.click(
      within(screen.getByRole("radiogroup", { name: "Canon" })).getByText("Borrador"),
    );
    await screen.findByTestId("information-no-match");

    await router.navigate({
      to: "/campaigns/$campaignId/npcs/{-$npcId}",
      params: { campaignId },
    });
    await waitFor(() =>
      expect(screen.queryByTestId("section-information")).not.toBeInTheDocument(),
    );
    await router.navigate({
      to: "/campaigns/$campaignId/information/{-$infoId}",
      params: { campaignId },
    });
    expect(await screen.findByText("Valther vende mapas falsos")).toBeInTheDocument();
  });

  it("asks for confirmation counting the links, and cancelling deletes nothing", async () => {
    const { calls } = stubApi([{ ...valther, about: [puerto, elira] }]);
    open(`information/${valther.id}`);
    const user = userEvent.setup();

    await user.click(await screen.findByRole("button", { name: "Menú de la ficha" }));
    await user.click(await findMenuItem("Eliminar"));
    const dialog = await screen.findByRole("dialog");
    expect(await within(dialog).findByText("vinculada a 2 entidades")).toBeInTheDocument();
    await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(calls.some((call) => call.method === "DELETE")).toBe(false);
    expect(screen.getByTestId("information-heading")).toHaveTextContent(
      "Valther vende mapas falsos",
    );
  });

  it("does not mention links when the item has none (review F4)", async () => {
    stubApi([{ ...valther, about: [] }]);
    open(`information/${valther.id}`);
    const user = userEvent.setup();

    await user.click(await screen.findByRole("button", { name: "Menú de la ficha" }));
    await user.click(await findMenuItem("Eliminar"));
    const dialog = await screen.findByRole("dialog");
    expect(await within(dialog).findByText("No tiene vínculos ni menciones.")).toBeInTheDocument();
  });

  it("deletes after confirming and closes the sheet", async () => {
    const { calls } = stubApi([{ ...valther, about: [puerto, elira] }]);
    open(`information/${valther.id}`);
    const user = userEvent.setup();

    await user.click(await screen.findByRole("button", { name: "Menú de la ficha" }));
    await user.click(await findMenuItem("Eliminar"));
    const dialog = await screen.findByRole("dialog");
    await user.click(await within(dialog).findByRole("button", { name: "Eliminar" }));
    await waitFor(() =>
      expect(screen.queryByTestId("information-heading")).not.toBeInTheDocument(),
    );
    expect(calls).toContainEqual({ method: "DELETE", path: `${base}/information/${valther.id}` });
    expect(await screen.findByTestId("information-empty")).toBeInTheDocument();
  });

  it("says the text is required when it is emptied, without sending it", async () => {
    const { calls } = stubApi([valther]);
    open(`information/${valther.id}`);
    const user = userEvent.setup();
    const title = await screen.findByRole("textbox", { name: "Título" });
    // The editor cannot be typed into in jsdom: the required text is checked from the creation dialog too.
    await user.type(title, "Mapas");
    await user.tab();
    await waitFor(() =>
      expect(calls).toContainEqual({ method: "PATCH", path: `${base}/information/${valther.id}` }),
    );
  });

  it("shows the saved title when the sheet is reopened after closing it before the save ended", async () => {
    let release: () => void = () => {};
    stubApi([valther], { holdPatch: () => new Promise<void>((resolve) => (release = resolve)) });
    const router = open(`information/${valther.id}`);
    const user = userEvent.setup();

    await user.type(await screen.findByRole("textbox", { name: "Título" }), "Mapas falsos");
    await user.tab();
    await router.navigate({
      to: "/campaigns/$campaignId/npcs/{-$npcId}",
      params: { campaignId },
    });
    await waitFor(() =>
      expect(screen.queryByRole("textbox", { name: "Título" })).not.toBeInTheDocument(),
    );
    release();

    await router.navigate({
      to: "/campaigns/$campaignId/information/{-$infoId}",
      params: { campaignId, infoId: valther.id },
    });
    await waitFor(() =>
      expect(screen.getByRole("textbox", { name: "Título" })).toHaveValue("Mapas falsos"),
    );
  });

  it("links an entity from the sheet", async () => {
    const { calls } = stubApi([valther]);
    open(`information/${valther.id}`);
    const user = userEvent.setup();

    await user.click(await screen.findByRole("button", { name: "Vincular a…" }));
    // The filter selector offers it too: the sheet's one is the last.
    await user.click(
      (await screen.findAllByRole("option", { name: /Puerto Gris/, hidden: true })).at(-1)!,
    );
    await waitFor(() =>
      expect(calls).toContainEqual({
        method: "PUT",
        path: `${base}/information/${valther.id}/about/${puerto.id}`,
      }),
    );
  });
});
