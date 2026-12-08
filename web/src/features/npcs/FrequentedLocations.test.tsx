// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const npcId = "0190a000-0000-7000-8000-0000000000a1";
const puertoId = "0190a000-0000-7000-8000-0000000000b2";
const sirenaId = "0190a000-0000-7000-8000-0000000000b3";
const base = `/api/campaigns/${campaignId}`;

const tree = [
  {
    id: puertoId,
    name: "Puerto Gris",
    children: [{ id: sirenaId, name: "La Sirena Varada", children: [] }],
  },
  { id: "0190a000-0000-7000-8000-0000000000b4", name: "Bahía, del Faro", children: [] },
];

function stubApi() {
  const calls: { method: string; path: string }[] = [];
  let frequented = [
    {
      location: { id: sirenaId, name: "La Sirena Varada" },
      path: [
        { id: puertoId, name: "Puerto Gris" },
        { id: sirenaId, name: "La Sirena Varada" },
      ],
    },
  ];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    calls.push({ method: request.method, path: url.pathname });
    if (url.pathname === `${base}/npcs/${npcId}` && request.method === "GET")
      return Response.json({ id: npcId, name: "Elira", roles: [] });
    if (url.pathname === `${base}/npcs`) return Response.json([{ id: npcId, name: "Elira" }]);
    if (url.pathname === `${base}/npc-roles`) return Response.json([]);
    if (url.pathname === `${base}/locations`) return Response.json(tree);
    if (url.pathname === `${base}/npcs/${npcId}/frequented-locations`)
      return Response.json(frequented);
    const linkedId = url.pathname.match(/\/frequented-locations\/([^/]+)$/)?.[1];
    if (linkedId && request.method === "PUT") {
      frequented = [
        ...frequented,
        {
          location: { id: linkedId, name: "Bahía, del Faro" },
          path: [{ id: linkedId, name: "Bahía, del Faro" }],
        },
      ];
      return new Response(null, { status: 204 });
    }
    if (linkedId && request.method === "DELETE") {
      frequented = frequented.filter((entry) => entry.location.id !== linkedId);
      return new Response(null, { status: 204 });
    }
    if (url.pathname === base)
      return Response.json({
        id: campaignId,
        name: "x",
        createdAt: "x",
        lastUsedAt: "x",
        contents: { npcs: 1, locations: 3 },
      });
    return Response.json({ type: "about:blank", title: "x", status: 404 }, { status: 404 });
  });
  return calls;
}

function renderSheet() {
  const router = createAppRouter(
    createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/npcs/${npcId}`] }),
  );
  render(<AppProviders router={router} />);
}

describe("FrequentedLocations", () => {
  afterEach(() => vi.restoreAllMocks());

  it("lists each frequented location with its path and offers no comma-separated field", async () => {
    stubApi();
    renderSheet();

    const list = await screen.findByTestId("npc-locations");
    expect(within(list).getByText("Puerto Gris › La Sirena Varada")).toBeInTheDocument();
    expect(screen.queryByRole("combobox", { name: "Ubicación" })).not.toBeInTheDocument();
  });

  it("adds a location at once when it is chosen in the single searchable selector", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderSheet();

    await user.click(await screen.findByRole("button", { name: "Añadir ubicación" }));
    const selector = await screen.findByRole("combobox", { name: "Ubicación" });
    await user.type(selector, "Bahía");
    await user.click(await screen.findByRole("option", { name: "Bahía, del Faro", hidden: true }));

    await waitFor(() => expect(calls.some((c) => c.method === "PUT")).toBe(true));
    expect(calls.find((c) => c.method === "PUT")?.path).toBe(
      `${base}/npcs/${npcId}/frequented-locations/0190a000-0000-7000-8000-0000000000b4`,
    );
    expect(
      await within(await screen.findByTestId("npc-locations")).findByText("Bahía, del Faro"),
    ).toBeInTheDocument();
    expect(screen.queryByRole("combobox", { name: "Ubicación" })).not.toBeInTheDocument();
  });

  it("does not offer a location the NPC already frequents", async () => {
    const user = userEvent.setup();
    stubApi();
    renderSheet();

    await user.click(await screen.findByRole("button", { name: "Añadir ubicación" }));
    await user.click(await screen.findByRole("combobox", { name: "Ubicación" }));

    expect(
      await screen.findByRole("option", { name: "Puerto Gris", hidden: true }),
    ).toBeInTheDocument();
    expect(
      screen.queryByRole("option", { name: "Puerto Gris › La Sirena Varada", hidden: true }),
    ).not.toBeInTheDocument();
  });

  it("removes a frequented location", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderSheet();

    await user.click(await screen.findByLabelText("Quitar La Sirena Varada"));

    await waitFor(() => expect(calls.some((c) => c.method === "DELETE")).toBe(true));
    // An editable group without items is one line, with no empty-state text (spec 011 FR-004).
    await waitFor(() => expect(screen.queryByTestId("npc-locations")).not.toBeInTheDocument());
    expect(screen.queryByText("No frecuenta ninguna ubicación.")).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Añadir ubicación" })).toBeInTheDocument();
  });
});
