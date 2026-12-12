// SPDX-License-Identifier: AGPL-3.0-or-later
import { linkOptions } from "@tanstack/react-router";
import { $api } from "../../api/client";
import { refLabel } from "../../components/EntitySelect";
import { entityList, type EntityTypeEntry } from "../../entityTypes/types";
import { OrgCreateModal } from "./OrgCreateModal";

/** The web wiring of organizations (spec 015 FR-009); listed only in `entityTypes/index.ts`. */
export const organizationEntityType: EntityTypeEntry = {
  resource: "organizations",
  sheet: (campaignId, id) =>
    linkOptions({
      to: "/campaigns/$campaignId/organizations/{-$organizationId}",
      params: { campaignId, organizationId: id },
    }),
  labels: {
    name: "entityTypes.ORGANIZATION.name",
    filter: "entityTypes.ORGANIZATION.filter",
    count: "entityTypes.ORGANIZATION.count",
    create: "entityTypes.ORGANIZATION.create",
    nothingFound: "entityTypes.ORGANIZATION.nothingFound",
  },
  color: "orange",
  personal: false,
  world: true,
  showsMentionField: true,
  classified: true,
  createDialog: ({ campaignId, name, onCreated, onClose }) => (
    <OrgCreateModal
      campaignId={campaignId}
      initialName={name}
      onClose={onClose}
      onOpenOrganization={onCreated}
    />
  ),
  list: (campaignId) =>
    entityList(
      $api.queryOptions("get", "/api/campaigns/{campaignId}/organizations", {
        params: { path: { campaignId } },
      }),
      (organizations) =>
        organizations.map((organization) => ({
          id: organization.id,
          name: organization.name,
          label: refLabel(organization),
        })),
    ),
  filterOrder: 4,
  selectorOrder: 4,
  contentsOrder: 4,
};
