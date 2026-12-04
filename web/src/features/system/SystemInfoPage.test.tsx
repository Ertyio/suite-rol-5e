// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import es from "../../i18n/es.json";

function renderHome() {
  const router = createAppRouter(createMemoryHistory({ initialEntries: ["/"] }));
  render(<AppProviders router={router} />);
}

// The home page also lists the campaigns: those requests get an empty list.
function stubFetch(response: Response | Error) {
  const fetchMock = vi.fn<(request: Request) => Promise<Response>>((request) => {
    if (new URL(request.url).pathname === "/api/campaigns")
      return Promise.resolve(Response.json([]));
    return response instanceof Error ? Promise.reject(response) : Promise.resolve(response);
  });
  vi.stubGlobal("fetch", fetchMock);
  return fetchMock;
}

describe("SystemInfoPage", () => {
  afterEach(() => vi.restoreAllMocks());

  it("shows the name and version returned by GET /api/system/info", async () => {
    const fetchMock = stubFetch(Response.json({ name: "Suite rol 5e", version: "0.1.0" }));

    renderHome();

    expect(await screen.findByTestId("system-name")).toHaveTextContent("Suite rol 5e");
    expect(screen.getByTestId("system-version")).toHaveTextContent("0.1.0");
    expect(screen.getByText(es.system.name)).toBeInTheDocument();
    expect(screen.getByText(es.system.version)).toBeInTheDocument();
    const request = fetchMock.mock.calls
      .map(([call]) => call)
      .find((call) => new URL(call.url).pathname === "/api/system/info");
    if (!request) throw new Error("fetch was not called");
    expect(request.method).toBe("GET");
    expect(new URL(request.url).pathname).toBe("/api/system/info");
  });

  it("shows the loading text from the catalog while waiting", async () => {
    vi.stubGlobal("fetch", () => new Promise(() => undefined));

    renderHome();

    expect(await screen.findByText(es.system.loading)).toBeInTheDocument();
  });

  it("shows the error text from the catalog when the request fails", async () => {
    stubFetch(Response.json({ type: "about:blank", title: "Boom", status: 500 }, { status: 500 }));

    renderHome();

    expect(await screen.findByText(es.system.error)).toBeInTheDocument();
  });
});
