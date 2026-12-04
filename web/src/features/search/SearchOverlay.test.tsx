// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, within } from "@testing-library/react";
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
  contents: { npcs: 1, locations: 1 },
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

function stub() {
  const queries: string[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    if (url.pathname === `/api/campaigns/${campaignId}`) return Response.json(campaign);
    if (url.pathname === `/api/campaigns/${campaignId}/search`) {
      queries.push(url.searchParams.get("q") ?? "");
      return Response.json({ results });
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
    await vi.waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());

    await user.click(screen.getByTestId("search-box"));
    expect(await screen.findByRole("dialog")).toBeInTheDocument();
  });

  it("shows type, name with disambiguator, field and highlighted fragment", async () => {
    const queries = stub();
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox"), "puerto");

    const options = await screen.findAllByRole("option");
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
    await user.type(await screen.findByRole("combobox"), "puerto");
    await screen.findAllByRole("option");

    await user.keyboard("{ArrowDown}{Enter}");

    await vi.waitFor(() =>
      expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/npcs/${elira}`),
    );
    await vi.waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
  });

  it("opens a location result by clicking it", async () => {
    stub();
    const user = userEvent.setup();
    const { router } = renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox"), "puerto");
    await user.click((await screen.findAllByRole("option"))[0]!);

    await vi.waitFor(() =>
      expect(router.state.location.pathname).toBe(`/campaigns/${campaignId}/locations/${puerto}`),
    );
  });

  it("does not search an empty text", async () => {
    const queries = stub();
    const user = userEvent.setup();
    renderAt(`/campaigns/${campaignId}/npcs`);
    await screen.findByTestId("campaign-name");
    await user.keyboard("{Control>}k{/Control}");
    await user.type(await screen.findByRole("combobox"), "   ");
    await new Promise((resolve) => setTimeout(resolve, 300));
    expect(queries).toEqual([]);
    expect(screen.queryByRole("option")).not.toBeInTheDocument();
  });
});
