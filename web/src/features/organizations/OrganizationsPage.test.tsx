// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const base = `/api/campaigns/${campaignId}`;
const gremio = {
  id: "0190a000-0000-7000-8000-0000000000d1",
  name: "Gremio de la Marea",
  types: ["gremio"],
  secret: "Contrabando",
};
const elira = { id: "0190a000-0000-7000-8000-0000000000a1", name: "Elira" };
const kael = { id: "0190a000-0000-7000-8000-0000000000c1", name: "Kael", active: true };
const lyra = { id: "0190a000-0000-7000-8000-0000000000c2", name: "Lyra", active: false };
const puerto = { id: "0190a000-0000-7000-8000-0000000000b1", name: "Puerto Gris" };

function stubApi() {
  const calls: { method: string; path: string }[] = [];
  let members = [
    { linkId: "m1", member: { type: "NPC", id: elira.id, name: "Elira", inactive: false } },
  ];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    calls.push({ method: request.method, path: url.pathname });
    const memberId = url.pathname.match(/\/members\/([^/]+)$/)?.[1];
    if (url.pathname === `${base}/npcs` && request.method === "POST")
      return Response.json(
        { id: "0190a000-0000-7000-8000-0000000000a9", name: "Brunilda" },
        { status: 201 },
      );
    if (memberId && request.method === "PUT") {
      const pc = [kael, lyra].find((candidate) => candidate.id === memberId);
      members = [
        ...members,
        {
          linkId: "m2",
          member: { type: "PC", id: memberId, name: pc?.name ?? "?", inactive: !pc?.active },
        },
      ];
      return new Response(null, { status: 204 });
    }
    if (memberId && request.method === "DELETE") {
      members = members.filter((entry) => entry.member.id !== memberId);
      return new Response(null, { status: 204 });
    }
    if (url.pathname === base)
      return Response.json({
        id: campaignId,
        name: "x",
        createdAt: "x",
        lastUsedAt: "x",
        contents: {},
      });
    if (url.pathname === `${base}/organizations`) return Response.json([gremio]);
    if (url.pathname === `${base}/organizations/${gremio.id}`) return Response.json(gremio);
    if (url.pathname === `${base}/organizations/${gremio.id}/members`)
      return Response.json(members);
    if (url.pathname === `${base}/organizations/${gremio.id}/locations`)
      return Response.json([
        { linkId: "l1", location: puerto, path: [{ id: "r", name: "Costa Rota" }, puerto] },
      ]);
    if (url.pathname === `${base}/organization-types`) return Response.json(["gremio"]);
    if (url.pathname === `${base}/npcs`) return Response.json([elira]);
    if (url.pathname === `${base}/player-characters`) return Response.json([lyra, kael]);
    return Response.json({ type: "about:blank", title: "x", status: 404 }, { status: 404 });
  });
  return calls;
}

function renderAt(path: string) {
  const router = createAppRouter(createMemoryHistory({ initialEntries: [path] }));
  render(<AppProviders router={router} />);
}

describe("OrganizationsPage", () => {
  it("shows the sheet with type tags, members, where it operates and a folded secret part", async () => {
    stubApi();
    renderAt(`/campaigns/${campaignId}/organizations/${gremio.id}`);

    expect(await screen.findByTestId("organization-heading")).toHaveTextContent(
      "Gremio de la Marea",
    );
    expect(
      await screen.findByText("gremio", { selector: ".mantine-Pill-label" }),
    ).toBeInTheDocument();
    const members = await screen.findByTestId("organization-members");
    expect(within(members).getByRole("link", { name: "Elira" })).toBeInTheDocument();
    expect(await screen.findByTestId("organization-locations")).toHaveTextContent(
      "Costa Rota › Puerto Gris",
    );
    expect(screen.getByRole("button", { name: /Parte secreta/ })).toHaveAttribute(
      "aria-expanded",
      "false",
    );
  });

  it("adds a member with the searchable selector, omits the added ones, marks inactive PCs and removes with ×", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt(`/campaigns/${campaignId}/organizations/${gremio.id}`);

    await user.click(await screen.findByRole("button", { name: "Añadir miembro" }));
    const select = await screen.findByRole("combobox", { name: "Miembro" });
    await user.type(select, "l");
    // The type suggestions of the sheet are options too: keep the ones of the selector.
    const options = (await screen.findAllByRole("option", { hidden: true })).filter(
      (option) => option.textContent !== "gremio" && !option.textContent?.startsWith("Crear "),
    );
    expect(options.map((option) => option.textContent)).toEqual(["Kael", "LyraInactivo"]);
    expect(screen.queryByRole("option", { name: /Elira/, hidden: true })).not.toBeInTheDocument();

    await user.click(options[1]!);
    await waitFor(() =>
      expect(
        calls.some((call) => call.method === "PUT" && call.path.endsWith(`/members/${lyra.id}`)),
      ).toBe(true),
    );
    const members = await screen.findByTestId("organization-members");
    await waitFor(() => expect(within(members).getByText("Lyra")).toBeInTheDocument());
    expect(within(members).getByTestId("inactive-mark")).toHaveTextContent("Inactivo");

    await user.click(within(members).getByRole("button", { name: "Quitar a Elira" }));
    await waitFor(() => expect(within(members).queryByText("Elira")).not.toBeInTheDocument());
  });

  it("offers to create an NPC or a PC from the typed text and links the new one at once (FR-027)", async () => {
    const user = userEvent.setup();
    const calls = stubApi();
    renderAt(`/campaigns/${campaignId}/organizations/${gremio.id}`);

    await user.click(await screen.findByRole("button", { name: "Añadir miembro" }));
    await user.type(await screen.findByRole("combobox", { name: "Miembro" }), "Brunilda");
    expect(
      await screen.findByRole("option", { name: "Crear PJ «Brunilda»", hidden: true }),
    ).toBeInTheDocument();
    await user.click(
      await screen.findByRole("option", { name: "Crear PNJ «Brunilda»", hidden: true }),
    );

    const dialog = await screen.findByRole("dialog", { name: "Nuevo PNJ" });
    expect(within(dialog).getByRole("textbox", { name: "Nombre" })).toHaveValue("Brunilda");
    await user.click(within(dialog).getByRole("button", { name: "Crear" }));

    await waitFor(() =>
      expect(
        calls.some(
          (call) =>
            call.method === "PUT" &&
            call.path.endsWith("/members/0190a000-0000-7000-8000-0000000000a9"),
        ),
      ).toBe(true),
    );
    expect(calls.some((call) => call.method === "POST" && call.path === `${base}/npcs`)).toBe(true);
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
