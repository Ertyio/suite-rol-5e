// SPDX-License-Identifier: AGPL-3.0-or-later
import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { SheetPortrait } from "./SheetPortrait";
import { boceto, campaignId, elira, image, renderWithProviders } from "./imageTestUtils";

const npcId = "0190a000-0000-7000-8000-0000000000a1";

function stubApi(options: { existing?: boolean } = {}) {
  const calls: { method: string; path: string; body?: unknown }[] = [];
  vi.stubGlobal("fetch", async (request: Request) => {
    const path = new URL(request.url).pathname;
    const body = request.method === "PUT" ? await request.json() : undefined;
    calls.push({ method: request.method, path, body });
    if (request.method === "GET") return Response.json([image(elira, "elira"), image(boceto, "b")]);
    if (request.method === "POST")
      return Response.json(
        { image: image(elira, "elira"), existing: Boolean(options.existing) },
        { status: options.existing ? 200 : 201 },
      );
    return new Response(null, { status: 204 });
  });
  return calls;
}

afterEach(() => vi.unstubAllGlobals());

const sheet = (portraitImageId?: string) =>
  renderWithProviders(
    <SheetPortrait
      campaignId={campaignId}
      kind="npcs"
      id={npcId}
      name="Elira"
      portraitImageId={portraitImageId}
    />,
  );

describe("SheetPortrait", () => {
  it("is a button 'Poner retrato de <name>' on the empty slot and opens the dialog (NFR-006)", async () => {
    stubApi();
    sheet();
    expect(screen.getByTestId("portrait-slot")).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Poner retrato de Elira" }));
    expect(await screen.findByRole("dialog", { name: "Retrato de Elira" })).toBeInTheDocument();
  });

  it("is a button 'Ver retrato de <name>' with a portrait and opens the enlarged view (NFR-006)", async () => {
    stubApi();
    sheet(elira);
    await userEvent.click(screen.getByRole("button", { name: "Ver retrato de Elira" }));
    expect(await screen.findByRole("button", { name: "Cambiar" })).toBeInTheDocument();
    expect(screen.queryByRole("dialog", { name: "Retrato de Elira" })).not.toBeInTheDocument();
  });

  it("'Cambiar' opens the dialog with Quitar retrato (FR-007, FR-008)", async () => {
    stubApi();
    sheet(elira);
    await userEvent.click(screen.getByRole("button", { name: "Ver retrato de Elira" }));
    await userEvent.click(await screen.findByRole("button", { name: "Cambiar" }));
    expect(await screen.findByRole("dialog", { name: "Retrato de Elira" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Quitar retrato" })).toBeInTheDocument();
  });

  it("picking an image PUTs it and closes the dialog (FR-006, FR-010)", async () => {
    const calls = stubApi();
    sheet();
    await userEvent.click(screen.getByRole("button", { name: "Poner retrato de Elira" }));
    await userEvent.click(await screen.findByRole("button", { name: "elira" }));
    await waitFor(() =>
      expect(calls).toContainEqual({
        method: "PUT",
        path: `/api/campaigns/${campaignId}/npcs/${npcId}/portrait`,
        body: { imageId: elira },
      }),
    );
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("removing DELETEs the portrait of that entity only (FR-009)", async () => {
    const calls = stubApi();
    sheet(elira);
    await userEvent.click(screen.getByRole("button", { name: "Ver retrato de Elira" }));
    await userEvent.click(await screen.findByRole("button", { name: "Cambiar" }));
    await userEvent.click(await screen.findByRole("button", { name: "Quitar retrato" }));
    await waitFor(() =>
      expect(calls.map((call) => `${call.method} ${call.path}`)).toContain(
        `DELETE /api/campaigns/${campaignId}/npcs/${npcId}/portrait`,
      ),
    );
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("says 'Esta imagen ya estaba en la campaña' under the portrait after an existing upload (FR-003)", async () => {
    stubApi({ existing: true });
    sheet();
    await userEvent.click(screen.getByRole("button", { name: "Poner retrato de Elira" }));
    await screen.findByRole("list", { name: "Imágenes de la campaña" });
    const input = screen.getByTestId("upload-input");
    await userEvent.upload(
      input,
      new File([new Uint8Array([1])], "elira.webp", { type: "image/webp" }),
    );
    expect(await screen.findByText("Esta imagen ya estaba en la campaña")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });
});
