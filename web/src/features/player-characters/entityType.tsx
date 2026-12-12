// SPDX-License-Identifier: AGPL-3.0-or-later
import { linkOptions } from "@tanstack/react-router";
import { $api } from "../../api/client";
import { refLabel } from "../../components/EntitySelect";
import { entityList, type EntityTypeEntry } from "../../entityTypes/types";
import { PcCreateModal } from "./PcCreateModal";

/** The web wiring of PCs (spec 015 FR-009); listed only in `entityTypes/index.ts`. */
export const pcEntityType: EntityTypeEntry = {
  resource: "player-characters",
  sheet: (campaignId, id) =>
    linkOptions({
      to: "/campaigns/$campaignId/player-characters/{-$pcId}",
      params: { campaignId, pcId: id },
    }),
  labels: {
    name: "entityTypes.PC.name",
    filter: "entityTypes.PC.filter",
    count: "entityTypes.PC.count",
    create: "entityTypes.PC.create",
    nothingFound: "entityTypes.PC.nothingFound",
  },
  color: "grape",
  personal: true,
  world: true,
  showsMentionField: true,
  classified: true,
  createDialog: ({ campaignId, name, onCreated, onClose }) => (
    <PcCreateModal
      campaignId={campaignId}
      initialName={name}
      onClose={onClose}
      onOpenPc={(id) => onCreated(id)}
    />
  ),
  // The active PCs first, then the inactive ones, marked (spec 005 FR-005).
  list: (campaignId) =>
    entityList(
      $api.queryOptions("get", "/api/campaigns/{campaignId}/player-characters", {
        params: { path: { campaignId } },
      }),
      (pcs) => [
        ...pcs
          .filter((pc) => pc.active)
          .map((pc) => ({ id: pc.id, name: pc.name, label: refLabel(pc) })),
        ...pcs
          .filter((pc) => !pc.active)
          .map((pc) => ({ id: pc.id, name: pc.name, label: refLabel(pc), inactive: true })),
      ],
    ),
  filterOrder: 2,
  selectorOrder: 1,
  contentsOrder: 1,
};
