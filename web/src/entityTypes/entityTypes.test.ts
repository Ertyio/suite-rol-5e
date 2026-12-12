// SPDX-License-Identifier: AGPL-3.0-or-later
import { describe, expect, it } from "vitest";
import { i18n } from "../app/i18n";
import { entityTypes } from "./index";
import { contentsTypes, filterTypes, isEntityType, registeredTypes, selectorTypes } from "./orders";
import { kindShowsBadges, kindTypes } from "./selectorKinds";

describe("entity type registry (spec 015 FR-009)", () => {
  it("has one entry per API type, in the registration order of the API", () => {
    expect(registeredTypes()).toEqual([
      "CHARACTER_CLASS",
      "LOCATION",
      "ORGANIZATION",
      "NPC",
      "PC",
      "INFORMATION",
      "WORLD_CONCEPT",
      "ITEM",
    ]);
  });

  it("routes each type to its own sheet, and to its list without an id", () => {
    const routes = Object.fromEntries(
      registeredTypes().map((type) => [type, entityTypes[type].sheet("c1", "e1")]),
    );
    expect(routes).toEqual({
      CHARACTER_CLASS: {
        to: "/campaigns/$campaignId/character-classes/{-$classId}",
        params: { campaignId: "c1", classId: "e1" },
      },
      LOCATION: {
        to: "/campaigns/$campaignId/locations/{-$locationId}",
        params: { campaignId: "c1", locationId: "e1" },
      },
      ORGANIZATION: {
        to: "/campaigns/$campaignId/organizations/{-$organizationId}",
        params: { campaignId: "c1", organizationId: "e1" },
      },
      NPC: {
        to: "/campaigns/$campaignId/npcs/{-$npcId}",
        params: { campaignId: "c1", npcId: "e1" },
      },
      PC: {
        to: "/campaigns/$campaignId/player-characters/{-$pcId}",
        params: { campaignId: "c1", pcId: "e1" },
      },
      INFORMATION: {
        to: "/campaigns/$campaignId/information/{-$infoId}",
        params: { campaignId: "c1", infoId: "e1" },
      },
      WORLD_CONCEPT: {
        to: "/campaigns/$campaignId/concepts/{-$conceptId}",
        params: { campaignId: "c1", conceptId: "e1" },
      },
      ITEM: {
        to: "/campaigns/$campaignId/items/{-$itemId}",
        params: { campaignId: "c1", itemId: "e1" },
      },
    });
    expect(entityTypes.NPC.sheet("c1", undefined).params).toEqual({
      campaignId: "c1",
      npcId: undefined,
    });
  });

  it("keeps the REST resource of each type", () => {
    expect(registeredTypes().map((type) => entityTypes[type].resource)).toEqual([
      "character-classes",
      "locations",
      "organizations",
      "npcs",
      "player-characters",
      "information",
      "concepts",
      "items",
    ]);
  });

  it("keeps the order of the search filters", () => {
    expect(filterTypes()).toEqual([
      "NPC",
      "PC",
      "LOCATION",
      "ORGANIZATION",
      "CHARACTER_CLASS",
      "WORLD_CONCEPT",
      "ITEM",
      "INFORMATION",
    ]);
  });

  it("keeps the order of the selectors", () => {
    expect(selectorTypes()).toEqual([
      "PC",
      "NPC",
      "LOCATION",
      "ORGANIZATION",
      "INFORMATION",
      "CHARACTER_CLASS",
      "WORLD_CONCEPT",
      "ITEM",
    ]);
  });

  it("keeps the order of the contents sentence of the campaign deletion dialog", () => {
    expect(contentsTypes()).toEqual([
      "PC",
      "NPC",
      "LOCATION",
      "ORGANIZATION",
      "CHARACTER_CLASS",
      "WORLD_CONCEPT",
      "ITEM",
      "INFORMATION",
    ]);
  });

  it("defines the selector groups over the registry (FR-011)", () => {
    expect(kindTypes("member")).toEqual(["NPC", "PC"]);
    expect(kindTypes("entity")).toEqual([
      "PC",
      "NPC",
      "LOCATION",
      "ORGANIZATION",
      "CHARACTER_CLASS",
      "WORLD_CONCEPT",
      "ITEM",
    ]);
    expect(kindTypes("any")).toEqual(selectorTypes());
    expect(kindTypes("LOCATION")).toEqual(["LOCATION"]);
  });

  it("shows type badges in the entity and any groups, and in member only when asked", () => {
    expect(kindShowsBadges("entity", false)).toBe(true);
    expect(kindShowsBadges("any", false)).toBe(true);
    expect(kindShowsBadges("member", false)).toBe(false);
    expect(kindShowsBadges("member", true)).toBe(true);
    expect(kindShowsBadges("NPC", true)).toBe(false);
  });

  it("offers creation for the types that have a dialog", () => {
    expect(registeredTypes().filter((type) => entityTypes[type].createDialog)).toEqual([
      "CHARACTER_CLASS",
      "LOCATION",
      "ORGANIZATION",
      "NPC",
      "PC",
      "ITEM",
    ]);
  });

  it("has every label it names in the catalog", () => {
    for (const type of registeredTypes()) {
      const labels = Object.values(entityTypes[type].labels);
      for (const key of labels) {
        const resolved = key === entityTypes[type].labels.count ? `${key}_one` : key;
        expect(i18n.exists(resolved), `${type}: ${resolved}`).toBe(true);
      }
    }
  });

  it("tells an API type from any other string", () => {
    expect(isEntityType("WORLD_CONCEPT")).toBe(true);
    expect(isEntityType("RELATION")).toBe(false);
    expect(isEntityType("toString")).toBe(false);
  });
});
