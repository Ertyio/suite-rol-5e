// SPDX-License-Identifier: AGPL-3.0-or-later
import { useMemo } from "react";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";

type Node = components["schemas"]["LocationNodeDto"];

export interface IndexedEntity {
  id: string;
  type: string;
  name: string;
}

function flatten(nodes: Node[]): Node[] {
  return nodes.flatMap((node) => [node, ...flatten(node.children)]);
}

/**
 * Every entity of the campaign by id, with its type and name. It reads the same lists as `EntitySelect`, so the
 * dialog knows the names and types of the ends the selectors only give as ids.
 */
export function useEntityIndex(campaignId: string): Map<string, IndexedEntity> {
  const path = { params: { path: { campaignId } } };
  const pcs = $api.useQuery("get", "/api/campaigns/{campaignId}/player-characters", path);
  const npcs = $api.useQuery("get", "/api/campaigns/{campaignId}/npcs", path);
  const locations = $api.useQuery("get", "/api/campaigns/{campaignId}/locations", path);
  const organizations = $api.useQuery("get", "/api/campaigns/{campaignId}/organizations", path);
  const information = $api.useQuery("get", "/api/campaigns/{campaignId}/information", path);
  const classes = $api.useQuery("get", "/api/campaigns/{campaignId}/character-classes", path);
  const concepts = $api.useQuery("get", "/api/campaigns/{campaignId}/concepts", path);
  return useMemo(() => {
    const index = new Map<string, IndexedEntity>();
    const add = (type: string, list: { id: string; name: string }[]) =>
      list.forEach((entity) => index.set(entity.id, { id: entity.id, type, name: entity.name }));
    add("PC", pcs.data ?? []);
    add("NPC", npcs.data ?? []);
    add("LOCATION", flatten(locations.data ?? []));
    add("ORGANIZATION", organizations.data ?? []);
    add(
      "INFORMATION",
      (information.data ?? []).map((item) => ({ id: item.id, name: item.displayName })),
    );
    add("CHARACTER_CLASS", classes.data ?? []);
    add("WORLD_CONCEPT", concepts.data ?? []);
    return index;
  }, [
    pcs.data,
    npcs.data,
    locations.data,
    organizations.data,
    information.data,
    classes.data,
    concepts.data,
  ]);
}
