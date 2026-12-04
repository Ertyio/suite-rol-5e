// SPDX-License-Identifier: AGPL-3.0-or-later
import { describe, expect, it } from "vitest";
import es from "../i18n/es.json";
import { fieldErrorKey, parseProblem, problemMessageKey } from "./problems";

describe("parseProblem", () => {
  it("reads the slug and the field codes of a validation problem", () => {
    const parsed = parseProblem({
      type: "urn:suite-rol-5e:problem:validation-failed",
      title: "x",
      status: 400,
      errors: [{ field: "name", code: "required" }],
    });

    expect(parsed).toEqual({
      slug: "validation-failed",
      status: 400,
      fields: { name: "required" },
    });
  });

  it("returns no slug for errors that are not problems", () => {
    expect(parseProblem(new TypeError("network")).slug).toBeNull();
    expect(parseProblem(undefined).slug).toBeNull();
    expect(parseProblem({ type: "about:blank", status: 404 })).toEqual({
      slug: null,
      status: 404,
      fields: {},
    });
  });
});

describe("message keys", () => {
  it("maps every known slug to a catalog text", () => {
    for (const slug of Object.keys(es.problems)) {
      if (slug === "unknown") continue;
      expect(problemMessageKey(slug)).toBe(`problems.${slug}`);
    }
    expect(Object.keys(es.problems)).toContain("campaign-newer-version");
  });

  it("falls back to the unknown text", () => {
    expect(problemMessageKey(null)).toBe("problems.unknown");
    expect(problemMessageKey("something-else")).toBe("problems.unknown");
  });

  it("maps field codes, with a generic fallback", () => {
    expect(fieldErrorKey("required")).toBe("fieldErrors.required");
    expect(fieldErrorKey("too-long")).toBe("fieldErrors.too-long");
    expect(fieldErrorKey("weird")).toBe("fieldErrors.invalid");
  });
});
