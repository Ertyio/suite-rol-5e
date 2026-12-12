// SPDX-License-Identifier: AGPL-3.0-or-later
import { linkOptions } from "@tanstack/react-router";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";
import { refLabel } from "../../components/EntitySelect";
import { entityList, type EntityTypeEntry } from "../../entityTypes/types";

type Impact = components["schemas"]["DeletionImpactDto"];
type ConceptImpact = components["schemas"]["WorldConceptImpactDto"];

/** A concept's impact is flat (spec 014 FR-008); the dialog reads it as the others: free relations and the
 * information items about it are links, its mentions are the texts that mention it. */
function conceptImpact(flat: ConceptImpact): Impact {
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
    },
    mentionedIn: flat.mentions,
    commonKnowledgeCopies: flat.copiesKept,
  };
}

/** The web wiring of world concepts (spec 015 FR-009); listed only in `entityTypes/index.ts`. */
export const worldConceptEntityType: EntityTypeEntry = {
  resource: "concepts",
  sheet: (campaignId, id) =>
    linkOptions({
      to: "/campaigns/$campaignId/concepts/{-$conceptId}",
      params: { campaignId, conceptId: id },
    }),
  labels: {
    name: "entityTypes.WORLD_CONCEPT.name",
    filter: "entityTypes.WORLD_CONCEPT.filter",
    count: "entityTypes.WORLD_CONCEPT.count",
  },
  color: "lime",
  personal: false,
  world: true,
  showsMentionField: true,
  classified: true,
  deletionImpact: (data) => conceptImpact(data as ConceptImpact),
  list: (campaignId) =>
    entityList(
      $api.queryOptions("get", "/api/campaigns/{campaignId}/concepts", {
        params: { path: { campaignId } },
      }),
      (concepts) =>
        concepts.map((concept) => ({
          id: concept.id,
          name: concept.name,
          label: refLabel(concept),
        })),
    ),
  filterOrder: 6,
  selectorOrder: 7,
  contentsOrder: 6,
};
