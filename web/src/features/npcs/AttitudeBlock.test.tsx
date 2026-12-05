// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { AppProviders } from "../../app/AppProviders";
import { createAppRouter } from "../../app/router";

const campaignId = "0190a000-0000-7000-8000-000000000001";
const npcId = "0190a000-0000-7000-8000-0000000000a1";
const base = `/api/campaigns/${campaignId}`;
const pcs = [
  { id: "p1", name: "Kael", active: true },
  { id: "p2", name: "Lyra", active: false },
  { id: "p3", name: "Aldric", active: true },
];

function stub(attitudes: unknown[]) {
  const calls: { method: string; path: string; body?: unknown }[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const url = new URL(request.url);
    const text = await request.clone().text();
    if (url.pathname.includes("/attitudes"))
      calls.push({
        method: request.method,
        path: url.pathname,
        body: text ? JSON.parse(text) : undefined,
      });
    if (url.pathname === base)
      return Response.json({
        id: campaignId,
        name: "La Costa Rota",
        createdAt: "x",
        lastUsedAt: "x",
        contents: { npcs: 1, locations: 0 },
      });
    if (url.pathname === `${base}/npcs`) return Response.json([{ id: npcId, name: "Elira" }]);
    if (url.pathname === `${base}/npcs/${npcId}`)
      return Response.json({ id: npcId, name: "Elira", roles: [] });
    if (url.pathname === `${base}/player-characters`) return Response.json(pcs);
    if (url.pathname === `${base}/npcs/${npcId}/attitudes` && request.method === "GET")
      return Response.json(attitudes);
    if (url.pathname.includes("/attitudes/")) {
      return request.method === "DELETE"
        ? new Response(null, { status: 204 })
        : Response.json({ linkId: "l", pc: pcs[0], value: "HOSTILE" });
    }
    if (url.pathname.endsWith("/npc-roles") || url.pathname.endsWith("/frequented-locations"))
      return Response.json([]);
    return Response.json({ type: "about:blank", title: "x", status: 404 }, { status: 404 });
  });
  return calls;
}

async function openSheet() {
  const router = createAppRouter(
    createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/npcs/${npcId}`] }),
  );
  render(<AppProviders router={router} />);
  await screen.findByTestId("attitude-block");
}

describe("AttitudeBlock", () => {
  afterEach(() => vi.restoreAllMocks());

  it("has one row per PC, active ones first, inactive ones marked", async () => {
    stub([
      { linkId: "l1", pc: { ...pcs[0], inactive: false }, value: "DISTRUSTS", note: "Le debe" },
    ]);
    await openSheet();
    const rows = await screen.findAllByTestId("attitude-row");
    expect(rows.map((row) => within(row).getByTestId("attitude-pc").textContent)).toEqual([
      "Kael",
      "Aldric",
      "Lyra",
    ]);
    expect(within(rows[2]!).getByTestId("inactive-mark")).toHaveTextContent("Inactivo");
    expect(within(rows[0]!).getByLabelText("Actitud hacia Kael")).toHaveValue("DISTRUSTS");
    expect(within(rows[0]!).getByLabelText("Nota sobre Kael")).toHaveValue("Le debe");
    expect(within(rows[1]!).getByLabelText("Actitud hacia Aldric")).toHaveValue("");
  });

  it("saves a value with its note, also for an inactive PC, and never a note without a value", async () => {
    const calls = stub([]);
    const user = userEvent.setup();
    await openSheet();
    const note = await screen.findByLabelText("Nota sobre Lyra");

    await user.type(note, "Lo ha traicionado");
    await user.tab();
    expect(calls.filter((call) => call.method === "PUT")).toEqual([]);

    await user.selectOptions(screen.getByLabelText("Actitud hacia Lyra"), "HOSTILE");
    await vi.waitFor(() =>
      expect(calls.find((call) => call.method === "PUT")).toMatchObject({
        path: `${base}/npcs/${npcId}/attitudes/p2`,
        body: { value: "HOSTILE", note: "Lo ha traicionado" },
      }),
    );
  });

  it("refreshes the NPC's attitudes after saving, so the sheet shows the note when opened again", async () => {
    const calls = stub([
      { linkId: "l1", pc: { ...pcs[0], inactive: false }, value: "DISTRUSTS", note: null },
    ]);
    const user = userEvent.setup();
    await openSheet();
    const reads = () =>
      calls.filter(
        (call) => call.method === "GET" && call.path === `${base}/npcs/${npcId}/attitudes`,
      ).length;
    const before = reads();

    await user.type(await screen.findByLabelText("Nota sobre Kael"), "Le debe dinero");
    await user.tab();

    await vi.waitFor(() => expect(calls.some((call) => call.method === "PUT")).toBe(true));
    await vi.waitFor(() => expect(reads()).toBeGreaterThan(before));
  });

  it("shows the saved note when the sheet is reopened after closing it before the save ended", async () => {
    let stored = { value: "DISTRUSTS", note: null as string | null };
    let releasePut: () => void = () => {};
    vi.stubGlobal("fetch", async (request: Request) => {
      const url = new URL(request.url);
      if (url.pathname === base)
        return Response.json({
          id: campaignId,
          name: "La Costa Rota",
          createdAt: "x",
          lastUsedAt: "x",
          contents: { npcs: 1, locations: 0 },
        });
      if (url.pathname === `${base}/npcs`) return Response.json([{ id: npcId, name: "Elira" }]);
      if (url.pathname === `${base}/npcs/${npcId}`)
        return Response.json({ id: npcId, name: "Elira", roles: [] });
      if (url.pathname === `${base}/player-characters`) return Response.json(pcs);
      if (url.pathname === `${base}/npcs/${npcId}/attitudes`)
        return Response.json([{ linkId: "l1", pc: { ...pcs[0], inactive: false }, ...stored }]);
      if (url.pathname === `${base}/npcs/${npcId}/attitudes/p1` && request.method === "PUT") {
        const body = (await request.json()) as { value: string; note: string | null };
        // The save ends only after the sheet has been closed.
        await new Promise<void>((resolve) => (releasePut = resolve));
        stored = body;
        return Response.json({ linkId: "l1", pc: pcs[0], ...body });
      }
      if (url.pathname.endsWith("/locations")) return Response.json([]);
      return Response.json([]);
    });
    const router = createAppRouter(
      createMemoryHistory({ initialEntries: [`/campaigns/${campaignId}/npcs/${npcId}`] }),
    );
    render(<AppProviders router={router} />);
    const user = userEvent.setup();

    await user.type(await screen.findByLabelText("Nota sobre Kael"), "Le debe dinero");
    await user.tab();
    await router.navigate({
      to: "/campaigns/$campaignId/locations/{-$locationId}",
      params: { campaignId },
    });
    await vi.waitFor(() => expect(screen.queryByTestId("attitude-block")).not.toBeInTheDocument());
    releasePut();

    await router.navigate({
      to: "/campaigns/$campaignId/npcs/{-$npcId}",
      params: { campaignId, npcId },
    });
    await vi.waitFor(() =>
      expect(screen.getByLabelText("Nota sobre Kael")).toHaveValue("Le debe dinero"),
    );
  });

  it("deletes the attitude when set back to 'Sin indicar'", async () => {
    const calls = stub([
      { linkId: "l1", pc: { ...pcs[0], inactive: false }, value: "TRUSTS", note: "Le salvó" },
    ]);
    const user = userEvent.setup();
    await openSheet();
    await user.selectOptions(await screen.findByLabelText("Actitud hacia Kael"), "");
    // The attitude has a note, so deleting it is confirmed first (FR-011).
    await user.click(
      within(await screen.findByRole("dialog")).getByRole("button", { name: "Borrar" }),
    );
    await vi.waitFor(() =>
      expect(calls.find((call) => call.method === "DELETE")?.path).toBe(
        `${base}/npcs/${npcId}/attitudes/p1`,
      ),
    );
    expect(screen.getByLabelText("Nota sobre Kael")).toHaveValue("");
  });

  it("asks before 'Sin indicar' deletes a note, and cancelling restores the value (FR-011)", async () => {
    const calls = stub([
      { linkId: "l1", pc: { ...pcs[0], inactive: false }, value: "DISTRUSTS", note: "Mintió" },
    ]);
    const user = userEvent.setup();
    await openSheet();
    const select = await screen.findByLabelText("Actitud hacia Kael");

    await user.selectOptions(select, "");
    const dialog = await screen.findByRole("dialog");
    expect(dialog).toHaveTextContent("se borrarán la actitud y su nota");
    await user.click(within(dialog).getByRole("button", { name: "Cancelar" }));
    await vi.waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
    expect(select).toHaveValue("DISTRUSTS");
    expect(screen.getByLabelText("Nota sobre Kael")).toHaveValue("Mintió");
    expect(calls.some((call) => call.method === "DELETE")).toBe(false);

    await user.selectOptions(select, "");
    await user.click(
      within(await screen.findByRole("dialog")).getByRole("button", { name: "Borrar" }),
    );
    await vi.waitFor(() => expect(calls.some((call) => call.method === "DELETE")).toBe(true));
    expect(select).toHaveValue("");
    expect(screen.getByLabelText("Nota sobre Kael")).toHaveValue("");
  });

  it("does not ask when the attitude has no note", async () => {
    const calls = stub([
      { linkId: "l1", pc: { ...pcs[0], inactive: false }, value: "TRUSTS", note: null },
    ]);
    const user = userEvent.setup();
    await openSheet();
    await user.selectOptions(await screen.findByLabelText("Actitud hacia Kael"), "");
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    await vi.waitFor(() => expect(calls.some((call) => call.method === "DELETE")).toBe(true));
  });
});
