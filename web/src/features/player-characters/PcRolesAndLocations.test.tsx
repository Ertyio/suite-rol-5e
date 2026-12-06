// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const pcId = "0190a000-0000-7000-8000-0000000000c1";
const bardoId = "0190a000-0000-7000-8000-0000000000d1";
const picaroId = "0190a000-0000-7000-8000-0000000000d2";
const puertoId = "0190a000-0000-7000-8000-0000000000b1";
const base = `/api/campaigns/${campaignId}`;

interface Call {
  method: string;
  path: string;
  body?: unknown;
}

function stubApi() {
  const calls: Call[] = [];
  let classes = [{ id: bardoId, name: "Bardo" }];
  let mine: { id: string; name: string }[] = [];
  let roles: string[] = ["mercenario"];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    const text = request.method === "GET" ? "" : await request.text();
    calls.push({
      method: request.method,
      path: url.pathname,
      body: text ? JSON.parse(text) : undefined,
    });
    const pc = { id: pcId, name: "Borin", active: true, roles };
    if (url.pathname === base)
      return Response.json({
        id: campaignId,
        name: "x",
        createdAt: "x",
        lastUsedAt: "x",
        contents: {},
      });
    if (url.pathname === `${base}/player-characters`)
      return Response.json([{ id: pcId, name: "Borin", active: true }]);
    if (url.pathname === `${base}/player-characters/${pcId}` && request.method === "GET")
      return Response.json(pc);
    if (url.pathname === `${base}/player-characters/${pcId}` && request.method === "PATCH") {
      roles = (JSON.parse(text) as { roles: string[] }).roles;
      return Response.json({ ...pc, roles });
    }
    if (url.pathname === `${base}/player-characters/roles`) return Response.json(["mercenario"]);
    if (url.pathname === `${base}/character-classes` && request.method === "GET")
      return Response.json(classes);
    if (url.pathname === `${base}/character-classes` && request.method === "POST") {
      classes = [...classes, { id: picaroId, name: "Pícaro" }];
      return Response.json(
        { id: picaroId, name: "Pícaro", createdAt: "x", updatedAt: "x" },
        { status: 201 },
      );
    }
    if (url.pathname === `${base}/player-characters/${pcId}/classes`) return Response.json(mine);
    const classId = url.pathname.match(/\/classes\/([^/]+)$/)?.[1];
    if (classId && request.method === "PUT") {
      mine = [...mine, classes.find((c) => c.id === classId)!];
      return new Response(null, { status: 204 });
    }
    if (classId && request.method === "DELETE") {
      mine = mine.filter((c) => c.id !== classId);
      return new Response(null, { status: 204 });
    }
    if (url.pathname === `${base}/player-characters/${pcId}/common-knowledge`)
      return Response.json({ copies: [], sources: [] });
    if (url.pathname === `${base}/player-characters/${pcId}/frequented-locations`)
      return Response.json([
        {
          location: { id: puertoId, name: "Puerto Gris" },
          path: [{ id: puertoId, name: "Puerto Gris" }],
        },
      ]);
    if (url.pathname === `${base}/locations`)
      return Response.json([{ id: puertoId, name: "Puerto Gris", children: [] }]);
    return Response.json([]);
  });
  return calls;
}

function openSheet() {
  const router = createAppRouter(
    createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/player-characters/${pcId}`] }),
  );
  render(<AppProviders router={router} />);
  return router;
}

describe("PC roles with classes and known locations", () => {
  // jsdom has no scrollIntoView, which the combobox calls when moving with the arrows.
  beforeAll(() => {
    Element.prototype.scrollIntoView = () => undefined;
  });
  afterEach(() => vi.unstubAllGlobals());

  it("creates a class from the roles field, shows its chip before the free roles and opens its sheet", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    const router = openSheet();

    await user.click(await screen.findByRole("tab", { name: "Ficha" }));
    const field = await screen.findByRole("textbox", { name: "Roles" });
    expect(screen.getByText("mercenario", { selector: ".mantine-Pill-label" })).toBeInTheDocument();
    await user.type(field, "Pícaro");
    await user.click(
      await screen.findByRole("option", { name: "Crear clase u oficio «Pícaro»", hidden: true }),
    );

    await waitFor(() =>
      expect(
        calls.some((call) => call.method === "PUT" && call.path.endsWith(`/classes/${picaroId}`)),
      ).toBe(true),
    );
    const chip = await screen.findByTestId("class-chip");
    expect(chip).toHaveTextContent("Clase u oficio");
    const free = screen.getByText("mercenario", { selector: ".mantine-Pill-label" });
    // The class chip comes before the free role in the document.
    expect(chip.compareDocumentPosition(free) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();

    await user.click(within(chip).getByRole("link", { name: "Abrir la ficha de Pícaro" }));
    await waitFor(() =>
      expect(router.state.location.pathname).toBe(
        `/campaigns/${campaignId}/character-classes/${picaroId}`,
      ),
    );
  });

  it("links an existing class chosen with the keyboard and unlinks it without touching the free roles", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    openSheet();

    await user.click(await screen.findByRole("tab", { name: "Ficha" }));
    const field = await screen.findByRole("textbox", { name: "Roles" });
    await user.type(field, "bar");
    expect(await screen.findByRole("option", { name: /Bardo/, hidden: true })).toBeInTheDocument();
    await user.keyboard("{ArrowDown}{Enter}");
    await waitFor(() =>
      expect(
        calls.some((call) => call.method === "PUT" && call.path.endsWith(`/classes/${bardoId}`)),
      ).toBe(true),
    );

    await user.click(await screen.findByRole("button", { name: "Quitar la clase u oficio Bardo" }));
    await waitFor(() =>
      expect(
        calls.some((call) => call.method === "DELETE" && call.path.endsWith(`/classes/${bardoId}`)),
      ).toBe(true),
    );
    expect(calls.some((call) => call.method === "PATCH")).toBe(false);
  });

  it("lists the known locations in a tab with its count, and adds one with the selector", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    openSheet();

    const tab = await screen.findByRole("tab", { name: "Ubicaciones conocidas (1)" });
    await user.click(tab);
    const list = await screen.findByTestId("pc-locations");
    expect(within(list).getByRole("link", { name: "Puerto Gris" })).toHaveAttribute(
      "href",
      `/campaigns/${campaignId}/locations/${puertoId}`,
    );

    await user.click(screen.getByRole("button", { name: "Quitar Puerto Gris" }));
    await waitFor(() =>
      expect(
        calls.some(
          (call) =>
            call.method === "DELETE" &&
            call.path === `${base}/player-characters/${pcId}/frequented-locations/${puertoId}`,
        ),
      ).toBe(true),
    );
  });
});
