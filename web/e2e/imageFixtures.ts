// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, type APIRequestContext, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { deflateSync } from "node:zlib";

// Shared by the e2e specs of spec 012 (portraits.spec.ts, images.spec.ts): test images built from bytes and the
// API preconditions. Nothing here is committed as a binary file.

// --- Test images -----------------------------------------------------------------------------------------------

function crc32(bytes: Buffer): number {
  let crc = 0xffffffff;
  for (const byte of bytes) {
    crc ^= byte;
    for (let bit = 0; bit < 8; bit++) crc = crc & 1 ? (crc >>> 1) ^ 0xedb88320 : crc >>> 1;
  }
  return (crc ^ 0xffffffff) >>> 0;
}

function chunk(type: string, data: Buffer): Buffer {
  const body = Buffer.concat([Buffer.from(type, "ascii"), data]);
  const head = Buffer.alloc(4);
  head.writeUInt32BE(data.length);
  const tail = Buffer.alloc(4);
  tail.writeUInt32BE(crc32(body));
  return Buffer.concat([head, body, tail]);
}

/** A valid solid-colour PNG; every colour is another content (another digest). */
export function png(width: number, height: number, [r, g, b]: [number, number, number]): Buffer {
  const header = Buffer.alloc(13);
  header.writeUInt32BE(width, 0);
  header.writeUInt32BE(height, 4);
  header[8] = 8; // bit depth
  header[9] = 2; // RGB
  const row = Buffer.concat([Buffer.from([0]), Buffer.from(Array(width).fill([r, g, b]).flat())]);
  const raw = Buffer.concat(Array(height).fill(row));
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk("IHDR", header),
    chunk("IDAT", deflateSync(raw)),
    chunk("IEND", Buffer.alloc(0)),
  ]);
}

/** A 1x1 lossy WebP. */
export const WEBP = Buffer.from(
  "UklGRiIAAABXRUJQVlA4IBYAAAAwAQCdASoBAAEADsD+JaQAA3AAAAAA",
  "base64",
);

export interface Fixture {
  name: string;
  mimeType: string;
  buffer: Buffer;
}

/** The file called `name`: the same name always gives the same bytes. `wide` gives a 300x200 image. */
export function fixture(name: string, { wide = false }: { wide?: boolean } = {}): Fixture {
  if (name.endsWith(".pdf"))
    return { name, mimeType: "application/pdf", buffer: Buffer.from("%PDF-1.4\n%fake\n") };
  if (name === "elira.webp" && wide)
    return { name, mimeType: "image/png", buffer: png(300, 200, [200, 60, 60]) };
  if (name === "elira.webp") return { name, mimeType: "image/webp", buffer: WEBP };
  const colours: Record<string, [number, number, number]> = {
    "boceto-taberna.png": [60, 120, 200],
    "cafe.png": [60, 200, 120],
  };
  const hash = [...name].reduce((sum, char) => (sum * 31 + char.charCodeAt(0)) % 251, 7);
  return {
    name,
    mimeType: "image/png",
    buffer: png(4, 4, colours[name] ?? [hash, (hash * 3) % 256, (hash * 7) % 256]),
  };
}

// --- API preconditions -----------------------------------------------------------------------------------------

export async function createCampaign(request: APIRequestContext) {
  const created = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

export async function post(
  request: APIRequestContext,
  campaignId: string,
  resource: string,
  data: Record<string, unknown>,
) {
  const created = await request.post(`/api/campaigns/${campaignId}/${resource}`, { data });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

export const npc = (r: APIRequestContext, c: string, name: string) => post(r, c, "npcs", { name });
export const pc = (r: APIRequestContext, c: string, name: string) =>
  post(r, c, "player-characters", { name });
export const place = (r: APIRequestContext, c: string, name: string) =>
  post(r, c, "locations", { name });

export async function put(
  request: APIRequestContext,
  campaignId: string,
  path: string,
  data?: object,
) {
  const response = await request.put(`/api/campaigns/${campaignId}/${path}`, data ? { data } : {});
  expect(response.ok()).toBe(true);
}

export const frequents = (r: APIRequestContext, c: string, npcId: string, locationId: string) =>
  put(r, c, `npcs/${npcId}/frequented-locations/${locationId}`);
export const knows = (r: APIRequestContext, c: string, pcId: string, locationId: string) =>
  put(r, c, `player-characters/${pcId}/frequented-locations/${locationId}`);

export async function uploadImage(
  request: APIRequestContext,
  campaignId: string,
  name: string,
  options: { wide?: boolean } = {},
) {
  const response = await request.post(`/api/campaigns/${campaignId}/images`, {
    multipart: { file: fixture(name, options) },
  });
  expect([200, 201]).toContain(response.status());
  return (await response.json()).image.id as string;
}

export async function setPortrait(
  request: APIRequestContext,
  campaignId: string,
  kind: "npcs" | "player-characters",
  entityId: string,
  imageId: string,
) {
  await put(request, campaignId, `${kind}/${entityId}/portrait`, { imageId });
}

export async function portraitOf(
  request: APIRequestContext,
  campaignId: string,
  kind: "npcs" | "player-characters",
  entityId: string,
) {
  const entity = await (
    await request.get(`/api/campaigns/${campaignId}/${kind}/${entityId}`)
  ).json();
  return (entity.portraitImageId ?? null) as string | null;
}

export async function chooseFile(page: Page, scope: Page | Locator, file: Fixture) {
  const chooser = page.waitForEvent("filechooser");
  await scope.getByRole("button", { name: "Subir imagen" }).click();
  await (await chooser).setFiles(file);
}
