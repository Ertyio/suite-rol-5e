// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const bardo = { id: "0190a000-0000-7000-8000-0000000000d1", name: "Bardo" };
const picaro = { id: "0190a000-0000-7000-8000-0000000000d2", name: "Pícaro" };
const alquimista = { id: "0190a000-0000-7000-8000-0000000000d3", name: "Alquimista" };

interface Call {
  method: string;
  path: string;
  body?: unknown;
}

function stubApi(options: { duplicateOnCreate?: boolean } = {}) {
  const calls: Call[] = [];
  let classes = [bardo, picaro];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    const text = request.method === "GET" ? "" : await request.text();
    calls.push({
      method: request.method,
      path: url.pathname,
      body: text ? JSON.parse(text) : undefined,
    });
    if (url.pathname === base)
      return Response.json({
        id: campaignId,
        name: "x",
        createdAt: "x",
        lastUsedAt: "x",
        contents: {},
      });
    if (url.pathname === `${base}/character-classes` && request.method === "GET")
      return Response.json(classes);
    if (url.pathname === `${base}/character-classes` && request.method === "POST") {
      if (options.duplicateOnCreate)
        return Response.json(
          {
            type: "urn:suite-rol-5e:problem:duplicate-name",
            title: "Duplicate",
            status: 409,
            matches: [picaro],
          },
          { status: 409 },
        );
      classes = [alquimista, ...classes];
      return Response.json({ ...alquimista, createdAt: "x", updatedAt: "x" }, { status: 201 });
    }
    const id = url.pathname.match(/\/character-classes\/([^/]+)$/)?.[1];
    const entry = classes.find((candidate) => candidate.id === id);
    if (entry && request.method === "GET")
      return Response.json({ ...entry, createdAt: "x", updatedAt: "x" });
    if (entry && request.method === "PATCH") {
      const body = JSON.parse(text) as { name: string };
      classes = classes.map((c) => (c.id === entry.id ? { ...c, name: body.name } : c));
      return Response.json({ ...entry, name: body.name, createdAt: "x", updatedAt: "x" });
    }
    if (url.pathname === `${base}/character-classes/${picaro.id}/holders`)
      return Response.json([
        { id: "pc1", type: "PC", name: "Borin" },
        { id: "npc1", type: "NPC", name: "Elira", disambiguator: "del puerto" },
      ]);
    if (url.pathname.endsWith("/holders")) return Response.json([]);
    if (url.pathname.endsWith("/deletion-impact"))
      return Response.json({
        name: "Pícaro",
        links: {
          memberships: 0,
          attitudes: 0,
          frequents: 0,
          operatesIn: 0,
          about: 0,
          highlights: 0,
          roles: 2,
        },
        mentionedIn: 1,
        commonKnowledgeCopies: 0,
      });
    if (url.pathname.endsWith("/mentioned-in")) return Response.json([]);
    if (url.pathname === `${base}/information`)
      return Response.json(
        url.searchParams.get("entityId") === picaro.id
          ? [{ id: "i1", displayName: "Los pícaros no firman", draft: false, rumor: false }]
          : [],
      );
    return Response.json({ type: "about:blank", title: "x", status: 404 }, { status: 404 });
  });
  return calls;
}

function renderAt(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
  return { router };
}

describe("CharacterClassesPage", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("is in the navigation and lists the classes in the order of the API", async () => {
    stubApi();
    renderAt(`/campaigns/${campaignId}/npcs`);

    await userEvent.click(await screen.findByRole("link", { name: "Clases y oficios" }));

    const list = await screen.findByTestId("class-list");
    expect(
      within(list)
        .getAllByRole("link")
        .map((link) => link.textContent),
    ).toEqual(["Bardo", "Pícaro"]);
  });

  it("creates a class from the section and opens its sheet", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    const { router } = renderAt(`/campaigns/${campaignId}/character-classes`);

    await user.click(await screen.findByRole("button", { name: "Nueva clase u oficio" }));
    await user.type(await screen.findByRole("textbox", { name: "Nombre" }), "Alquimista");
    await user.click(screen.getByRole("button", { name: "Crear" }));

    expect(await screen.findByTestId("class-heading")).toHaveTextContent("Alquimista");
    expect(calls.find((call) => call.method === "POST")?.body).toEqual({ name: "Alquimista" });
    expect(router.state.location.pathname).toBe(
      `/campaigns/${campaignId}/character-classes/${alquimista.id}`,
    );
  });

  it("offers to open the existing class when the name is repeated", async () => {
    const user = userEvent.setup();
    stubApi({ duplicateOnCreate: true });
    const { router } = renderAt(`/campaigns/${campaignId}/character-classes`);

    await user.click(await screen.findByRole("button", { name: "Nueva clase u oficio" }));
    await user.type(await screen.findByRole("textbox", { name: "Nombre" }), "picaro");
    await user.click(screen.getByRole("button", { name: "Crear" }));

    expect(
      await screen.findByText("Ya existe una clase u oficio con ese nombre"),
    ).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Abrir Pícaro" }));
    await waitFor(() =>
      expect(router.state.location.pathname).toBe(
        `/campaigns/${campaignId}/character-classes/${picaro.id}`,
      ),
    );
  });

  it("shows the information about the class with the way to link more (spec 014 FR-013)", async () => {
    stubApi();
    renderAt(`/campaigns/${campaignId}/character-classes/${picaro.id}`);

    const group = await screen.findByRole("region", { name: "Información" });
    expect(await within(group).findByRole("link", { name: "Los pícaros no firman" })).toBeVisible();
    expect(
      within(group).getByRole("button", { name: "Vincular información existente" }),
    ).toBeVisible();
  });

  it("shows who has the class, saves the name on blur and counts roles when deleting", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt(`/campaigns/${campaignId}/character-classes/${picaro.id}`);

    const holders = await screen.findByTestId("class-holders");
    expect(within(holders).getByRole("link", { name: "Borin" })).toHaveAttribute(
      "href",
      `/campaigns/${campaignId}/player-characters/pc1`,
    );
    expect(within(holders).getByRole("link", { name: "Elira (del puerto)" })).toHaveAttribute(
      "href",
      `/campaigns/${campaignId}/npcs/npc1`,
    );

    const name = await screen.findByRole("textbox", { name: "Nombre" });
    await user.clear(name);
    await user.type(name, "Ladrón");
    await user.tab();
    await waitFor(() =>
      expect(calls.find((call) => call.method === "PATCH")?.body).toEqual({ name: "Ladrón" }),
    );
    expect(await screen.findByTestId("class-heading")).toHaveTextContent("Ladrón");

    await user.click(screen.getByRole("button", { name: "Menú de la ficha" }));
    // `hidden: true`: in jsdom Mantine may mark the open menu as detached (see InformationPage.test.tsx).
    await user.click(await screen.findByRole("menuitem", { name: "Eliminar", hidden: true }));
    const summary = await screen.findByTestId("deletion-summary");
    expect(summary).toHaveTextContent("2 personajes la tienen en sus roles");
    expect(summary).toHaveTextContent("mencionada en 1 texto");
  });
});
