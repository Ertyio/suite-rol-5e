// SPDX-License-Identifier: AGPL-3.0-or-later
import { linkOptions } from "@tanstack/react-router";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";
import { refLabel } from "../../components/EntitySelect";
import { entityList, type EntityTypeEntry } from "../../entityTypes/types";
import { ItemCreateModal } from "./ItemCreateModal";

type Impact = components["schemas"]["DeletionImpactDto"];
type ItemImpact = components["schemas"]["ItemDeletionImpactDto"];

/** An object's impact is flat (spec 016 FR-008); the dialog reads it as the others: free relations and the
 * information items about it are links, its mentions are the texts that mention it. */
function itemImpact(flat: ItemImpact): Impact {
  return {
    name: flat.name,
    links: {
      memberships: 0,
      attitudes: 0,
      frequents: 0,
      operatesIn: 0,
      about: flat.informationItems,
      highlights: 0,
      roles: 0,
      freeRelations: flat.freeRelations,
      specializations: 0,
      informationItems: 0,
      // The object's own counts (spec 016 FR-008); the dialog reads them like the others.
      holders: flat.holders,
      locations: flat.locations,
    } as Impact["links"],
    mentionedIn: flat.mentions,
    commonKnowledgeCopies: 0,
  };
}

/** The web wiring of objects (spec 016, spec 015 FR-009); listed only in `entityTypes/index.ts`. */
export const itemEntityType: EntityTypeEntry = {
  resource: "items",
  sheet: (campaignId, id) =>
    linkOptions({
      to: "/campaigns/$campaignId/items/{-$itemId}",
      params: { campaignId, itemId: id },
    }),
  labels: {
    name: "entityTypes.ITEM.name",
    filter: "entityTypes.ITEM.filter",
    count: "entityTypes.ITEM.count",
    create: "entityTypes.ITEM.create",
    nothingFound: "entityTypes.ITEM.nothingFound",
  },
  color: "teal",
  personal: false,
  world: true,
  showsMentionField: true,
  classified: true,
  createDialog: ({ campaignId, name, onCreated, onClose }) => (
    <ItemCreateModal
      campaignId={campaignId}
      initialName={name}
      onClose={onClose}
      onOpenItem={onCreated}
    />
  ),
  deletionImpact: (data) => itemImpact(data as ItemImpact),
  list: (campaignId) =>
    entityList(
      $api.queryOptions("get", "/api/campaigns/{campaignId}/items", {
        params: { path: { campaignId } },
      }),
      (items) =>
        items.map((item) => ({
          id: item.id,
          name: item.name,
          label: refLabel(item),
        })),
    ),
  filterOrder: 7,
  selectorOrder: 8,
  contentsOrder: 7,
};
