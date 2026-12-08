// SPDX-License-Identifier: AGPL-3.0-or-later
import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { ImageViewer } from "./ImageViewer";
import { campaignId, elira, renderWithProviders } from "./imageTestUtils";

describe("ImageViewer", () => {
  it("shows the name, the image, Cambiar and Cerrar (FR-007)", async () => {
    const onChange = vi.fn();
    renderWithProviders(
      <ImageViewer
        campaignId={campaignId}
        imageId={elira}
        name="Elira"
        onClose={() => undefined}
        onChange={onChange}
      />,
    );
    expect(await screen.findByRole("dialog", { name: "Elira" })).toBeInTheDocument();
    expect(screen.getByRole("img", { name: "Elira" })).toHaveAttribute(
      "src",
      `/api/campaigns/${campaignId}/images/${elira}/content`,
    );
    await userEvent.click(screen.getByRole("button", { name: "Cambiar" }));
    expect(onChange).toHaveBeenCalledTimes(1);
  });

  it("has no Cambiar when it is not a portrait (FR-011)", async () => {
    renderWithProviders(
      <ImageViewer
        campaignId={campaignId}
        imageId={elira}
        name="elira"
        onClose={() => undefined}
      />,
    );
    expect(await screen.findByRole("button", { name: "Cerrar" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Cambiar" })).not.toBeInTheDocument();
  });

  it("closes with Esc, with Cerrar and with a click outside the image (FR-007)", async () => {
    const onClose = vi.fn();
    renderWithProviders(
      <ImageViewer campaignId={campaignId} imageId={elira} name="Elira" onClose={onClose} />,
    );
    await screen.findByRole("dialog");
    await userEvent.keyboard("{Escape}");
    expect(onClose).toHaveBeenCalledTimes(1);
    await userEvent.click(screen.getByRole("button", { name: "Cerrar" }));
    expect(onClose).toHaveBeenCalledTimes(2);
    await userEvent.click(screen.getByRole("img", { name: "Elira" }));
    expect(onClose).toHaveBeenCalledTimes(2);
    await userEvent.click(screen.getByTestId("image-viewer-body"));
    expect(onClose).toHaveBeenCalledTimes(3);
  });
});
