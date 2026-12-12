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
const aguja = {
  id: "0190a000-0000-7000-8000-0000000000e1",
  name: "Aguja del Alba",
  types: ["reliquia", "mágico"],
  secret: "Late cuando hay peligro",
};
const ambar = { id: "0190a000-0000-7000-8000-0000000000e2", name: "Ámbar Antiguo", types: [] };
const STARTING = ["reliquia", "mágico", "mundano", "material", "arma", "documento", "tesoro"];

interface Options {
  items?: { id: string; name: string; types: string[]; disambiguator?: string }[];
  impact?: Record<string, unknown>;
}

function stubApi({ items = [ambar, aguja], impact }: Options = {}) {
  const calls: { method: string; path: string; search: string }[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    calls.push({ method: request.method, path: url.pathname, search: url.search });
    if (url.pathname === base)
      return Response.json({
        id: campaignId,
        name: "x",
        createdAt: "x",
        lastUsedAt: "x",
        contents: {},
      });
    if (url.pathname === `${base}/items` && request.method === "POST")
      return Response.json(
        { ...ambar, id: "0190a000-0000-7000-8000-0000000000e9", name: "Nuevo" },
        { status: 201 },
      );
    if (url.pathname === `${base}/items`) return Response.json(items);
    if (url.pathname === `${base}/items/${aguja.id}/deletion-impact`)
      return Response.json(
        impact ?? { name: aguja.name, mentions: 1, freeRelations: 2, informationItems: 1 },
      );
    // The server keeps the first spelling of a type: "mundano" is saved as the one it already knows.
    if (url.pathname === `${base}/items/${aguja.id}` && request.method === "PATCH")
      return Response.json({ ...aguja, types: ["reliquia", "mágico", "Mundano"] });
    if (url.pathname === `${base}/items/${aguja.id}`) return Response.json(aguja);
    if (url.pathname === `${base}/item-types`) return Response.json(STARTING);
    if (
      url.pathname.endsWith("/mentioned-in") ||
      url.pathname.endsWith("/information") ||
      url.pathname.endsWith("/holders") ||
      url.pathname.endsWith("/locations")
    )
      return Response.json([]);
    return Response.json({ type: "about:blank", title: "x", status: 404 }, { status: 404 });
  });
  return calls;
}

function renderAt(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
  return { router };
}

describe("ItemsPage", () => {
  beforeAll(stubEditorLayout);
  afterEach(() => vi.restoreAllMocks());

  it("shows the section title, the empty text and the button that creates (FR-002)", async () => {
    stubApi({ items: [] });
    renderAt(`/campaigns/${campaignId}/items`);

    expect(await screen.findByRole("heading", { name: "Objetos" })).toBeInTheDocument();
    expect(await screen.findByText("Todavía no hay objetos. Crea el primero.")).toBeVisible();
    expect(screen.getByRole("button", { name: "Nuevo objeto" })).toBeVisible();
  });

  it("puts the section right after Conceptos del mundo in the side bar (FR-002)", async () => {
    stubApi({ items: [] });
    renderAt(`/campaigns/${campaignId}/items`);

    const bar = await screen.findByRole("navigation", { name: "Secciones de la campaña" });
    const names = within(bar)
      .getAllByRole("link")
      .map((link) => link.textContent);
    expect(names.indexOf("Objetos")).toBe(names.indexOf("Conceptos del mundo") + 1);
  });

  it("lists the objects with their types and no empty text (FR-002)", async () => {
    stubApi();
    renderAt(`/campaigns/${campaignId}/items`);

    const list = await screen.findByTestId("item-list");
    const rows = within(list).getAllByRole("listitem");
    expect(rows).toHaveLength(2);
    expect(rows[0]).toHaveTextContent("Ámbar Antiguo");
    expect(within(rows[0]!).queryByTestId("item-types")).not.toBeInTheDocument();
    expect(within(rows[1]!).getByText("reliquia")).toBeInTheDocument();
    expect(within(rows[1]!).getByText("mágico")).toBeInTheDocument();
    expect(screen.queryByText("Todavía no hay objetos. Crea el primero.")).not.toBeInTheDocument();
  });

  it("opens a dialog with Nombre and Distintivo, creates and opens the sheet (FR-001, FR-002)", async () => {
    const user = userEvent.setup();
    const calls = stubApi({ items: [] });
    const { router } = renderAt(`/campaigns/${campaignId}/items`);

    await user.click(await screen.findByRole("button", { name: "Nuevo objeto" }));
    const dialog = await screen.findByRole("dialog", { name: "Nuevo objeto" });
    await user.type(within(dialog).getByRole("textbox", { name: "Nombre" }), "Nuevo");
    await user.type(within(dialog).getByRole("textbox", { name: "Distintivo" }), "del faro");
    await user.click(within(dialog).getByRole("button", { name: "Crear" }));

    await waitFor(() =>
      expect(router.state.location.pathname).toBe(
        `/campaigns/${campaignId}/items/0190a000-0000-7000-8000-0000000000e9`,
      ),
    );
    expect(calls.some((call) => call.method === "POST" && call.path === `${base}/items`)).toBe(
      true,
    );
  });

  it("lays the sheet out in the order of FR-004, without common knowledge, with its own URL", async () => {
    stubApi();
    renderAt(`/campaigns/${campaignId}/items/${aguja.id}`);

    expect(await screen.findByTestId("item-heading")).toHaveTextContent("Aguja del Alba");
    const sheet = screen.getByRole("region", { name: "Ficha de Aguja del Alba" });
    await screen.findByRole("heading", { name: "Información", level: 3 });
    expect(
      within(sheet)
        .getAllByRole("heading", { level: 3 })
        .map((node) => node.textContent),
    ).toEqual(["Lo tienen", "Está en", "Relaciones", "Información"]);
    expect(within(sheet).queryByText("Conocimiento común")).toBeNull();
    const text = sheet.textContent ?? "";
    const positions = [
      "Descripción",
      "Tipos",
      "Lo tienen",
      "Está en",
      "Relaciones",
      "Información",
    ].map((title) => text.indexOf(title));
    expect(positions).toEqual([...positions].sort((a, b) => a - b));
    expect(screen.getByRole("button", { name: /Parte secreta/ })).toBeInTheDocument();
    expect(screen.getByText("mágico", { selector: ".mantine-Pill-label" })).toBeInTheDocument();
  });

  it("shows the types the server returned after saving them (FR-003)", async () => {
    const user = userEvent.setup();
    stubApi();
    renderAt(`/campaigns/${campaignId}/items/${aguja.id}`);

    await user.type(await screen.findByRole("textbox", { name: "Tipos" }), "mundano{Enter}");

    expect(await screen.findByText("Mundano", { selector: ".mantine-Pill-label" })).toBeVisible();
    expect(screen.queryByText("mundano", { selector: ".mantine-Pill-label" })).toBeNull();
  });

  it("suggests the seven starting types, in order, on focusing an empty Tipos (FR-003)", async () => {
    const user = userEvent.setup();
    stubApi();
    renderAt(`/campaigns/${campaignId}/items/${aguja.id}`);

    await user.click(await screen.findByRole("textbox", { name: "Tipos" }));
    const options = await screen.findAllByRole("option", { hidden: true });
    expect(options.map((option) => option.textContent)).toEqual(STARTING);
  });

  it("summarises the deletion with mentions, free relations and information items (FR-008)", async () => {
    const user = userEvent.setup();
    stubApi();
    renderAt(`/campaigns/${campaignId}/items/${aguja.id}`);

    await user.click(await screen.findByRole("button", { name: "Menú de la ficha", hidden: true }));
    await user.click(await screen.findByRole("menuitem", { name: "Eliminar", hidden: true }));
    const dialog = await screen.findByRole("dialog");
    expect(await within(dialog).findByText("mencionada en 1 texto")).toBeInTheDocument();
    expect(within(dialog).getByText("2 relaciones libres")).toBeInTheDocument();
    expect(within(dialog).getByText("1 información vinculada")).toBeInTheDocument();
  });

  it("says plural mentions and several informations in the plural (FR-008)", async () => {
    const user = userEvent.setup();
    stubApi({
      impact: { name: aguja.name, mentions: 3, freeRelations: 1, informationItems: 2 },
    });
    renderAt(`/campaigns/${campaignId}/items/${aguja.id}`);

    await user.click(await screen.findByRole("button", { name: "Menú de la ficha", hidden: true }));
    await user.click(await screen.findByRole("menuitem", { name: "Eliminar", hidden: true }));
    const dialog = await screen.findByRole("dialog");
    expect(await within(dialog).findByText("mencionada en 3 textos")).toBeInTheDocument();
    expect(within(dialog).getByText("1 relación libre")).toBeInTheDocument();
    expect(within(dialog).getByText("2 informaciones vinculadas")).toBeInTheDocument();
  });
  it.each([
    [1, 1, "1 portador", "1 ubicación"],
    [3, 2, "3 portadores", "2 ubicaciones"],
  ])(
    "counts the holders and the locations of the object (spec 016 FR-008): %i and %i",
    async (holders, locations, holdersText, locationsText) => {
      const user = userEvent.setup();
      stubApi({
        impact: {
          name: aguja.name,
          mentions: 0,
          freeRelations: 0,
          informationItems: 0,
          holders,
          locations,
        },
      });
      renderAt(`/campaigns/${campaignId}/items/${aguja.id}`);

      await user.click(
        await screen.findByRole("button", { name: "Menú de la ficha", hidden: true }),
      );
      await user.click(await screen.findByRole("menuitem", { name: "Eliminar", hidden: true }));
      const dialog = await screen.findByRole("dialog");
      expect(await within(dialog).findByText(holdersText)).toBeInTheDocument();
      expect(within(dialog).getByText(locationsText)).toBeInTheDocument();
    },
  );
});
