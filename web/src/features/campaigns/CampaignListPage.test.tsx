// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import es from "../../i18n/es.json";

const costa = {
  id: "0190a000-0000-7000-8000-000000000001",
  name: "La Costa Rota",
  description: "Piratas, mareas y deudas",
  createdAt: "2026-01-01T00:00:00Z",
  lastUsedAt: "2026-01-02T00:00:00Z",
};
const tumbas = {
  ...costa,
  id: "0190a000-0000-7000-8000-000000000002",
  name: "Tumbas de Sal",
  description: null,
};

type Handler = (request: Request) => Response | Promise<Response> | undefined;

/** Stubs fetch: `extra` answers first, then the system info and a mutable campaign list. */
function stubApi(campaigns: unknown[], extra: Handler = () => undefined) {
  const calls: Request[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    calls.push(request.clone());
    const custom = await extra(request);
    if (custom) return custom;
    const { pathname } = new URL(request.url);
    if (pathname === "/api/system/info")
      return Response.json({ name: "Suite rol 5e", version: "1.2.3" });
    if (pathname === "/api/campaigns" && request.method === "GET") return Response.json(campaigns);
    return Response.json({ type: "about:blank", title: "x", status: 500 }, { status: 500 });
  });
  return calls;
}

function problem(slug: string, status: number, extra: object = {}) {
  return Response.json(
    { type: `urn:suite-rol-5e:problem:${slug}`, title: slug, status, ...extra },
    { status, headers: { "content-type": "application/problem+json" } },
  );
}

function renderAt(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
  return { router };
}

describe("CampaignListPage", () => {
  afterEach(() => vi.restoreAllMocks());

  it("lists the campaigns and keeps the system name and version in the footer", async () => {
    stubApi([costa, tumbas]);

    renderAt("/");

    expect(await screen.findByRole("heading", { name: costa.name })).toBeInTheDocument();
    expect(screen.getByText(costa.description)).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: tumbas.name })).toBeInTheDocument();
    expect(await screen.findByTestId("system-name")).toHaveTextContent("Suite rol 5e");
    expect(screen.getByTestId("system-version")).toHaveTextContent("1.2.3");
  });

  it("shows the empty text when there are no campaigns", async () => {
    stubApi([]);

    renderAt("/");

    expect(await screen.findByText(es.campaigns.empty)).toBeInTheDocument();
  });

  it("creates a campaign with the typed name and description", async () => {
    const user = userEvent.setup();
    const calls = stubApi([], (request) =>
      request.method === "POST" && new URL(request.url).pathname === "/api/campaigns"
        ? Response.json(costa, { status: 201 })
        : undefined,
    );
    renderAt("/");

    await user.click(await screen.findByRole("button", { name: es.campaigns.create }));
    await user.type(await screen.findByLabelText(es.campaigns.form.name), "La Costa Rota");
    await user.type(screen.getByLabelText(es.campaigns.form.description), "Piratas");
    await user.click(screen.getByRole("button", { name: es.campaigns.form.save }));

    await waitFor(() => expect(calls.some((c) => c.method === "POST")).toBe(true));
    const post = calls.find((c) => c.method === "POST");
    expect(await post?.json()).toEqual({ name: "La Costa Rota", description: "Piratas" });
    await waitFor(() => expect(screen.queryByLabelText(es.campaigns.form.name)).toBeNull());
  });

  it("shows the field error codes of a validation problem next to the field", async () => {
    const user = userEvent.setup();
    stubApi([], (request) =>
      request.method === "POST"
        ? problem("validation-failed", 400, { errors: [{ field: "name", code: "required" }] })
        : undefined,
    );
    renderAt("/");

    await user.click(await screen.findByRole("button", { name: es.campaigns.create }));
    await user.click(await screen.findByRole("button", { name: es.campaigns.form.save }));

    expect(await screen.findByText(es.fieldErrors.required)).toBeInTheDocument();
  });

  it("shows campaign-name-taken on the name field", async () => {
    const user = userEvent.setup();
    stubApi([], (request) =>
      request.method === "POST" ? problem("campaign-name-taken", 409) : undefined,
    );
    renderAt("/");

    await user.click(await screen.findByRole("button", { name: es.campaigns.create }));
    await user.type(await screen.findByLabelText(es.campaigns.form.name), "Dup");
    await user.click(screen.getByRole("button", { name: es.campaigns.form.save }));

    expect(await screen.findByText(es.problems["campaign-name-taken"])).toBeInTheDocument();
  });

  it("renames a campaign sending only the changed fields", async () => {
    const user = userEvent.setup();
    const calls = stubApi([costa], (request) =>
      request.method === "PATCH"
        ? Response.json({ ...costa, name: "La Costa Partida" })
        : undefined,
    );
    renderAt("/");

    await user.click(await screen.findByRole("button", { name: `Editar campaña ${costa.name}` }));
    const name = await screen.findByLabelText(es.campaigns.form.name);
    await user.clear(name);
    await user.type(name, "La Costa Partida");
    await user.click(screen.getByRole("button", { name: es.campaigns.form.save }));

    await waitFor(() => expect(calls.some((c) => c.method === "PATCH")).toBe(true));
    const patch = calls.find((c) => c.method === "PATCH");
    expect(new URL(patch?.url ?? "").pathname).toBe(`/api/campaigns/${costa.id}`);
    expect(await patch?.json()).toEqual({ name: "La Costa Partida" });
  });

  it("enables the delete button only with the exact name and shows the contents", async () => {
    const user = userEvent.setup();
    const calls = stubApi([costa], (request) => {
      const { pathname } = new URL(request.url);
      if (request.method === "GET" && pathname === `/api/campaigns/${costa.id}`) {
        return Response.json({
          ...costa,
          contents: {
            PC: 0,
            NPC: 2,
            LOCATION: 1,
            ORGANIZATION: 0,
            INFORMATION: 0,
            CHARACTER_CLASS: 3,
            WORLD_CONCEPT: 2,
            ITEM: 2,
          },
        });
      }
      if (request.method === "DELETE") return new Response(null, { status: 204 });
      return undefined;
    });
    renderAt("/");

    await user.click(await screen.findByRole("button", { name: `Eliminar campaña ${costa.name}` }));
    const dialog = await screen.findByRole("dialog");

    expect(
      await within(dialog).findByText(
        "Contiene 0 PJs, 2 PNJs, 1 ubicación, 0 organizaciones, 3 clases u oficios, 2 conceptos del mundo, 2 objetos y 0 informaciones.",
      ),
    ).toBeInTheDocument();
    const submit = within(dialog).getByRole("button", { name: es.campaigns.deleteDialog.submit });
    expect(submit).toBeDisabled();
    const input = within(dialog).getByLabelText(es.campaigns.deleteDialog.confirm);
    await user.type(input, "la costa rota");
    expect(submit).toBeDisabled();
    await user.clear(input);
    await user.type(input, "La Costa Rota");
    expect(submit).toBeEnabled();

    await user.click(submit);

    await waitFor(() => expect(calls.some((c) => c.method === "DELETE")).toBe(true));
    const del = calls.find((c) => c.method === "DELETE");
    expect(new URL(del?.url ?? "").searchParams.get("confirmName")).toBe("La Costa Rota");
  });

  it("counts one world concept and one object in the singular (spec 014 FR-007, spec 016 FR-007)", async () => {
    const user = userEvent.setup();
    stubApi([costa], (request) =>
      request.method === "GET" && new URL(request.url).pathname === `/api/campaigns/${costa.id}`
        ? Response.json({
            ...costa,
            contents: {
              PC: 1,
              NPC: 0,
              LOCATION: 0,
              ORGANIZATION: 0,
              INFORMATION: 1,
              CHARACTER_CLASS: 1,
              WORLD_CONCEPT: 1,
              ITEM: 1,
            },
          })
        : undefined,
    );
    renderAt("/");

    await user.click(await screen.findByRole("button", { name: `Eliminar campaña ${costa.name}` }));
    const dialog = await screen.findByRole("dialog");

    expect(
      await within(dialog).findByText(
        "Contiene 1 PJ, 0 PNJs, 0 ubicaciones, 0 organizaciones, 1 clase u oficio, 1 concepto del mundo, 1 objeto y 1 información.",
      ),
    ).toBeInTheDocument();
  });

  it("shows the newer-version problem when opening a campaign fails (F6)", async () => {
    const user = userEvent.setup();
    stubApi([costa], (request) =>
      request.method === "POST" && new URL(request.url).pathname.endsWith("/open")
        ? problem("campaign-newer-version", 409)
        : undefined,
    );
    renderAt("/");

    await user.click(await screen.findByRole("button", { name: `Abrir campaña ${costa.name}` }));

    // FR-006 fixes this exact text.
    expect(
      await screen.findByText(
        "Esta campaña se creó con una versión más nueva de la aplicación; actualízala para abrirla",
      ),
    ).toBeInTheDocument();
  });

  it("opens a campaign and lands in its shell on the NPCs section", async () => {
    const user = userEvent.setup();
    stubApi([costa], (request) => {
      const { pathname } = new URL(request.url);
      if (request.method === "POST" && pathname === `/api/campaigns/${costa.id}/open`) {
        return Response.json(costa);
      }
      if (request.method === "GET" && pathname === `/api/campaigns/${costa.id}`) {
        return Response.json({ ...costa, contents: { NPC: 0, LOCATION: 0 } });
      }
      return undefined;
    });
    const { router } = renderAt("/");

    await user.click(await screen.findByRole("button", { name: `Abrir campaña ${costa.name}` }));

    expect(await screen.findByTestId("campaign-name")).toHaveTextContent(costa.name);
    expect(screen.getByTestId("ai-menu-slot")).toBeEmptyDOMElement();
    expect(screen.getByTestId("search-box")).toBeInTheDocument();
    expect(await screen.findByTestId("section-npcs")).toBeInTheDocument();
    expect(router.state.location.pathname).toBe(`/campaigns/${costa.id}/npcs`);

    await user.click(screen.getByRole("link", { name: es.shell.locations }));
    expect(await screen.findByTestId("section-locations")).toBeInTheDocument();
  });

  it("renders the not-found page for an unknown campaign", async () => {
    stubApi([], (request) =>
      request.method === "GET" && new URL(request.url).pathname.startsWith("/api/campaigns/")
        ? problem("not-found", 404)
        : undefined,
    );

    renderAt("/campaigns/0190a000-0000-7000-8000-0000000000ff/npcs");

    expect(await screen.findByText(es.notFound.title)).toBeInTheDocument();
  });

  it("renders the not-found page for a plain 404 as well (malformed id)", async () => {
    stubApi([], (request) =>
      request.method === "GET" && new URL(request.url).pathname.startsWith("/api/campaigns/")
        ? Response.json({ type: "about:blank", title: "Not Found", status: 404 }, { status: 404 })
        : undefined,
    );

    renderAt("/campaigns/x");

    expect(await screen.findByText(es.notFound.title)).toBeInTheDocument();
  });
});
