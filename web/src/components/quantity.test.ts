// SPDX-License-Identifier: AGPL-3.0-or-later
import { describe, expect, it } from "vitest";
import { formatQuantity, parseQuantity, parseUnit, quantityText, relationSuffix } from "./quantity";

describe("quantity (spec 016 FR-009, FR-010)", () => {
  it("shows the API's text with a comma, keeping every digit", () => {
    expect(formatQuantity("2.5")).toBe("2,5");
    expect(formatQuantity("2.50")).toBe("2,50");
    expect(formatQuantity("0.000001")).toBe("0,000001");
    expect(formatQuantity("123456789012.5")).toBe("123456789012,5");
    expect(formatQuantity("120")).toBe("120");
    expect(formatQuantity(null)).toBe("");
    expect(formatQuantity(undefined)).toBe("");
  });

  it("reads a typed quantity with a comma as the API's text with a point, digit by digit", () => {
    expect(parseQuantity("2,5")).toEqual({ ok: true, value: "2.5" });
    expect(parseQuantity("2,50")).toEqual({ ok: true, value: "2.50" });
    expect(parseQuantity("007")).toEqual({ ok: true, value: "007" });
    expect(parseQuantity("0,000001")).toEqual({ ok: true, value: "0.000001" });
    expect(parseQuantity("123456789012,123456")).toEqual({
      ok: true,
      value: "123456789012.123456",
    });
    expect(parseQuantity(" 3 ")).toEqual({ ok: true, value: "3" });
  });

  it("reads a blank quantity as none", () => {
    expect(parseQuantity("")).toEqual({ ok: true, value: null });
    expect(parseQuantity("   ")).toEqual({ ok: true, value: null });
  });

  it.each([
    "2.5",
    "1.000",
    "1.000,5",
    "0",
    "0,0",
    "-1",
    "dos",
    "2,",
    ",5",
    "2,5,5",
    "1e3",
    "1234567890123",
    "1,1234567",
  ])("rejects %s", (typed) => {
    expect(parseQuantity(typed)).toEqual({ ok: false });
  });

  it("keeps a unit trimmed, of up to 20 characters, and reads a blank one as none", () => {
    expect(parseUnit(" kg ")).toEqual({ ok: true, value: "kg" });
    expect(parseUnit("")).toEqual({ ok: true, value: null });
    expect(parseUnit("a".repeat(20))).toEqual({ ok: true, value: "a".repeat(20) });
    expect(parseUnit("a".repeat(21))).toEqual({ ok: false });
  });

  it("writes the quantity and the unit after a name with a dot between", () => {
    expect(relationSuffix("2.5", "kg")).toBe(" · 2,5 kg");
    expect(relationSuffix("3", null)).toBe(" · 3");
    expect(relationSuffix(null, "un saco")).toBe(" · un saco");
    expect(relationSuffix(null, null)).toBe("");
    expect(relationSuffix(undefined, undefined)).toBe("");
    expect(relationSuffix("2.50", "kg")).toBe(" · 2,50 kg");
  });

  it("writes the quantity and the unit alone for a chip", () => {
    expect(quantityText("2.5", "kg")).toBe("2,5 kg");
    expect(quantityText("3", null)).toBe("3");
    expect(quantityText(null, "un saco")).toBe("un saco");
    expect(quantityText(null, null)).toBe("");
  });
});
