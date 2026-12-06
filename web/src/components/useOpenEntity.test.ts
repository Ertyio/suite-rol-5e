// SPDX-License-Identifier: AGPL-3.0-or-later
import { afterEach, describe, expect, it, vi } from "vitest";
import { findEntityType } from "./useOpenEntity";

afterEach(() => vi.unstubAllGlobals());

describe("findEntityType", () => {
  it("asks the entity route once and gives the type", async () => {
    const urls: string[] = [];
    vi.stubGlobal("fetch", async (request: Request) => {
      urls.push(new URL(request.url).pathname);
      return Response.json({
        type: "LOCATION",
        id: "e1",
        name: "Puerto Gris",
        draft: false,
        rumor: false,
      });
    });
    expect(await findEntityType("c1", "e1")).toBe("LOCATION");
    expect(urls).toEqual(["/api/campaigns/c1/entities/e1"]);
  });

  it("gives null for an unknown entity", async () => {
    vi.stubGlobal("fetch", async () =>
      Response.json({ type: "about:blank", status: 404 }, { status: 404 }),
    );
    expect(await findEntityType("c1", "missing")).toBeNull();
  });
});
