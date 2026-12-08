// SPDX-License-Identifier: AGPL-3.0-or-later
import { describe, expect, it } from "vitest";
import { parseRelationsSearch } from "./search";

describe("parseRelationsSearch `new` (spec 011 FR-006)", () => {
  it("keeps new only when it is true", () => {
    expect(parseRelationsSearch({ entity: "a", new: true })).toEqual({ entity: "a", new: true });
    expect(parseRelationsSearch({ new: "true" })).toEqual({ new: true });
    expect(parseRelationsSearch({ new: "false" })).toEqual({});
    expect(parseRelationsSearch({ new: 1 })).toEqual({});
  });
});
