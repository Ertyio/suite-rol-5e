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
const lengua = {
  id: "0190a000-0000-7000-8000-0000000000e1",
  name: "Lengua de las Mareas",
  types: ["idioma", "tradición"],
  secret: "Los ahogados la entienden",
};
const ambar = { id: "0190a000-0000-7000-8000-0000000000e2", name: "Ámbar Antiguo", types: [] };
const STARTING = [
  "idioma",
  "cultura",
  "pueblo",
  "material",
  "doctrina",
  "tradición",
  "tecnología",
  "historia",
  "criatura",
  "fenómeno",
];

interface Options {
  concepts?: { id: string; name: string; types: string[]; disambiguator?: string }[];
  impact?: Record<string, unknown>;
}

function stubApi({ concepts = [ambar, lengua], impact }: Options = {}) {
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
    if (url.pathname === `${base}/concepts` && request.method === "POST")
      return Response.json(
        { ...ambar, id: "0190a000-0000-7000-8000-0000000000e9", name: "Nuevo" },
        { status: 201 },
      );
    if (url.pathname === `${base}/concepts`) return Response.json(concepts);
    if (url.pathname === `${base}/concepts/${lengua.id}/deletion-impact`)
      return Response.json(
        impact ?? {
          name: lengua.name,
          mentions: 1,
          freeRelations: 2,
          informationItems: 1,
          copiesKept: 2,
        },
      );
    // The server keeps the first spelling of a type: "cultura" is saved as the one it already knows.
    if (url.pathname === `${base}/concepts/${lengua.id}` && request.method === "PATCH")
      return Response.json({ ...lengua, types: ["idioma", "tradición", "Cultura"] });
    if (url.pathname === `${base}/concepts/${lengua.id}`) return Response.json(lengua);
    if (url.pathname === `${base}/concept-types`) return Response.json(STARTING);
    if (url.pathname === `${base}/common-knowledge/blocks/${lengua.id}`)
      return Response.json({
        source: { id: lengua.id, type: "WORLD_CONCEPT", name: lengua.name },
        text: "",
        assignees: [],
      });
    if (url.pathname.endsWith("/mentioned-in") || url.pathname.endsWith("/information"))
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

describe("ConceptsPage", () => {
  beforeAll(stubEditorLayout);
  afterEach(() => vi.restoreAllMocks());

  it("shows the section title, the empty text and the button that creates (FR-002)", async () => {
    stubApi({ concepts: [] });
    renderAt(`/campaigns/${campaignId}/concepts`);

    expect(await screen.findByRole("heading", { name: "Conceptos del mundo" })).toBeInTheDocument();
    expect(await screen.findByText("Todavía no hay conceptos. Crea el primero.")).toBeVisible();
    expect(screen.getByRole("button", { name: "Nuevo concepto" })).toBeVisible();
  });

  it("puts the section after Clases y oficios in the side bar (FR-002)", async () => {
    stubApi({ concepts: [] });
    renderAt(`/campaigns/${campaignId}/concepts`);

    const bar = await screen.findByRole("navigation", { name: "Secciones de la campaña" });
    const names = within(bar)
      .getAllByRole("link")
      .map((link) => link.textContent);
    expect(names.indexOf("Conceptos del mundo")).toBe(names.indexOf("Clases y oficios") + 1);
  });

  it("lists the concepts with their types and no empty text (FR-002)", async () => {
    stubApi();
    renderAt(`/campaigns/${campaignId}/concepts`);

    const list = await screen.findByTestId("concept-list");
    const rows = within(list).getAllByRole("listitem");
    expect(rows).toHaveLength(2);
    expect(rows[0]).toHaveTextContent("Ámbar Antiguo");
    expect(within(rows[0]!).queryByTestId("concept-types")).not.toBeInTheDocument();
    expect(within(rows[1]!).getByText("idioma")).toBeInTheDocument();
    expect(within(rows[1]!).getByText("tradición")).toBeInTheDocument();
    expect(
      screen.queryByText("Todavía no hay conceptos. Crea el primero."),
    ).not.toBeInTheDocument();
  });

  it("opens a dialog with Nombre and Distintivo, creates and opens the sheet (FR-001, FR-002)", async () => {
    const user = userEvent.setup();
    const calls = stubApi({ concepts: [] });
    const { router } = renderAt(`/campaigns/${campaignId}/concepts`);

    await user.click(await screen.findByRole("button", { name: "Nuevo concepto" }));
    const dialog = await screen.findByRole("dialog", { name: "Nuevo concepto" });
    expect(within(dialog).getByRole("textbox", { name: "Nombre" })).toBeInTheDocument();
    await user.type(within(dialog).getByRole("textbox", { name: "Nombre" }), "Nuevo");
    await user.type(within(dialog).getByRole("textbox", { name: "Distintivo" }), "de la costa");
    await user.click(within(dialog).getByRole("button", { name: "Crear" }));

    await waitFor(() =>
      expect(router.state.location.pathname).toBe(
        `/campaigns/${campaignId}/concepts/0190a000-0000-7000-8000-0000000000e9`,
      ),
    );
    expect(calls.some((call) => call.method === "POST" && call.path === `${base}/concepts`)).toBe(
      true,
    );
  });

  it("lays the sheet out in the order of FR-004 with its own URL", async () => {
    stubApi();
    renderAt(`/campaigns/${campaignId}/concepts/${lengua.id}`);

    expect(await screen.findByTestId("concept-heading")).toHaveTextContent("Lengua de las Mareas");
    const sheet = screen.getByRole("region", { name: "Ficha de Lengua de las Mareas" });
    await screen.findByRole("heading", { name: "Información", level: 3 });
    expect(
      within(sheet)
        .getAllByRole("heading", { level: 3 })
        .map((node) => node.textContent),
    ).toEqual(["Conocimiento común", "Relaciones", "Información"]);
    // Description, Tipos and the secret part are fields; Tipos sits between the block and the groups.
    const text = sheet.textContent ?? "";
    const positions = [
      "Descripción",
      "Conocimiento común",
      "Tipos",
      "Relaciones",
      "Información",
    ].map((title) => text.indexOf(title));
    expect(positions).toEqual([...positions].sort((a, b) => a - b));
    expect(screen.getByRole("button", { name: /Parte secreta/ })).toBeInTheDocument();
    expect(screen.getByText("tradición", { selector: ".mantine-Pill-label" })).toBeInTheDocument();
  });

  it("shows the types the server returned after saving them (FR-003)", async () => {
    const user = userEvent.setup();
    stubApi();
    renderAt(`/campaigns/${campaignId}/concepts/${lengua.id}`);

    await user.type(await screen.findByRole("textbox", { name: "Tipos" }), "cultura{Enter}");

    expect(await screen.findByText("Cultura", { selector: ".mantine-Pill-label" })).toBeVisible();
    expect(screen.queryByText("cultura", { selector: ".mantine-Pill-label" })).toBeNull();
  });

  it("suggests the ten starting types, in order, on focusing an empty Tipos (FR-003)", async () => {
    const user = userEvent.setup();
    stubApi();
    renderAt(`/campaigns/${campaignId}/concepts/${lengua.id}`);

    await user.click(await screen.findByRole("textbox", { name: "Tipos" }));
    const options = await screen.findAllByRole("option", { hidden: true });
    expect(options.map((option) => option.textContent)).toEqual(STARTING);
  });

  it("summarises the deletion with the copies the PCs keep, in plural and singular (FR-008)", async () => {
    const user = userEvent.setup();
    stubApi();
    renderAt(`/campaigns/${campaignId}/concepts/${lengua.id}`);

    await user.click(await screen.findByRole("button", { name: "Menú de la ficha", hidden: true }));
    await user.click(await screen.findByRole("menuitem", { name: "Eliminar", hidden: true }));
    const dialog = await screen.findByRole("dialog");
    expect(await within(dialog).findByText("mencionada en 1 texto")).toBeInTheDocument();
    expect(within(dialog).getByText("2 relaciones libres")).toBeInTheDocument();
    expect(within(dialog).getByText("1 información vinculada")).toBeInTheDocument();
    expect(
      within(dialog).getByText("2 PJs conservan su copia del conocimiento común"),
    ).toBeInTheDocument();
  });

  it("says one PC keeps its copy in the singular (FR-008)", async () => {
    const user = userEvent.setup();
    stubApi({
      impact: {
        name: lengua.name,
        mentions: 0,
        freeRelations: 0,
        informationItems: 0,
        copiesKept: 1,
      },
    });
    renderAt(`/campaigns/${campaignId}/concepts/${lengua.id}`);

    await user.click(await screen.findByRole("button", { name: "Menú de la ficha", hidden: true }));
    await user.click(await screen.findByRole("menuitem", { name: "Eliminar", hidden: true }));
    const dialog = await screen.findByRole("dialog");
    expect(
      await within(dialog).findByText("1 PJ conserva su copia del conocimiento común"),
    ).toBeInTheDocument();
  });
});
