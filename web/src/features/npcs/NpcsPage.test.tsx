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

type Handler = (request: Request) => Response | Promise<Response> | undefined;

function stubApi(
  npcs: { id: string; name: string; disambiguator?: string; roles: string[] }[],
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
        contents: { npcs: npcs.length, locations: 0 },
      });
    if (url.pathname === `${base}/npcs` && request.method === "GET")
      return Response.json(
        npcs.map((npc) => ({ id: npc.id, name: npc.name, disambiguator: npc.disambiguator })),
      );
    if (url.pathname === `${base}/npc-roles`) return Response.json(["mercader"]);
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

  it("sends only the changed fields when the sheet is saved, and null to clear", async () => {
    const user = userEvent.setup();
    const full = { ...elira, description: "Mercader del puerto", roles: ["mercader"] };
    const calls = stubApi([full], (request) => {
      if (request.method === "PATCH")
        return Response.json({ ...full, description: undefined, motivations: "Pagar la deuda" });
    });
    renderAt(`/campaigns/${campaignId}/npcs/${full.id}`);

    const description = await screen.findByLabelText("Descripción");
    await waitFor(() => expect(description).toHaveValue("Mercader del puerto"));
    await user.clear(description);
    await user.type(screen.getByLabelText("Motivaciones"), "Pagar la deuda");
    await user.click(screen.getByRole("button", { name: "Guardar" }));

    await waitFor(() => expect(calls.some((c) => c.method === "PATCH")).toBe(true));
    expect(calls.find((c) => c.method === "PATCH")?.body).toEqual({
      description: null,
      motivations: "Pagar la deuda",
    });
    expect(await screen.findByText("Cambios guardados.")).toBeInTheDocument();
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
    await user.click(screen.getByRole("button", { name: "Guardar" }));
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

  it("shows field errors from a rejected save", async () => {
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
    await user.click(screen.getByRole("button", { name: "Guardar" }));

    expect(await screen.findByText("Este campo es obligatorio.")).toBeInTheDocument();
  });
});
