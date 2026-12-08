// SPDX-License-Identifier: AGPL-3.0-or-later
import { render, screen } from "@testing-library/react";
import { MantineProvider } from "@mantine/core";
import { describe, expect, it } from "vitest";
import { Portrait, RowPortrait } from "./Portrait";
import { campaignId, elira } from "./imageTestUtils";

const wrap = (ui: React.ReactElement) => render(<MantineProvider>{ui}</MantineProvider>);

describe("Portrait", () => {
  it("shows the image in a square, cropped and lazy (FR-005, NFR-004)", () => {
    wrap(<Portrait campaignId={campaignId} imageId={elira} size={28} />);
    const img = screen.getByTestId("portrait-image");
    expect(img).toHaveAttribute("src", `/api/campaigns/${campaignId}/images/${elira}/content`);
    expect(img).toHaveAttribute("loading", "lazy");
    expect(img).toHaveStyle({ objectFit: "cover" });
    expect(screen.getByTestId("portrait")).toHaveStyle({ width: "28px", height: "28px" });
    expect(screen.queryByTestId("portrait-slot")).not.toBeInTheDocument();
  });

  it("shows the empty slot of the same size without an image (FR-005)", () => {
    wrap(<Portrait campaignId={campaignId} imageId={null} size={20} />);
    expect(screen.getByTestId("portrait-slot")).toHaveStyle({ width: "20px", height: "20px" });
    expect(screen.queryByTestId("portrait-image")).not.toBeInTheDocument();
  });

  it("a row portrait is only for NPCs and PCs (FR-005)", () => {
    wrap(
      <>
        <RowPortrait campaignId={campaignId} type="LOCATION" imageId={elira} />
        <RowPortrait campaignId={campaignId} type="ORGANIZATION" />
      </>,
    );
    expect(screen.queryByTestId("portrait-image")).not.toBeInTheDocument();
    expect(screen.queryByTestId("portrait-slot")).not.toBeInTheDocument();
    wrap(<RowPortrait campaignId={campaignId} type="NPC" imageId={elira} />);
    expect(screen.getByTestId("portrait-image")).toBeInTheDocument();
  });
});
