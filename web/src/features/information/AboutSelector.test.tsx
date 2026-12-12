// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeAll, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import { stubEditorLayout } from "../../components/richTextTestUtils";

// Spec 014 FR-013: "Vincular a…" offers PCs, NPCs, locations, organizations, classes or trades and concepts.

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const item = {
  id: "0190a000-0000-7000-8000-0000000000e1",
  title: "Nadie recuerda el origen",
  text: "Nadie recuerda el origen",
  displayName: "Nadie recuerda el origen",
  draft: false,
  rumor: false,
  about: [],
  updatedAt: "2026-01-01T00:00:00Z",
};
const concept = "0190a000-0000-7000-8000-0000000000f6";

function stubApi() {
  const calls: { method: string; path: string }[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    calls.push({ method: request.method, path: url.pathname });
    const lists: Record<string, unknown> = {
      [`${base}/npcs`]: [{ id: "n1", name: "Mara Lengua" }],
      [`${base}/player-characters`]: [{ id: "p1", name: "Lenguaraz", active: true }],
      [`${base}/locations`]: [{ id: "l1", name: "Muelle de la Lengua", children: [] }],
      [`${base}/organizations`]: [{ id: "o1", name: "Gremio de la Lengua" }],
      [`${base}/character-classes`]: [{ id: "k1", name: "Lengüista" }],
      [`${base}/concepts`]: [{ id: concept, name: "Lengua de las Mareas", types: [] }],
      [`${base}/items`]: [{ id: "i1", name: "Lengua de Plata", types: [] }],
      [`${base}/information`]: [item],
    };
    if (url.pathname === base)
      return Response.json({ id: campaignId, name: "x", createdAt: "x", lastUsedAt: "x" });
    if (url.pathname in lists) return Response.json(lists[url.pathname]);
    if (url.pathname === `${base}/information/${item.id}`) return Response.json(item);
    if (request.method === "PUT" && url.pathname.includes("/about/"))
      return new Response(null, { status: 204 });
    return Response.json([]);
  });
  return calls;
}

describe("The information sheet's Vincular a… selector", () => {
  beforeAll(stubEditorLayout);
  afterEach(() => vi.restoreAllMocks());

  it("offers one entity of each of the seven types, objects included, with its badge and links a concept", async () => {
    const calls = stubApi();
    const router = createAppRouter(
      createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/information/${item.id}`] }),
    );
    render(<AppProviders router={router} />);
    const user = userEvent.setup();

    await user.click(await screen.findByRole("button", { name: "Vincular a…" }));
    const select = await screen.findByRole("combobox", { name: "Entidad a la que vincular" });
    await user.type(select, "leng");
    // The page behind has a filter selector too: the sheet's one is the last list.
    const listbox = (await screen.findAllByRole("listbox", { hidden: true })).at(-1)!;
    await waitFor(() =>
      expect(within(listbox).getAllByRole("option", { hidden: true })).toHaveLength(7),
    );
    const rows = within(listbox)
      .getAllByRole("option", { hidden: true })
      .map((option) => option.textContent);
    expect(rows).toEqual([
      "LenguarazPJ",
      "Mara LenguaPNJ",
      "Muelle de la LenguaUbicación",
      "Gremio de la LenguaOrganización",
      "LengüistaClase u oficio",
      "Lengua de las MareasConcepto",
      "Lengua de PlataObjeto",
    ]);

    await user.click(
      within(listbox).getByRole("option", { name: /Lengua de las Mareas/, hidden: true }),
    );
    await waitFor(() =>
      expect(calls).toContainEqual({
        method: "PUT",
        path: `${base}/information/${item.id}/about/${concept}`,
      }),
    );
  });
});
