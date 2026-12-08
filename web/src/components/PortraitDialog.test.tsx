// SPDX-License-Identifier: AGPL-3.0-or-later
import { fireEvent, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { PortraitDialog } from "./PortraitDialog";
import { boceto, cafe, campaignId, elira, image, renderWithProviders } from "./imageTestUtils";

function stubImages() {
  vi.stubGlobal("fetch", async (request: Request) => {
    if (request.method === "GET")
      return Response.json([
        image(boceto, "boceto-taberna"),
        image(cafe, "Café del Puerto"),
        image(elira, "elira"),
      ]);
    return Response.json(
      { type: "urn:suite-rol-5e:problem:unsupported-media-type", status: 415, title: "x" },
      { status: 415 },
    );
  });
}

afterEach(() => vi.unstubAllGlobals());

function open(props: { portraitImageId?: string | null } = {}) {
  const handlers = { onClose: vi.fn(), onPick: vi.fn(), onRemove: vi.fn() };
  renderWithProviders(
    <PortraitDialog campaignId={campaignId} name="Varo" {...props} {...handlers} />,
  );
  return handlers;
}

describe("PortraitDialog", () => {
  it("is titled by the entity and offers upload, drop and the gallery (FR-006)", async () => {
    stubImages();
    open();
    const dialog = await screen.findByRole("dialog", { name: "Retrato de Varo" });
    expect(within(dialog).getByRole("button", { name: "Subir imagen" })).toBeInTheDocument();
    expect(within(dialog).getByText("o arrastra un fichero aquí")).toBeInTheDocument();
    expect(within(dialog).getByRole("textbox", { name: "Filtrar por nombre" })).toBeInTheDocument();
    const grid = await within(dialog).findByRole("list", { name: "Imágenes de la campaña" });
    expect(within(grid).getAllByRole("listitem")).toHaveLength(3);
    // Newest first, as the API returns them.
    expect(
      within(grid)
        .getAllByRole("button")
        .map((button) => button.textContent),
    ).toEqual(["boceto-taberna", "Café del Puerto", "elira"]);
  });

  it("filters the grid ignoring case and accents (FR-006)", async () => {
    stubImages();
    open();
    const grid = await screen.findByRole("list", { name: "Imágenes de la campaña" });
    await userEvent.type(screen.getByRole("textbox", { name: "Filtrar por nombre" }), "CAFE");
    expect(
      within(grid)
        .getAllByRole("button")
        .map((button) => button.textContent),
    ).toEqual(["Café del Puerto"]);
  });

  it("picks an image with Enter on its button (NFR-006)", async () => {
    stubImages();
    const { onPick } = open();
    const pick = await screen.findByRole("button", { name: "elira" });
    pick.focus();
    await userEvent.keyboard("{Enter}");
    expect(onPick).toHaveBeenCalledTimes(1);
    expect(onPick.mock.calls[0]?.[0]?.id).toBe(elira);
    expect(onPick.mock.calls[0]?.[1]).toBe(false);
  });

  it("offers Quitar retrato and the current portrait only with a portrait (FR-008)", async () => {
    stubImages();
    open();
    await screen.findByRole("list", { name: "Imágenes de la campaña" });
    expect(screen.queryByRole("button", { name: "Quitar retrato" })).not.toBeInTheDocument();
    expect(screen.queryByTestId("portrait-current")).not.toBeInTheDocument();
  });

  it("shows the current portrait and removes it (FR-008, FR-009)", async () => {
    stubImages();
    const { onRemove } = open({ portraitImageId: elira });
    expect(await screen.findByTestId("portrait-current")).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Quitar retrato" }));
    expect(onRemove).toHaveBeenCalledTimes(1);
  });

  it("keeps the dialog open and shows the error of a rejected upload (FR-002)", async () => {
    stubImages();
    const { onClose, onPick } = open();
    await screen.findByRole("list", { name: "Imágenes de la campaña" });
    fireEvent.drop(screen.getByTestId("upload-area"), {
      dataTransfer: { files: [new File([new Uint8Array([1])], "mapa.pdf")] },
    });
    expect(
      await screen.findByText("Formato no admitido: usa PNG, JPEG o WebP"),
    ).toBeInTheDocument();
    expect(screen.getByRole("dialog", { name: "Retrato de Varo" })).toBeInTheDocument();
    expect(onClose).not.toHaveBeenCalled();
    expect(onPick).not.toHaveBeenCalled();
  });

  it("says when the campaign has no images", async () => {
    vi.stubGlobal("fetch", async () => Response.json([]));
    open();
    expect(await screen.findByText("Aún no hay imágenes en la campaña")).toBeInTheDocument();
    expect(screen.queryAllByRole("listitem")).toHaveLength(0);
  });
});
