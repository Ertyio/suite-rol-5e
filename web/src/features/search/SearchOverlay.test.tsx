// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import es from "../../i18n/es.json";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const elira = "0190a000-0000-7000-8000-0000000000e1";
const puerto = "0190a000-0000-7000-8000-0000000000a1";
const campaign = {
  id: campaignId,
  name: "La Costa Rota",
  description: null,
  createdAt: "2026-01-01T00:00:00Z",
  lastUsedAt: "2026-01-02T00:00:00Z",
  contents: { NPC: 1, LOCATION: 1 },
};

const results = [
  { type: "LOCATION", id: puerto, name: "Puerto Gris", approximate: false },
  {
    type: "NPC",
    id: elira,
    name: "Elira",
    disambiguator: "del puerto",
    matchedField: "locations",
    approximate: true,
    fragment: [
      { text: "", highlighted: false },
      { text: "Puerto", highlighted: true },
      { text: " Gris", highlighted: false },
    ],
  },
];

/** The `type` parameter of every search of the last `stub()`. */
const typesSeen: (string | null)[] = [];

function stub(extra?: unknown[]) {
  const queries: string[] = [];
  typesSeen.length = 0;
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    if (url.pathname === `/api/campaigns/${campaignId}`) return Response.json(campaign);
    if (url.pathname === `/api/campaigns/${campaignId}/search`) {
      queries.push(url.searchParams.get("q") ?? "");
      typesSeen.push(url.searchParams.get("type"));
      return Response.json({ results: extra ?? results });
    }
    if (url.pathname === `/api/campaigns/${campaignId}/player-characters`) {
      return Response.json([{ id: "pc2", name: "Lyra", active: false }]);
    }
    if (url.pathname.endsWith("/npcs") || url.pathname.endsWith("/locations"))
      return Response.json([]);
    return Response.json({ type: "about:blank", title: "x", status: 404 }, { status: 404 });
  });
  return queries;
}

function renderAt(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
  return { router };
}

/** The results only: the page behind the overlay has its own selects with options. */
async function findResults() {
  const list = await screen.findByRole("listbox", { name: es.search.results });
  return within(list).getAllByRole("option");
}

describe("SearchOverlay", () => {
  afterEach(() => vi.restoreAllMocks());

  it("opens with Ctrl+K and from the search box, and closes with Escape", async () => {
    stub();
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");

    await user.keyboard("{Control>}k{/Control}");
    expect(await screen.findByRole("dialog", { name: es.search.title })).toBeInTheDocument();
    expect(screen.getByRole("combobox", { name: es.search.input })).toHaveFocus();

    await user.keyboard("{Escape}");
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());

    await user.click(screen.getByTestId("search-box"));
    expect(await screen.findByRole("dialog")).toBeInTheDocument();
  });

  it("shows type, name with disambiguator, field and highlighted fragment", async () => {
    const queries = stub();
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox", { name: es.search.input }), "puerto");

    const options = await findResults();
    expect(options).toHaveLength(2);
    expect(options[1]!).toHaveTextContent("PNJ");
    expect(options[1]!).toHaveTextContent("Elira (del puerto)");
    expect(options[1]!).toHaveTextContent(`${es.search.fields.locations}: Puerto Gris`);
    expect(within(options[1]!).getByText("Puerto", { selector: "mark" })).toBeInTheDocument();
    expect(options[1]!).toHaveTextContent(es.search.approximate);
    expect(options[0]!).toHaveTextContent("Ubicación");
    expect(queries).toContain("puerto");
  });

  it("chooses a result with the keyboard and opens its sheet", async () => {
    stub();
    const user = userEvent.setup();
    const { router } = renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox", { name: es.search.input }), "puerto");
    await findResults();

    await user.keyboard("{ArrowDown}{Enter}");

    await waitFor(() =>
      expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/npcs/${elira}`),
    );
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
  });

  it("opens a location result by clicking it", async () => {
    stub();
    const user = userEvent.setup();
    const { router } = renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox", { name: es.search.input }), "puerto");
    await user.click((await findResults())[0]!);

    await waitFor(() =>
      expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/locations/${puerto}`),
    );
  });

  it("opens a PC and an organization result with the keyboard (spec 005 FR-019)", async () => {
    stub([
      { type: "PC", id: "pc2", name: "Lyra", approximate: false },
      { type: "ORGANIZATION", id: "org1", name: "Gremio de la Marea", approximate: false },
    ]);
    const user = userEvent.setup();
    const { router } = renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox", { name: es.search.input }), "a");
    await findResults();

    await user.keyboard("{Enter}");
    await waitFor(() =>
      expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/player-characters/pc2`),
    );

    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox", { name: es.search.input }), "a");
    await findResults();
    await user.keyboard("{ArrowDown}{Enter}");
    await waitFor(() =>
      expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/organizations/org1`),
    );
  });

  it("does not search an empty text", async () => {
    const queries = stub();
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox", { name: es.search.input }), "   ");
    await new Promise((resolve) => setTimeout(resolve, 300));
    expect(queries).toEqual([]);
    expect(screen.queryByRole("listbox", { name: es.search.results })).not.toBeInTheDocument();
  });

  it("keeps the type filter while the overlay is open and sends it to the API", async () => {
    stub();
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    const dialog = await screen.findByRole("dialog");
    await user.click(within(dialog).getByRole("button", { name: "Ubicación" }));
    expect(within(dialog).getByRole("button", { name: "Ubicación" })).toHaveAttribute(
      "aria-pressed",
      "true",
    );
    await user.type(screen.getByRole("combobox", { name: es.search.input }), "gris");
    await waitFor(() => expect(typesSeen).toContain("LOCATION"));

    await user.clear(screen.getByRole("combobox", { name: es.search.input }));
    await user.type(screen.getByRole("combobox", { name: es.search.input }), "gremio");
    expect(within(dialog).getByRole("button", { name: "Ubicación" })).toHaveAttribute(
      "aria-pressed",
      "true",
    );

    await user.click(within(dialog).getByRole("button", { name: "Todos" }));
    await waitFor(() => expect(typesSeen.at(-1)).toBeNull());
  });

  it("shows the PC and organization badges, marks inactive PCs and styles secret fragments", async () => {
    stub([
      { type: "PC", id: "pc2", name: "Lyra", approximate: false },
      { type: "ORGANIZATION", id: "o1", name: "Gremio", approximate: false },
      {
        type: "NPC",
        id: elira,
        name: "Elira",
        approximate: false,
        matchedField: "secret",
        fragment: [{ text: "espía", highlighted: true }],
      },
    ]);
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox", { name: es.search.input }), "x");
    const options = await findResults();
    expect(options[0]!).toHaveTextContent("PJ");
    expect(within(options[0]!).getByTestId("inactive-mark")).toBeInTheDocument();
    expect(options[1]!).toHaveTextContent("Organización");
    expect(options[2]!).toHaveTextContent(`${es.search.fields.secret}: espía`);
    expect(within(options[2]!).getByTestId("lock-icon")).toBeInTheDocument();
  });

  it("filters by and badges a class or trade, and opens its own sheet (spec 008 FR-003)", async () => {
    stub([{ type: "CHARACTER_CLASS", id: "k1", name: "Pícaro", approximate: false }]);
    const user = userEvent.setup();
    const { router } = renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    const dialog = await screen.findByRole("dialog");
    await user.click(within(dialog).getByRole("button", { name: "Clase u oficio" }));
    await user.type(screen.getByRole("combobox", { name: es.search.input }), "pica");
    await waitFor(() => expect(typesSeen).toContain("CHARACTER_CLASS"));
    const options = await findResults();
    expect(options[0]!).toHaveTextContent("Clase u oficio");
    expect(options[0]!).toHaveTextContent("Pícaro");

    await user.keyboard("{Enter}");
    await waitFor(() =>
      expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/character-classes/k1`),
    );
  });

  it("filters by and badges a world concept, and opens its own sheet (spec 014 FR-006)", async () => {
    stub([{ type: "WORLD_CONCEPT", id: "w1", name: "Lengua de las Mareas", approximate: false }]);
    const user = userEvent.setup();
    const { router } = renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    const dialog = await screen.findByRole("dialog");
    await user.click(within(dialog).getByRole("button", { name: "Concepto" }));
    await user.type(screen.getByRole("combobox", { name: es.search.input }), "marea");
    await waitFor(() => expect(typesSeen).toContain("WORLD_CONCEPT"));
    const options = await findResults();
    expect(options[0]!).toHaveTextContent("Concepto");
    expect(options[0]!).toHaveTextContent("Lengua de las Mareas");

    await user.keyboard("{Enter}");
    await waitFor(() =>
      expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/concepts/w1`),
    );
  });

  it("names the field of a match in a common knowledge block (spec 008 FR-019)", async () => {
    stub([
      {
        type: "ORGANIZATION",
        id: "o1",
        name: "Gremio de la Marea",
        approximate: false,
        matchedField: "commonKnowledge",
        fragment: [{ text: "tres golpes", highlighted: true }],
      },
    ]);
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox", { name: es.search.input }), "golpes");
    const options = await findResults();
    expect(options[0]!).toHaveTextContent("Conocimiento común: tres golpes");
  });
  const relationResult = {
    type: "RELATION",
    id: "r1",
    name: "hermano de",
    approximate: false,
    draft: true,
    rumor: false,
    fragment: [{ text: "hermano de", highlighted: true }],
    relation: {
      from: { id: "v1", type: "NPC", name: "Varo" },
      to: { id: "e1", type: "NPC", name: "Elira" },
      label: "hermano de",
      freeRelationId: "fr1",
      typed: [
        {
          key: "t1",
          kind: "ATTITUDE_TOWARDS",
          linkId: "l1",
          source: { id: "v1", type: "NPC", name: "Varo" },
          target: { id: "p1", type: "PC", name: "Kael" },
          attitude: "TRUSTS",
          changedAt: "2026-01-01T00:00:00Z",
        },
        {
          key: "t2",
          kind: "MEMBER_OF",
          linkId: "l2",
          source: { id: "v1", type: "NPC", name: "Varo" },
          target: { id: "g1", type: "ORGANIZATION", name: "Gremio" },
          changedAt: "2026-01-01T00:00:00Z",
        },
      ],
    },
  };

  it("shows a relation result with its badge, typed chips and draft mark (spec 010 FR-011)", async () => {
    stub([relationResult]);
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox", { name: es.search.input }), "hermano");
    const options = await findResults();
    expect(options[0]!).toHaveTextContent("Relación");
    expect(within(options[0]!).getByTestId("relation-result-title")).toHaveTextContent(
      "Varo — hermano de → Elira",
    );
    expect(within(options[0]!).getByText("hermano de", { selector: "mark" })).toBeInTheDocument();
    const chips = within(options[0]!).getAllByTestId("typed-chip");
    expect(chips.map((chip) => chip.textContent)).toEqual(["actitud hacia · Confía", "miembro de"]);
    expect(options[0]!).toHaveTextContent("Borrador");
    expect(options[0]!).not.toHaveTextContent("relaciones:");
  });

  it("filters by 'Relaciones' with type=RELATION and opens the section filtered by both ends (spec 010 FR-011)", async () => {
    stub([relationResult]);
    const user = userEvent.setup();
    const { router } = renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    const dialog = await screen.findByRole("dialog");
    await user.click(within(dialog).getByRole("button", { name: "Relaciones" }));
    await user.type(screen.getByRole("combobox", { name: es.search.input }), "hermano");
    await waitFor(() => expect(typesSeen).toContain("RELATION"));
    await findResults();
    await user.keyboard("{Enter}");
    await waitFor(() =>
      expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/relations`),
    );
    expect(router.state.location.search).toEqual({ entity: "v1", other: "e1" });
  });
});

describe("SearchOverlay aliases and role control (spec 017 FR-004, FR-005, FR-024)", () => {
  afterEach(() => vi.restoreAllMocks());

  /** The stub of the file, with the classification values and a record of the `value` parameters of the search. */
  function stubWithValues(searchResults: unknown[]) {
    stub(searchResults);
    const plain = globalThis.fetch;
    const valuesSeen: string[][] = [];
    vi.stubGlobal("fetch", async (request: Request) => {
      const url = new URL(request.url);
      if (url.pathname === `/api/campaigns/${campaignId}/classification-values`)
        return url.searchParams.get("type") === "NPC"
          ? Response.json({ kind: "ROLE", values: [{ value: "Herrero", count: 1 }] })
          : Response.json({ kind: "TYPE", values: [] });
      if (url.pathname === `/api/campaigns/${campaignId}/search`)
        valuesSeen.push(url.searchParams.getAll("value"));
      return plain(request);
    });
    return valuesSeen;
  }

  it("shows 'alias: <alias>' under the name, with the secret mark when it is in the secret part", async () => {
    stubWithValues([
      { type: "NPC", id: elira, name: "Elira", approximate: false, alias: "la Sombra" },
      {
        type: "NPC",
        id: puerto,
        name: "Duque Aldren",
        disambiguator: "de Marea",
        approximate: false,
        alias: "el Encapuchado",
        matchedField: "secret",
        fragment: null,
      },
    ]);
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox", { name: es.search.input }), "x");
    const options = await findResults();

    expect(options[0]!).toHaveTextContent("Elira");
    expect(options[0]!).toHaveTextContent("alias: la Sombra");
    expect(within(options[0]!).queryByTestId("lock-icon")).not.toBeInTheDocument();
    expect(options[1]!).toHaveTextContent("Duque Aldren (de Marea)");
    expect(options[1]!).toHaveTextContent("alias: el Encapuchado");
    expect(within(options[1]!).getByTestId("lock-icon")).toBeInTheDocument();
  });

  it("offers 'Rol' after choosing NPCs, sends the values and clears them with 'Todos'", async () => {
    Element.prototype.scrollIntoView = () => undefined;
    const valuesSeen = stubWithValues([]);
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    const dialog = await screen.findByRole("dialog");
    expect(within(dialog).queryByRole("combobox", { name: "Rol" })).not.toBeInTheDocument();

    await user.click(within(dialog).getByRole("button", { name: "PNJ" }));
    const role = await within(dialog).findByRole("combobox", { name: "Rol" });
    role.focus();
    await user.keyboard("{ArrowDown}{Enter}");
    await user.type(screen.getByRole("combobox", { name: es.search.input }), "e");
    await waitFor(() => expect(valuesSeen.at(-1)).toEqual(["Herrero"]));

    await user.click(within(dialog).getByRole("button", { name: "Todos" }));
    await waitFor(() =>
      expect(within(dialog).queryByRole("combobox", { name: "Rol" })).not.toBeInTheDocument(),
    );
    await waitFor(() => expect(valuesSeen.at(-1)).toEqual([]));
  });

  it("asks for no filter values for an entity type that has no types nor roles (review F3)", async () => {
    stubWithValues([]);
    const plain = globalThis.fetch;
    const asked: string[] = [];
    vi.stubGlobal("fetch", async (request: Request) => {
      const url = new URL(request.url);
      if (url.pathname === `/api/campaigns/${campaignId}/classification-values`)
        asked.push(url.searchParams.get("type") ?? "");
      return plain(request);
    });
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    const dialog = await screen.findByRole("dialog");
    await user.click(within(dialog).getByRole("button", { name: "Información" }));
    await user.click(within(dialog).getByRole("button", { name: "Clase u oficio" }));
    await user.click(within(dialog).getByRole("button", { name: "PNJ" }));
    await waitFor(() => expect(asked).toContain("NPC"));
    expect(asked).not.toContain("INFORMATION");
    expect(asked).not.toContain("CHARACTER_CLASS");
  });

  it("shows no second control for an entity type without types or roles", async () => {
    stubWithValues([]);
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    const dialog = await screen.findByRole("dialog");
    await user.click(within(dialog).getByRole("button", { name: "Ubicación" }));
    await waitFor(() =>
      expect(within(dialog).queryByRole("combobox", { name: /Tipo$|Rol/ })).not.toBeInTheDocument(),
    );
  });
});
