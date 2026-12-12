// SPDX-License-Identifier: AGPL-3.0-or-later
import { apiClient } from "../../api/client";
import type { components } from "../../api/schema";
import {
  putHolding,
  putLocatedIn,
  removeHolding,
  removeLocatedIn,
  type LinkQuantity,
} from "../../components/holdingApi";

/** A typed link of the section (spec 010 FR-001) and a row of the section as the API sends them. */
export type TypedLink = components["schemas"]["TypedRelationDto"];
export type SectionRow = components["schemas"]["RelationRowDto"];

/** The ten kinds of relation of a sheet, in the order of the filter group "De ficha" (spec 010 FR-004, spec 014 FR-018). */
export const TYPED_KINDS = [
  "MEMBER_OF",
  "FREQUENTS",
  "KNOWS",
  "OPERATES_IN",
  "INSIDE",
  "ATTITUDE_TOWARDS",
  "ROLE",
  "SPECIALIZES",
  "HOLDS",
  "LOCATED_IN",
] as const;
export type TypedKind = (typeof TYPED_KINDS)[number];

export function isTypedKind(value: unknown): value is TypedKind {
  return typeof value === "string" && (TYPED_KINDS as readonly string[]).includes(value);
}

/** The types of entity each kind joins, from its source to its target (spec 010 section 4). */
const ENDS: Record<TypedKind, { sources: string[]; targets: string[] }> = {
  MEMBER_OF: { sources: ["NPC", "PC"], targets: ["ORGANIZATION"] },
  FREQUENTS: { sources: ["NPC"], targets: ["LOCATION"] },
  KNOWS: { sources: ["PC"], targets: ["LOCATION"] },
  OPERATES_IN: { sources: ["ORGANIZATION"], targets: ["LOCATION"] },
  INSIDE: { sources: ["LOCATION"], targets: ["LOCATION"] },
  ATTITUDE_TOWARDS: { sources: ["NPC"], targets: ["PC"] },
  ROLE: { sources: ["NPC", "PC"], targets: ["CHARACTER_CLASS"] },
  SPECIALIZES: { sources: ["CHARACTER_CLASS"], targets: ["CHARACTER_CLASS"] },
  HOLDS: { sources: ["NPC", "PC"], targets: ["ITEM"] },
  LOCATED_IN: { sources: ["ITEM"], targets: ["LOCATION"] },
};

/** The kinds a link may have from an entity of type `source` to one of type `target`. */
export function admittedKinds(source: string, target: string): TypedKind[] {
  return TYPED_KINDS.filter(
    (kind) => ENDS[kind].sources.includes(source) && ENDS[kind].targets.includes(target),
  );
}

/**
 * Creates the link on the route of the sheet that owns it (spec 010 FR-007, plan 2.6: no new route). "Dentro de"
 * and the attitude are not created here: the first is the location `PATCH` ({@link moveInside}) and the second
 * needs its value first ({@link putAttitude}). "Tiene" and "Está en" carry their optional quantity and unit
 * (spec 016 FR-018).
 */
export async function putTypedLink(
  campaignId: string,
  kind: Exclude<TypedKind, "INSIDE" | "ATTITUDE_TOWARDS">,
  source: { id: string; type: string },
  targetId: string,
  quantity: LinkQuantity = { quantity: null, unit: null },
) {
  switch (kind) {
    case "HOLDS":
      return settled(putHolding(campaignId, targetId, source.id, quantity));
    case "LOCATED_IN":
      return settled(putLocatedIn(campaignId, source.id, targetId, quantity));
    case "MEMBER_OF":
      return apiClient.PUT(
        "/api/campaigns/{campaignId}/organizations/{organizationId}/members/{memberId}",
        { params: { path: { campaignId, organizationId: targetId, memberId: source.id } } },
      );
    case "FREQUENTS":
      return apiClient.PUT(
        "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations/{locationId}",
        { params: { path: { campaignId, npcId: source.id, locationId: targetId } } },
      );
    case "KNOWS":
      return apiClient.PUT(
        "/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations/{locationId}",
        { params: { path: { campaignId, pcId: source.id, locationId: targetId } } },
      );
    case "OPERATES_IN":
      return apiClient.PUT(
        "/api/campaigns/{campaignId}/organizations/{organizationId}/locations/{locationId}",
        { params: { path: { campaignId, organizationId: source.id, locationId: targetId } } },
      );
    case "ROLE":
      return source.type === "PC"
        ? apiClient.PUT("/api/campaigns/{campaignId}/player-characters/{pcId}/classes/{classId}", {
            params: { path: { campaignId, pcId: source.id, classId: targetId } },
          })
        : apiClient.PUT("/api/campaigns/{campaignId}/npcs/{npcId}/classes/{classId}", {
            params: { path: { campaignId, npcId: source.id, classId: targetId } },
          });
    case "SPECIALIZES":
      return apiClient.PUT(
        "/api/campaigns/{campaignId}/character-classes/{classId}/parents/{parentId}",
        { params: { path: { campaignId, classId: source.id, parentId: targetId } } },
      );
  }
}

/** The holding helpers throw the problem; a typed link answers with `{ error }` as the other routes do. */
async function settled(write: Promise<void>): Promise<{ error?: unknown }> {
  try {
    await write;
    return {};
  } catch (error) {
    return { error };
  }
}

/** "Dentro de" lives in the child location's `parentId`: `null` takes it to the root. */
export function moveInside(campaignId: string, childId: string, parentId: string | null) {
  return apiClient.PATCH("/api/campaigns/{campaignId}/locations/{locationId}", {
    params: { path: { campaignId, locationId: childId } },
    body: { parentId } as never,
  });
}

/** Creates or replaces an attitude (spec 008); the note is optional. */
export function putAttitude(
  campaignId: string,
  npcId: string,
  pcId: string,
  value: string,
  note: string,
) {
  return apiClient.PUT("/api/campaigns/{campaignId}/npcs/{npcId}/attitudes/{pcId}", {
    params: { path: { campaignId, npcId, pcId } },
    body: { value, note: note.trim() || null },
  });
}

/** Removes a typed link through the route that owns it (spec 010 FR-008). */
export async function removeTypedLink(campaignId: string, link: TypedLink) {
  const source = link.source;
  const targetId = link.target.id;
  switch (link.kind as TypedKind) {
    case "HOLDS":
      return settled(removeHolding(campaignId, targetId, source.id));
    case "LOCATED_IN":
      return settled(removeLocatedIn(campaignId, source.id, targetId));
    case "MEMBER_OF":
      return apiClient.DELETE(
        "/api/campaigns/{campaignId}/organizations/{organizationId}/members/{memberId}",
        { params: { path: { campaignId, organizationId: targetId, memberId: source.id } } },
      );
    case "FREQUENTS":
      return apiClient.DELETE(
        "/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations/{locationId}",
        { params: { path: { campaignId, npcId: source.id, locationId: targetId } } },
      );
    case "KNOWS":
      return apiClient.DELETE(
        "/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations/{locationId}",
        { params: { path: { campaignId, pcId: source.id, locationId: targetId } } },
      );
    case "OPERATES_IN":
      return apiClient.DELETE(
        "/api/campaigns/{campaignId}/organizations/{organizationId}/locations/{locationId}",
        { params: { path: { campaignId, organizationId: source.id, locationId: targetId } } },
      );
    case "INSIDE":
      return moveInside(campaignId, source.id, null);
    case "ATTITUDE_TOWARDS":
      return apiClient.DELETE("/api/campaigns/{campaignId}/npcs/{npcId}/attitudes/{pcId}", {
        params: { path: { campaignId, npcId: source.id, pcId: targetId } },
      });
    case "ROLE":
      return source.type === "PC"
        ? apiClient.DELETE(
            "/api/campaigns/{campaignId}/player-characters/{pcId}/classes/{classId}",
            { params: { path: { campaignId, pcId: source.id, classId: targetId } } },
          )
        : apiClient.DELETE("/api/campaigns/{campaignId}/npcs/{npcId}/classes/{classId}", {
            params: { path: { campaignId, npcId: source.id, classId: targetId } },
          });
    case "SPECIALIZES":
      return apiClient.DELETE(
        "/api/campaigns/{campaignId}/character-classes/{classId}/parents/{parentId}",
        { params: { path: { campaignId, classId: source.id, parentId: targetId } } },
      );
  }
}
