// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const elira = { id: "0190a000-0000-7000-8000-0000000000a1", name: "Elira", roles: ["mercader"] };
const eliraPuerto = {
  id: "0190a000-0000-7000-8000-0000000000a2",
  name: "Elira",
  disambiguator: "del puerto",
  roles: [],
};
const base = `/api/campaigns/${campaignId}`;

type Handler = (request: Request) => Response | Promise<Response | undefined> | undefined;

function stubApi(
  npcs: {
    id: string;
    name: string;
    disambiguator?: string;
    roles: string[];
    partyStance?: string;
    narrativeStatus?: string;
  }[],
  extra: Handler = () => undefined,
) {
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
        contents: { NPC: npcs.length, LOCATION: 0 },
      });
    if (url.pathname === `${base}/npcs` && request.method === "GET")
      return Response.json(
        npcs.map((npc) => ({
          id: npc.id,
          name: npc.name,
          disambiguator: npc.disambiguator,
          partyStance: npc.partyStance,
          narrativeStatus: npc.narrativeStatus,
        })),
      );
    if (url.pathname === `${base}/npc-roles`) return Response.json(["mercader"]);
    if (url.pathname.endsWith("/frequented-locations")) return Response.json([]);
    if (url.pathname === `${base}/player-characters`) return Response.json([]);
    if (url.pathname.endsWith("/attitudes")) return Response.json([]);
    if (url.pathname.endsWith("/organizations")) return Response.json([]);
    if (url.pathname.endsWith("/items")) return Response.json([]);
    const match = url.pathname.match(/\/npcs\/([^/]+)$/);
    if (match && request.method === "GET") {
      const npc = npcs.find((n) => n.id === match[1]);
      if (npc) return Response.json(npc);
    }
    return Response.json({ type: "about:blank", title: "x", status: 404 }, { status: 404 });
  });
  return calls;
}

function duplicate(matches: unknown[]) {
  return Response.json(
    { type: "urn:suite-rol-5e:problem:duplicate-name", title: "dup", status: 409, matches },
    { status: 409, headers: { "content-type": "application/problem+json" } },
  );
}

function renderAt(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
  return { router };
}

describe("NpcsPage", () => {
  afterEach(() => vi.restoreAllMocks());

  it("lists the NPCs with the disambiguator next to the name", async () => {
    stubApi([elira, eliraPuerto]);
    renderAt(`/campaigns/${campaignId}/npcs`);

    const list = await screen.findByTestId("npc-list");
    expect(await within(list).findByText("Elira")).toBeInTheDocument();
    expect(within(list).getByText("Elira (del puerto)")).toBeInTheDocument();
  });

  it("shows the empty text and no incomplete warning for a bare NPC", async () => {
    stubApi([]);
    renderAt(`/campaigns/${campaignId}/npcs`);
    expect(await screen.findByText("Todavía no hay PNJs. Crea el primero.")).toBeInTheDocument();

    vi.restoreAllMocks();
    stubApi([elira]);
    renderAt(`/campaigns/${campaignId}/npcs/${elira.id}`);
    expect(await screen.findByTestId("npc-heading")).toHaveTextContent("Elira");
    expect(screen.queryByText(/incompleta|incompleto/i)).not.toBeInTheDocument();
  });

  it("creates an NPC with only its name and opens its sheet", async () => {
    const user = userEvent.setup();
    const calls = stubApi([], (request) => {
      if (request.method === "POST" && request.url.endsWith("/npcs"))
        return Response.json({ id: elira.id, name: "Elira", roles: [] }, { status: 201 });
    });
    const { router } = renderAt(`/campaigns/${campaignId}/npcs`);

    await user.click(await screen.findByRole("button", { name: "Nuevo PNJ" }));
    await user.type(await screen.findByLabelText("Nombre"), "Elira");
    await user.click(screen.getByRole("button", { name: "Crear" }));

    await waitFor(() =>
      expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/npcs/${elira.id}`),
    );
    expect(calls.find((c) => c.method === "POST")?.body).toEqual({ name: "Elira" });
  });

  it("saves a field when it loses focus, sending only that field, and null to clear", async () => {
    const user = userEvent.setup();
    const full = { ...elira, motivations: "Mercader del puerto", roles: ["mercader"] };
    const calls = stubApi([full], (request) => {
      if (request.method === "PATCH") return Response.json({ ...full, motivations: undefined });
    });
    renderAt(`/campaigns/${campaignId}/npcs/${full.id}`);

    const motivations = await screen.findByLabelText("Motivaciones");
    await waitFor(() => expect(motivations).toHaveValue("Mercader del puerto"));
    expect(screen.queryByRole("button", { name: "Guardar" })).not.toBeInTheDocument();
    await user.clear(motivations);
    await user.tab();

    await waitFor(() => expect(calls.some((c) => c.method === "PATCH")).toBe(true));
    expect(calls.filter((c) => c.method === "PATCH").map((c) => c.body)).toEqual([
      { motivations: null },
    ]);
    expect(await screen.findByText("Guardado")).toBeInTheDocument();
  });

  it("does not save a field that lost focus without changing", async () => {
    const user = userEvent.setup();
    const calls = stubApi([elira]);
    renderAt(`/campaigns/${campaignId}/npcs/${elira.id}`);

    const name = await screen.findByLabelText("Nombre");
    await waitFor(() => expect(name).toHaveValue("Elira"));
    await user.click(name);
    await user.tab();

    expect(calls.some((c) => c.method === "PATCH")).toBe(false);
  });

  it("saves a one-line field on Enter", async () => {
    const user = userEvent.setup();
    const calls = stubApi([elira], (request) => {
      if (request.method === "PATCH")
        return Response.json({ ...elira, disambiguator: "del puerto" });
    });
    renderAt(`/campaigns/${campaignId}/npcs/${elira.id}`);

    await screen.findByLabelText("Descripción");
    await user.type(screen.getByLabelText("Distintivo"), "del puerto{Enter}");
    await waitFor(() =>
      expect(calls.filter((c) => c.method === "PATCH").map((c) => c.body)).toEqual([
        { disambiguator: "del puerto" },
      ]),
    );
  });

  it("writes a new line on Enter in a text area instead of saving", async () => {
    const user = userEvent.setup();
    const calls = stubApi([elira]);
    renderAt(`/campaigns/${campaignId}/npcs/${elira.id}`);

    const motivations = await screen.findByLabelText("Motivaciones");
    await user.type(motivations, "Vende mapas{Enter}");

    expect(motivations).toHaveValue("Vende mapas\n");
    expect(calls.some((c) => c.method === "PATCH")).toBe(false);
  });

  it("restores the saved value with Escape without saving", async () => {
    const user = userEvent.setup();
    const calls = stubApi([elira]);
    renderAt(`/campaigns/${campaignId}/npcs/${elira.id}`);

    const name = await screen.findByLabelText("Nombre");
    await waitFor(() => expect(name).toHaveValue("Elira"));
    await user.type(name, " la Roja{Escape}");
    expect(name).toHaveValue("Elira");
    await user.tab();

    expect(calls.some((c) => c.method === "PATCH")).toBe(false);
  });

  it("saves the latest value when the field is edited again during a save", async () => {
    const user = userEvent.setup();
    let release: () => void = () => undefined;
    const gate = new Promise<void>((resolve) => (release = resolve));
    let patches = 0;
    const calls = stubApi([elira], async (request) => {
      if (request.method === "PATCH") {
        patches += 1;
        const body = await request.clone().json();
        if (patches === 1) await gate;
        return Response.json({ ...elira, motivations: body.motivations });
      }
    });
    renderAt(`/campaigns/${campaignId}/npcs/${elira.id}`);

    const motivations = await screen.findByLabelText("Motivaciones");
    await user.type(motivations, "Uno");
    await user.tab();
    await waitFor(() => expect(patches).toBe(1));
    await user.type(motivations, " dos");
    await user.tab();
    release();

    await waitFor(() =>
      expect(calls.filter((c) => c.method === "PATCH").map((c) => c.body)).toEqual([
        { motivations: "Uno" },
        { motivations: "Uno dos" },
      ]),
    );
    await waitFor(() => expect(motivations).toHaveValue("Uno dos"));
  });

  it("suggests used roles while typing and accepts a new one", async () => {
    const user = userEvent.setup();
    const calls = stubApi([{ ...elira, roles: [] }], (request) => {
      if (request.method === "PATCH") return Response.json({ ...elira, roles: ["cartógrafa"] });
    });
    renderAt(`/campaigns/${campaignId}/npcs/${elira.id}`);

    const roles = await screen.findByLabelText("Roles");
    await user.type(roles, "mer");
    // jsdom has no layout, so Mantine's dropdown counts as hidden; the e2e spec checks it visibly.
    expect(
      await screen.findByRole("option", { name: "mercader", hidden: true }),
    ).toBeInTheDocument();
    await waitFor(() =>
      expect(calls.some((c) => c.path.includes("npc-roles") && c.path.includes("prefix=mer"))).toBe(
        true,
      ),
    );

    await user.clear(roles);
    await user.type(roles, "cartógrafa{Enter}");
    await waitFor(() =>
      expect(calls.find((c) => c.method === "PATCH")?.body).toEqual({ roles: ["cartógrafa"] }),
    );
  });

  it("warns of a repeated name, offers to open each match and then asks for a disambiguator", async () => {
    const user = userEvent.setup();
    let posts = 0;
    const calls = stubApi([elira, eliraPuerto], (request) => {
      if (request.method === "POST" && request.url.endsWith("/npcs")) {
        posts += 1;
        return posts === 1
          ? duplicate([
              { id: elira.id, name: "Elira" },
              { id: eliraPuerto.id, name: "Elira", disambiguator: "del puerto" },
            ])
          : Response.json(
              {
                id: "0190a000-0000-7000-8000-0000000000a3",
                name: "Elira",
                disambiguator: "la herrera",
                roles: [],
              },
              { status: 201 },
            );
      }
    });
    renderAt(`/campaigns/${campaignId}/npcs`);

    await user.click(await screen.findByRole("button", { name: "Nuevo PNJ" }));
    await user.type(await screen.findByLabelText("Nombre"), "Elira");
    await user.click(screen.getByRole("button", { name: "Crear" }));

    const matches = await screen.findByTestId("duplicate-matches");
    expect(within(matches).getByText("Elira")).toBeInTheDocument();
    expect(within(matches).getByText("Elira (del puerto)")).toBeInTheDocument();
    expect(within(matches).getAllByRole("button", { name: /^Abrir/ })).toHaveLength(2);
    expect(screen.getByRole("button", { name: "Continuar con este distintivo" })).toBeDisabled();

    await user.type(screen.getByLabelText("Distintivo del nuevo PNJ"), "la herrera");
    await user.click(screen.getByRole("button", { name: "Continuar con este distintivo" }));

    await waitFor(() => expect(posts).toBe(2));
    expect(calls.filter((c) => c.method === "POST")[1]?.body).toEqual({
      name: "Elira",
      disambiguator: "la herrera",
    });
  });

  it("opens an existing match from the duplicate dialog", async () => {
    const user = userEvent.setup();
    stubApi([elira], (request) => {
      if (request.method === "POST") return duplicate([{ id: elira.id, name: "Elira" }]);
    });
    const { router } = renderAt(`/campaigns/${campaignId}/npcs`);

    await user.click(await screen.findByRole("button", { name: "Nuevo PNJ" }));
    await user.type(await screen.findByLabelText("Nombre"), "elira");
    await user.click(screen.getByRole("button", { name: "Crear" }));
    await user.click(await screen.findByRole("button", { name: "Abrir Elira" }));

    await waitFor(() =>
      expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/npcs/${elira.id}`),
    );
    await waitFor(() => expect(screen.queryByTestId("duplicate-matches")).not.toBeInTheDocument());
  });

  it("keeps the typed value and shows the error next to it when a save is rejected", async () => {
    const user = userEvent.setup();
    stubApi([elira], (request) => {
      if (request.method === "PATCH")
        return Response.json(
          {
            type: "urn:suite-rol-5e:problem:validation-failed",
            title: "v",
            status: 400,
            errors: [{ field: "name", code: "required" }],
          },
          { status: 400, headers: { "content-type": "application/problem+json" } },
        );
    });
    renderAt(`/campaigns/${campaignId}/npcs/${elira.id}`);

    const name = await screen.findByLabelText("Nombre");
    await waitFor(() => expect(name).toHaveValue("Elira"));
    await user.clear(name);
    await user.tab();

    expect(await screen.findByText("Este campo es obligatorio.")).toBeInTheDocument();
    expect(name).toHaveValue("");
    expect(screen.queryByText("Guardado")).not.toBeInTheDocument();

    await user.type(name, "{Escape}");
    expect(name).toHaveValue("Elira");
    expect(screen.queryByText("Este campo es obligatorio.")).not.toBeInTheDocument();
  });

  it("keeps the typed value when the network fails", async () => {
    const user = userEvent.setup();
    stubApi([elira], (request) => {
      if (request.method === "PATCH") throw new TypeError("Failed to fetch");
      return undefined;
    });
    renderAt(`/campaigns/${campaignId}/npcs/${elira.id}`);

    const motivations = await screen.findByLabelText("Motivaciones");
    await user.type(motivations, "Vende mapas");
    await user.tab();

    expect(await screen.findByRole("alert")).toBeInTheDocument();
    expect(motivations).toHaveValue("Vende mapas");
  });

  describe("renaming into a repeated name", () => {
    const matches = [{ id: eliraPuerto.id, name: "Elira", disambiguator: "del puerto" }];
    const other = { id: "0190a000-0000-7000-8000-0000000000a9", name: "Borin", roles: [] };

    it("restores the saved name when the dialog is cancelled", async () => {
      const user = userEvent.setup();
      stubApi([other, eliraPuerto], (request) => {
        if (request.method === "PATCH") return duplicate(matches);
      });
      renderAt(`/campaigns/${campaignId}/npcs/${other.id}`);

      const name = await screen.findByLabelText("Nombre");
      await waitFor(() => expect(name).toHaveValue("Borin"));
      await user.clear(name);
      await user.type(name, "elira");
      await user.tab();

      expect(await screen.findByTestId("duplicate-matches")).toBeInTheDocument();
      await user.click(screen.getByRole("button", { name: "Cancelar" }));
      await waitFor(() =>
        expect(screen.queryByTestId("duplicate-matches")).not.toBeInTheDocument(),
      );
      expect(screen.getByLabelText("Nombre")).toHaveValue("Borin");
    });

    it("saves name and disambiguator when the dialog is confirmed", async () => {
      const user = userEvent.setup();
      let patches = 0;
      const calls = stubApi([other, eliraPuerto], (request) => {
        if (request.method === "PATCH") {
          patches += 1;
          return patches === 1
            ? duplicate(matches)
            : Response.json({ ...other, name: "elira", disambiguator: "la herrera" });
        }
      });
      renderAt(`/campaigns/${campaignId}/npcs/${other.id}`);

      const name = await screen.findByLabelText("Nombre");
      await waitFor(() => expect(name).toHaveValue("Borin"));
      await user.clear(name);
      await user.type(name, "elira");
      await user.tab();
      await user.type(await screen.findByLabelText("Distintivo del nuevo PNJ"), "la herrera");
      await user.click(screen.getByRole("button", { name: "Continuar con este distintivo" }));

      await waitFor(() => expect(patches).toBe(2));
      expect(calls.filter((c) => c.method === "PATCH")[1]?.body).toEqual({
        name: "elira",
        disambiguator: "la herrera",
      });
      expect(await screen.findByText("Guardado")).toBeInTheDocument();
      await waitFor(() => expect(screen.getByLabelText("Distintivo")).toHaveValue("la herrera"));
      expect(screen.getByLabelText("Nombre")).toHaveValue("elira");
    });
  });

  describe("dimensions", () => {
    const withDimensions = {
      ...elira,
      partyStance: "ALLY",
      narrativeStatus: "WOUNDED",
    };

    it("shows the stance and status badges only for the values that are set", async () => {
      stubApi([withDimensions, eliraPuerto]);
      renderAt(`/campaigns/${campaignId}/npcs`);
      const items = within(await screen.findByTestId("npc-list")).getAllByRole("listitem");
      expect(items[0]).toHaveTextContent("Aliado");
      expect(items[0]).toHaveTextContent("Herido");
      expect(items[1]).not.toHaveTextContent(/Aliado|Herido|Vivo|Muerto/);
    });

    it("combines two filters sent to the API and restarts them when the section is left", async () => {
      const calls = stubApi([elira]);
      const user = userEvent.setup();
      const { router } = renderAt(`/campaigns/${campaignId}/npcs`);
      await screen.findByTestId("npc-list");

      await user.selectOptions(screen.getByLabelText("Relación con la party"), "ALLY");
      await user.selectOptions(screen.getByLabelText("Estado"), "NONE");
      await waitFor(() =>
        expect(
          calls.some(
            (call) =>
              call.path === `${base}/npcs?partyStance=ALLY&narrativeStatus=NONE` ||
              call.path === `${base}/npcs?narrativeStatus=NONE&partyStance=ALLY`,
          ),
        ).toBe(true),
      );

      await router.navigate({
        to: "/campaigns/$campaignId/locations/{-$locationId}",
        params: { campaignId },
      });
      await router.navigate({
        to: "/campaigns/$campaignId/npcs/{-$npcId}",
        params: { campaignId },
      });
      expect(await screen.findByLabelText("Relación con la party")).toHaveValue("");
      expect(screen.getByLabelText("Estado")).toHaveValue("");
    });

    it("saves the stance chosen on the sheet and null to leave it unset", async () => {
      const calls = stubApi([withDimensions]);
      const user = userEvent.setup();
      renderAt(`/campaigns/${campaignId}/npcs/${elira.id}`);
      const sheet = within(await screen.findByRole("region", { name: "Ficha de Elira" }));
      const stance = sheet.getByLabelText("Relación con la party");
      await waitFor(() => expect(stance).toHaveValue("ALLY"));
      await user.selectOptions(stance, "");
      await waitFor(() =>
        expect(calls.find((call) => call.method === "PATCH")?.body).toEqual({ partyStance: null }),
      );
    });
  });
});

describe("NpcsPage role filter (spec 017 FR-020, FR-023)", () => {
  afterEach(() => vi.restoreAllMocks());

  const roleValues = (request: Request) => {
    const url = new URL(request.url);
    if (url.pathname === `${base}/classification-values`)
      return Response.json({ kind: "ROLE", values: [{ value: "mercader", count: 1 }] });
    return undefined;
  };

  it("combines the role with the other filters and offers 'Quitar filtros' when nothing passes", async () => {
    Element.prototype.scrollIntoView = () => undefined;
    const user = userEvent.setup();
    const calls = stubApi([], roleValues);
    renderAt(`/campaigns/${campaignId}/npcs`);

    await user.selectOptions(await screen.findByLabelText("Relación con la party"), "ENEMY");
    screen.getByRole("combobox", { name: "Rol" }).focus();
    await user.keyboard("{ArrowDown}{Enter}");

    expect(await screen.findByText("Nada con ese filtro.")).toBeInTheDocument();
    const last = calls.filter((call) => call.path.startsWith(`${base}/npcs?`)).at(-1);
    expect(last?.path).toContain("partyStance=ENEMY");
    expect(last?.path).toContain("value=mercader");

    await user.click(screen.getByRole("button", { name: "Quitar filtros" }));
    expect(screen.getByLabelText("Relación con la party")).toHaveValue("");
    expect(screen.queryByText("Nada con ese filtro.")).not.toBeInTheDocument();
  });
});
