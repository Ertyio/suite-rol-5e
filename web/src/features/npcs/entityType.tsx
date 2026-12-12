// SPDX-License-Identifier: AGPL-3.0-or-later
import { linkOptions } from "@tanstack/react-router";
import { $api } from "../../api/client";
import { refLabel } from "../../components/EntitySelect";
import { entityList, type EntityTypeEntry } from "../../entityTypes/types";
import { NpcCreateModal } from "./NpcCreateModal";

/** The web wiring of NPCs (spec 015 FR-009); listed only in `entityTypes/index.ts`. */
export const npcEntityType: EntityTypeEntry = {
  resource: "npcs",
  sheet: (campaignId, id) =>
    linkOptions({ to: "/campaigns/$campaignId/npcs/{-$npcId}", params: { campaignId, npcId: id } }),
  labels: {
    name: "entityTypes.NPC.name",
    filter: "entityTypes.NPC.filter",
    count: "entityTypes.NPC.count",
    create: "entityTypes.NPC.create",
    nothingFound: "entityTypes.NPC.nothingFound",
  },
  color: "blue",
  personal: true,
  world: true,
  showsMentionField: true,
  classified: true,
  createDialog: ({ campaignId, name, onCreated, onClose }) => (
    <NpcCreateModal
      campaignId={campaignId}
      initialName={name}
      onClose={onClose}
      onOpenNpc={onCreated}
    />
  ),
  list: (campaignId) =>
    entityList(
      $api.queryOptions("get", "/api/campaigns/{campaignId}/npcs", {
        params: { path: { campaignId } },
      }),
      (npcs) => npcs.map((npc) => ({ id: npc.id, name: npc.name, label: refLabel(npc) })),
    ),
  filterOrder: 1,
  selectorOrder: 2,
  contentsOrder: 2,
};
