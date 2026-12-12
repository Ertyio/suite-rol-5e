// SPDX-License-Identifier: AGPL-3.0-or-later
import { linkOptions } from "@tanstack/react-router";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";
import { refLabel } from "../../components/EntitySelect";
import { entityList, type EntityRow, type EntityTypeEntry } from "../../entityTypes/types";
import { LocationCreateModal } from "./LocationCreateModal";

type Node = components["schemas"]["LocationNodeDto"];

/** Every location of the tree, in tree order, labelled with its full path. */
function locationRows(nodes: Node[], parents: string[]): EntityRow[] {
  return nodes.flatMap((node) => {
    const path = [...parents, refLabel(node)];
    return [
      { id: node.id, name: node.name, label: path.join(" › ") },
      ...locationRows(node.children, path),
    ];
  });
}

/** The web wiring of locations (spec 015 FR-009); listed only in `entityTypes/index.ts`. */
export const locationEntityType: EntityTypeEntry = {
  resource: "locations",
  sheet: (campaignId, id) =>
    linkOptions({
      to: "/campaigns/$campaignId/locations/{-$locationId}",
      params: { campaignId, locationId: id },
    }),
  labels: {
    name: "entityTypes.LOCATION.name",
    filter: "entityTypes.LOCATION.filter",
    count: "entityTypes.LOCATION.count",
    create: "entityTypes.LOCATION.create",
    nothingFound: "entityTypes.LOCATION.nothingFound",
  },
  color: "teal",
  personal: false,
  world: true,
  showsMentionField: true,
  classified: true,
  createDialog: ({ campaignId, name, onCreated, onClose }) => (
    <LocationCreateModal
      campaignId={campaignId}
      initialName={name}
      onClose={onClose}
      onOpenLocation={onCreated}
    />
  ),
  list: (campaignId) =>
    entityList(
      $api.queryOptions("get", "/api/campaigns/{campaignId}/locations", {
        params: { path: { campaignId } },
      }),
      (tree) => locationRows(tree, []),
    ),
  filterOrder: 3,
  selectorOrder: 3,
  contentsOrder: 3,
};
