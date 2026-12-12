// SPDX-License-Identifier: AGPL-3.0-or-later
import { linkOptions } from "@tanstack/react-router";
import { $api } from "../../api/client";
import { entityList, type EntityTypeEntry } from "../../entityTypes/types";

/** The web wiring of information items (spec 015 FR-009); listed only in `entityTypes/index.ts`. */
export const informationEntityType: EntityTypeEntry = {
  resource: "information",
  sheet: (campaignId, id) =>
    linkOptions({
      to: "/campaigns/$campaignId/information/{-$infoId}",
      params: { campaignId, infoId: id },
    }),
  labels: {
    name: "entityTypes.INFORMATION.name",
    filter: "entityTypes.INFORMATION.filter",
    count: "entityTypes.INFORMATION.count",
  },
  color: "cyan",
  personal: false,
  // An information item is not one of the entities of the world (spec 014 FR-013): only the `any` selector has it.
  world: false,
  // An information item has one text: its mentions name no field.
  showsMentionField: false,
  list: (campaignId) =>
    entityList(
      $api.queryOptions("get", "/api/campaigns/{campaignId}/information", {
        params: { path: { campaignId } },
      }),
      (items) =>
        items.map((item) => ({ id: item.id, name: item.displayName, label: item.displayName })),
    ),
  filterOrder: 8,
  selectorOrder: 5,
  contentsOrder: 8,
};
