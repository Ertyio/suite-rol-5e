// SPDX-License-Identifier: AGPL-3.0-or-later
import { linkOptions } from "@tanstack/react-router";
import { $api } from "../../api/client";
import { refLabel } from "../../components/EntitySelect";
import { entityList, type EntityTypeEntry } from "../../entityTypes/types";
import { ClassCreateModal } from "./ClassCreateModal";

/** The web wiring of classes and trades (spec 015 FR-009); listed only in `entityTypes/index.ts`. */
export const characterClassEntityType: EntityTypeEntry = {
  resource: "character-classes",
  sheet: (campaignId, id) =>
    linkOptions({
      to: "/campaigns/$campaignId/character-classes/{-$classId}",
      params: { campaignId, classId: id },
    }),
  labels: {
    name: "entityTypes.CHARACTER_CLASS.name",
    filter: "entityTypes.CHARACTER_CLASS.filter",
    count: "entityTypes.CHARACTER_CLASS.count",
    create: "entityTypes.CHARACTER_CLASS.create",
    nothingFound: "entityTypes.CHARACTER_CLASS.nothingFound",
  },
  color: "indigo",
  personal: false,
  world: true,
  showsMentionField: true,
  createDialog: ({ campaignId, name, onCreated, onClose }) => (
    <ClassCreateModal
      campaignId={campaignId}
      initialName={name}
      onClose={onClose}
      onOpenClass={onCreated}
    />
  ),
  list: (campaignId) =>
    entityList(
      $api.queryOptions("get", "/api/campaigns/{campaignId}/character-classes", {
        params: { path: { campaignId } },
      }),
      (classes) => classes.map((item) => ({ id: item.id, name: item.name, label: refLabel(item) })),
    ),
  filterOrder: 5,
  selectorOrder: 6,
  contentsOrder: 5,
};
