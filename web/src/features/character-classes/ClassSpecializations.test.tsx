// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";
import es from "../../i18n/es.json";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const herrero = { id: "0190a000-0000-7000-8000-0000000000e1", name: "Herrero" };
const forjador = { id: "0190a000-0000-7000-8000-0000000000e2", name: "Forjador de ecos" };
const grabador = { id: "0190a000-0000-7000-8000-0000000000e3", name: "Grabador" };

interface Call {
  method: string;
  path: string;
  body?: unknown;
}

/** Herrero has Forjador de ecos as its only specialization. */
function stubApi(
  options: {
    cycleOnPut?: boolean;
    duplicateOnCreate?: boolean;
    networkErrorOnDelete?: boolean;
    impact?: Record<string, number>;
  } = {},
) {
  const calls: Call[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    if (options.networkErrorOnDelete && request.method === "DELETE")
      throw new TypeError("Failed to fetch");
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
    if (url.pathname === `${base}/character-classes` && request.method === "POST")
      return Response.json(
        {
          type: "urn:suite-rol-5e:problem:duplicate-name",
          title: "Duplicate",
          status: 409,
          matches: [herrero],
        },
        { status: 409 },
      );
    if (url.pathname === `${base}/character-classes`)
      return Response.json([forjador, grabador, herrero]);
    if (url.pathname === `${base}/character-classes/${herrero.id}/specializations`)
      return Response.json({
        parents: [],
        specializations: [forjador],
        ancestorIds: [],
        descendantIds: [forjador.id],
      });
    if (url.pathname.endsWith("/specializations"))
      return Response.json({
        parents: [],
        specializations: [],
        ancestorIds: [],
        descendantIds: [],
      });
    if (url.pathname.includes("/parents/") && request.method === "PUT" && options.cycleOnPut)
      return Response.json(
        {
          type: "urn:suite-rol-5e:problem:specialization-cycle",
          title: "Cycle",
          status: 409,
          cycle: [herrero, forjador, herrero],
        },
        { status: 409 },
      );
    if (url.pathname.includes("/parents/")) return new Response(null, { status: 204 });
    const id = url.pathname.match(/\/character-classes\/([^/]+)$/)?.[1];
    const entry = [herrero, forjador, grabador].find((candidate) => candidate.id === id);
    if (entry && request.method === "GET")
      return Response.json({
        ...entry,
        description: "Templan el metal",
        createdAt: "x",
        updatedAt: "x",
      });
    if (entry && request.method === "PATCH")
      return Response.json({
        ...entry,
        description: (JSON.parse(text) as { description?: string }).description ?? null,
        createdAt: "x",
        updatedAt: "x",
      });
    if (url.pathname.endsWith("/deletion-impact"))
      return Response.json({
        name: "Herrero",
        links: {
          memberships: 0,
          attitudes: 0,
          frequents: 0,
          operatesIn: 0,
          about: 0,
          highlights: 0,
          roles: 0,
          freeRelations: 0,
          specializations: 0,
          informationItems: 0,
          ...options.impact,
        },
        mentionedIn: 0,
        commonKnowledgeCopies: 0,
      });
    if (url.pathname === `${base}/character-classes/${herrero.id}/holders`)
      return Response.json([{ id: "pc1", type: "PC", name: "Borin" }]);
    if (url.pathname.endsWith("/holders")) return Response.json([]);
    if (url.pathname.endsWith("/mentioned-in")) return Response.json([]);
    if (url.pathname === `${base}/information`) return Response.json([]);
    return Response.json({ type: "about:blank", title: "x", status: 404 }, { status: 404 });
  });
  return calls;
}

function renderAt(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
  return { router };
}

const sheet = `/campaigns/${campaignId}/character-classes/${herrero.id}`;

describe("class sheet: description and specializations (spec 014)", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("has the fixed texts in es.json (FR-015, FR-016, FR-017)", () => {
    expect(es.classes.fields.description).toBe("Descripción");
    expect(es.classes.specializations.parentsTitle).toBe("Es especialización de");
    expect(es.classes.specializations.childrenTitle).toBe("Especializaciones");
    expect(es.classes.specializations.add).toBe("Añadir…");
    expect(es.entityTypes.CHARACTER_CLASS.create).toBe("Crear clase u oficio «{{name}}»");
    expect(es.classes.specializations.cycleReason).toBe(
      "Crearía un ciclo: «{{specialization}}» ya es especialización de «{{general}}»",
    );
    expect(es.relations.typed.SPECIALIZES.chip).toBe("es especialización de");
    expect(es.relations.typed.SPECIALIZES.target).toBe("tiene como especialización");
  });

  it("shows the description after the name and the two groups after 'La tienen' (FR-015, FR-016)", async () => {
    stubApi();
    renderAt(sheet);

    const description = await screen.findByRole("textbox", { name: "Descripción" });
    const name = screen.getByRole("textbox", { name: "Nombre" });
    expect(
      name.compareDocumentPosition(description) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    const parents = await screen.findByRole("region", { name: "Es especialización de" });
    const children = await screen.findByRole("region", { name: "Especializaciones" });
    const holders = screen.getByRole("region", { name: "La tienen" });
    expect(
      holders.compareDocumentPosition(parents) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    expect(
      parents.compareDocumentPosition(children) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    expect(within(children).getByRole("link", { name: "Forjador de ecos" })).toBeVisible();
    expect(within(parents).getByRole("button", { name: "Añadir…" })).toBeVisible();
  });

  it("shows the saved description in the editor (FR-015)", async () => {
    stubApi();
    renderAt(sheet);

    const description = await screen.findByRole("textbox", { name: "Descripción" });
    await waitFor(() => expect(description).toHaveTextContent("Templan el metal"));
  });

  it("disables the class that would close a cycle, with its reason (FR-017)", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt(sheet);

    const parents = await screen.findByRole("region", { name: "Es especialización de" });
    await user.click(within(parents).getByRole("button", { name: "Añadir…" }));
    await user.keyboard("forj");

    const option = await screen.findByRole("option", { name: /Forjador de ecos/, hidden: true });
    expect(option).toHaveAttribute("aria-disabled", "true");
    expect(option).toHaveTextContent(
      "Crearía un ciclo: «Forjador de ecos» ya es especialización de «Herrero»",
    );
    expect(screen.getByTestId("option-reasons")).toHaveTextContent(
      "Crearía un ciclo: «Forjador de ecos» ya es especialización de «Herrero»",
    );
    await user.click(option);
    expect(calls.some((call) => call.method === "PUT")).toBe(false);
    // The class itself is not offered.
    await user.clear(screen.getByRole("combobox", { name: /Clase u oficio de la que/ }));
    await user.keyboard("herr");
    expect(screen.queryByRole("option", { name: /Herrero/, hidden: true })).toBeNull();
  });

  it("offers to create the class and adds a parent with the PUT of the link (FR-016)", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt(sheet);

    const parents = await screen.findByRole("region", { name: "Es especialización de" });
    await user.click(within(parents).getByRole("button", { name: "Añadir…" }));
    await user.keyboard("Artesano");
    expect(
      await screen.findByRole("option", { name: "Crear clase u oficio «Artesano»", hidden: true }),
    ).toBeInTheDocument();

    await user.clear(screen.getByRole("combobox", { name: /Clase u oficio de la que/ }));
    await user.keyboard("grab");
    await user.click(await screen.findByRole("option", { name: "Grabador", hidden: true }));
    await waitFor(() =>
      expect(calls.find((call) => call.method === "PUT")?.path).toBe(
        `${base}/character-classes/${herrero.id}/parents/${grabador.id}`,
      ),
    );
  });

  it("asks for a confirmation that names the link before removing it (FR-016)", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt(sheet);

    const children = await screen.findByRole("region", { name: "Especializaciones" });
    await user.click(within(children).getByRole("button", { name: "Quitar Forjador de ecos" }));
    const dialog = await screen.findByRole("dialog", { name: "Quitar la especialización" });
    expect(dialog).toHaveTextContent(
      "«Forjador de ecos» dejará de ser especialización de «Herrero».",
    );
    await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
    expect(calls.some((call) => call.method === "DELETE")).toBe(false);

    await user.click(within(children).getByRole("button", { name: "Quitar Forjador de ecos" }));
    await user.click(await screen.findByRole("button", { name: /^Quitar$/ }));
    await waitFor(() =>
      expect(calls.find((call) => call.method === "DELETE")?.path).toBe(
        `${base}/character-classes/${forjador.id}/parents/${herrero.id}`,
      ),
    );
  });

  it("does not accept the class itself chosen from the duplicate-name dialog (FR-017)", async () => {
    const user = userEvent.setup();
    const calls = stubApi({ duplicateOnCreate: true });
    renderAt(sheet);

    const parents = await screen.findByRole("region", { name: "Es especialización de" });
    await user.click(within(parents).getByRole("button", { name: "Añadir…" }));
    await user.keyboard("Herrero");
    await user.click(
      await screen.findByRole("option", { name: "Crear clase u oficio «Herrero»", hidden: true }),
    );
    await user.click(await screen.findByRole("button", { name: "Crear" }));
    await user.click(await screen.findByRole("button", { name: "Abrir Herrero" }));

    expect(await screen.findByText(es.entitySelect.unavailable)).toBeVisible();
    expect(calls.some((call) => call.method === "PUT")).toBe(false);
  });

  it("shows an error and closes the confirmation when the removal never gets an answer (FR-016)", async () => {
    const user = userEvent.setup();
    stubApi({ networkErrorOnDelete: true });
    renderAt(sheet);

    const children = await screen.findByRole("region", { name: "Especializaciones" });
    await user.click(within(children).getByRole("button", { name: "Quitar Forjador de ecos" }));
    await user.click(await screen.findByRole("button", { name: /^Quitar$/ }));

    expect(await screen.findByText(es.problems.unknown)).toBeVisible();
    await waitFor(() =>
      expect(screen.queryByRole("dialog", { name: "Quitar la especialización" })).toBeNull(),
    );
  });

  it("names the classes of the cycle when the server rejects the link (FR-017)", async () => {
    const user = userEvent.setup();
    stubApi({ cycleOnPut: true });
    renderAt(sheet);

    const parents = await screen.findByRole("region", { name: "Es especialización de" });
    await user.click(within(parents).getByRole("button", { name: "Añadir…" }));
    await user.keyboard("grab");
    await user.click(await screen.findByRole("option", { name: "Grabador", hidden: true }));
    expect(
      await screen.findByText("Crearía un ciclo: Herrero → Forjador de ecos → Herrero"),
    ).toBeVisible();
  });

  it("counts the specialization links and the information about the class when deleting (FR-014, FR-020)", async () => {
    const user = userEvent.setup();
    stubApi({ impact: { specializations: 2, informationItems: 1 } });
    renderAt(sheet);

    await user.click(await screen.findByRole("button", { name: "Menú de la ficha" }));
    await user.click(await screen.findByRole("menuitem", { name: "Eliminar", hidden: true }));
    const summary = await screen.findByTestId("deletion-summary");
    expect(summary).toHaveTextContent("2 vínculos de especialización");
    expect(summary).toHaveTextContent("1 información sobre ella, que se conserva");
  });

  it("counts one specialization link in the singular and several items in the plural (FR-014, FR-020)", async () => {
    const user = userEvent.setup();
    stubApi({ impact: { specializations: 1, informationItems: 3 } });
    renderAt(sheet);

    await user.click(await screen.findByRole("button", { name: "Menú de la ficha" }));
    await user.click(await screen.findByRole("menuitem", { name: "Eliminar", hidden: true }));
    const summary = await screen.findByTestId("deletion-summary");
    expect(summary).toHaveTextContent("1 vínculo de especialización");
    expect(summary).toHaveTextContent("3 informaciones sobre ella, que se conservan");
  });
});
