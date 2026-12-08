// SPDX-License-Identifier: AGPL-3.0-or-later
import { describe, expect, it } from "vitest";
import { PC_TABS, parsePcSearch } from "./pcSearch";

describe("parsePcSearch (spec 011 FR-013)", () => {
  it("accepts each of the eight tabs", () => {
    for (const tab of PC_TABS) expect(parsePcSearch({ tab })).toEqual({ tab });
  });

  it("ignores an unknown or malformed value and keeps the default", () => {
    expect(parsePcSearch({ tab: "secrets" })).toEqual({});
    expect(parsePcSearch({ tab: 3 })).toEqual({});
    expect(parsePcSearch({})).toEqual({});
  });
});
