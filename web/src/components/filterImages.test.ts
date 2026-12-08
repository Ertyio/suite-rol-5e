// SPDX-License-Identifier: AGPL-3.0-or-later
import { describe, expect, it } from "vitest";
import { filterImages } from "./filterImages";

const images = [{ name: "Café del Puerto" }, { name: "elira" }, { name: "boceto-taberna" }];

describe("filterImages", () => {
  it("ignores case and accents (FR-006)", () => {
    expect(filterImages(images, "CAFE")).toEqual([{ name: "Café del Puerto" }]);
    expect(filterImages(images, "ÉLI")).toEqual([{ name: "elira" }]);
    expect(filterImages(images, "puerto")).toEqual([{ name: "Café del Puerto" }]);
  });

  it("keeps everything, in order, for an empty text", () => {
    expect(filterImages(images, "  ")).toEqual(images);
  });

  it("keeps nothing when no name contains the text", () => {
    expect(filterImages(images, "zzz")).toEqual([]);
  });
});
