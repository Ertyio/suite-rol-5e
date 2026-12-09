// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { fixture, post, put, uploadImage } from "./imageFixtures";
import { readZip, writeZip } from "./zip";

// Shared by the e2e spec of spec 013 (portability.spec.ts): the "mundo de ejemplo" of the acceptance features
// (tests/acceptance .../ExampleWorldSteps.kt) built through the API, and the packages the scenarios import.

export interface ExampleWorld {
  campaignId: string;
  /** Campaign name, unique per test: "La Costa Rota <uuid>". */
  name: string;
  /** Name the import gives the copy: `<name> (importada)`. */
  importedName: string;
  elira: string;
  varo: string;
  kael: string;
  gremio: string;
}

async function patch(
  request: APIRequestContext,
  campaignId: string,
  path: string,
  data: Record<string, unknown>,
) {
  const response = await request.patch(`/api/campaigns/${campaignId}/${path}`, { data });
  expect(response.status()).toBe(200);
}

/** The campaign "La Costa Rota <uuid>" with one of every kind of data the export carries. */
export async function exampleWorld(request: APIRequestContext): Promise<ExampleWorld> {
  const name = `La Costa Rota ${randomUUID()}`;
  const created = await request.post("/api/campaigns", {
    data: { name, description: "Una costa de naufragios y gremios." },
  });
  expect(created.status()).toBe(201);
  const campaignId = (await created.json()).id as string;

  const puerto = await post(request, campaignId, "locations", { name: "Puerto Gris" });
  await patch(request, campaignId, `locations/${puerto}`, {
    types: ["puerto"],
    description: "Puerto de pescadores y contrabandistas.",
    secret: "El faro oculta un alijo.",
  });
  await post(request, campaignId, "locations", { name: "Faro Viejo", parentId: puerto });
  const gremio = await post(request, campaignId, "organizations", { name: "Gremio de Mercaderes" });
  await patch(request, campaignId, `organizations/${gremio}`, {
    types: ["gremio"],
    description: "Controla el comercio del puerto.",
    secret: "Paga a la guardia.",
  });
  const herrero = await post(request, campaignId, "character-classes", { name: "Herrero" });
  const eliraImage = await uploadImage(request, campaignId, "elira.png");
  await uploadImage(request, campaignId, "boceto.png");

  const varo = await post(request, campaignId, "npcs", { name: "Varo" });
  await patch(request, campaignId, `npcs/${varo}`, { description: "Hermano de Elira." });
  const elira = await post(request, campaignId, "npcs", { name: "Elira" });
  await patch(request, campaignId, `npcs/${elira}`, {
    description: `Vive en @[Puerto Gris](entity:${puerto}).`,
    motivations: "Quiere reabrir la forja.",
    secret: "Debe dinero al Gremio.",
    roles: ["herrera"],
    partyStance: "ALLY",
    narrativeStatus: "ALIVE",
  });
  const kael = await post(request, campaignId, "player-characters", { name: "Kael" });
  await patch(request, campaignId, `player-characters/${kael}`, {
    player: "Marta",
    roles: ["pícaro"],
    description: "Un pícaro del puerto.",
    bonds: "Le debe la vida a Varo.",
  });
  const lys = await post(request, campaignId, "player-characters", { name: "Lys" });
  await patch(request, campaignId, `player-characters/${lys}`, { active: false });

  await put(request, campaignId, `npcs/${elira}/portrait`, { imageId: eliraImage });
  await put(request, campaignId, `npcs/${elira}/frequented-locations/${puerto}`);
  await put(request, campaignId, `organizations/${gremio}/members/${elira}`);
  await put(request, campaignId, `organizations/${gremio}/members/${kael}`);
  await put(request, campaignId, `organizations/${gremio}/locations/${puerto}`);
  await put(request, campaignId, `npcs/${elira}/classes/${herrero}`);
  await put(request, campaignId, `player-characters/${kael}/frequented-locations/${puerto}`);
  await put(request, campaignId, `npcs/${varo}/attitudes/${kael}`, {
    value: "TRUSTS",
    note: "Le debe un favor.",
  });

  await put(request, campaignId, `common-knowledge/blocks/${gremio}`, {
    text: "Comercian con sal y especias.",
  });
  await put(request, campaignId, `common-knowledge/blocks/${herrero}`, {
    text: "Conocen el hierro y el fuego.",
  });
  const copy = await request.post(`/api/campaigns/${campaignId}/common-knowledge/copies`, {
    data: { sourceId: gremio, pcIds: [kael] },
  });
  expect(copy.status()).toBe(200);

  await post(request, campaignId, "relations", {
    sourceId: elira,
    targetId: varo,
    label: "hermana de",
  });
  return { campaignId, name, importedName: `${name} (importada)`, elira, varo, kael, gremio };
}

/** The package the export route builds for a campaign, as the zip bytes. */
export async function exportedPackage(request: APIRequestContext, campaignId: string) {
  const response = await request.get(`/api/campaigns/${campaignId}/export`);
  expect(response.status()).toBe(200);
  return await response.body();
}

/** A package with some files replaced or added (`Campaña.md` keeps the campaign name of the original). */
export function editedPackage(
  original: Buffer,
  edit: (files: Map<string, string>) => void,
): Buffer {
  const files = readZip(original);
  const texts = new Map<string, string>();
  const binaries = new Map<string, Buffer>();
  for (const [path, bytes] of files) {
    if (path.endsWith(".md") || path.endsWith(".json")) texts.set(path, bytes.toString("utf8"));
    else binaries.set(path, bytes);
  }
  edit(texts);
  const out = new Map<string, Buffer>(binaries);
  for (const [path, text] of texts) out.set(path, Buffer.from(text, "utf8"));
  return writeZip(out);
}

/** A file to hand to a file chooser or an `<input type="file">`. */
export function zipFile(name: string, buffer: Buffer) {
  return { name, mimeType: "application/zip", buffer };
}

export { fixture };
