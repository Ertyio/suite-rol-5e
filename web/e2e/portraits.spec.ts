// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { deflateSync } from "node:zlib";

// @T03 @ui scenarios of spec 012, run on the production build:
// - images/portraits.feature: every `@ui` scenario (FR-005 to FR-010, NFR-006)
// - images/images.feature "El error de formato se muestra en el diálogo" (FR-002) and "Esta imagen ya estaba en
//   la campaña" (FR-003)
// - journeys/campaign-images.feature "Elira recibe su retrato" (walkthrough case 1)
// Every test creates its own campaign. The preconditions go through the API; the images are built from bytes here
// (valid PNG and WebP that the browser decodes), never committed as files.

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
function png(width: number, height: number, [r, g, b]: [number, number, number]): Buffer {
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
const WEBP = Buffer.from("UklGRiIAAABXRUJQVlA4IBYAAAAwAQCdASoBAAEADsD+JaQAA3AAAAAA", "base64");

interface Fixture {
  name: string;
  mimeType: string;
  buffer: Buffer;
}

/** The file called `name`: the same name always gives the same bytes. `wide` gives a 300x200 image. */
function fixture(name: string, { wide = false }: { wide?: boolean } = {}): Fixture {
  if (name.endsWith(".pdf"))
    return { name, mimeType: "application/pdf", buffer: Buffer.from("%PDF-1.4\n%fake\n") };
  if (name === "elira.webp" && wide)
    return { name, mimeType: "image/png", buffer: png(300, 200, [200, 60, 60]) };
  if (name === "elira.webp") return { name, mimeType: "image/webp", buffer: WEBP };
  const colours: Record<string, [number, number, number]> = {
    "boceto-taberna.png": [60, 120, 200],
    "cafe.png": [60, 200, 120],
  };
  return { name, mimeType: "image/png", buffer: png(4, 4, colours[name] ?? [10, 10, 10]) };
}

// --- API preconditions -----------------------------------------------------------------------------------------

async function createCampaign(request: APIRequestContext) {
  const created = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

async function post(
  request: APIRequestContext,
  campaignId: string,
  resource: string,
  data: Record<string, unknown>,
) {
  const created = await request.post(`/api/campaigns/${campaignId}/${resource}`, { data });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

const npc = (r: APIRequestContext, c: string, name: string) => post(r, c, "npcs", { name });
const pc = (r: APIRequestContext, c: string, name: string) =>
  post(r, c, "player-characters", { name });
const place = (r: APIRequestContext, c: string, name: string) => post(r, c, "locations", { name });

async function put(request: APIRequestContext, campaignId: string, path: string, data?: object) {
  const response = await request.put(`/api/campaigns/${campaignId}/${path}`, data ? { data } : {});
  expect(response.ok()).toBe(true);
}

const frequents = (r: APIRequestContext, c: string, npcId: string, locationId: string) =>
  put(r, c, `npcs/${npcId}/frequented-locations/${locationId}`);
const knows = (r: APIRequestContext, c: string, pcId: string, locationId: string) =>
  put(r, c, `player-characters/${pcId}/frequented-locations/${locationId}`);

async function uploadImage(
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

async function setPortrait(
  request: APIRequestContext,
  campaignId: string,
  kind: "npcs" | "player-characters",
  entityId: string,
  imageId: string,
) {
  await put(request, campaignId, `${kind}/${entityId}/portrait`, { imageId });
}

async function portraitOf(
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

// --- UI helpers ------------------------------------------------------------------------------------------------

const imageSrc = (id: string) => new RegExp(`/images/${id}/content$`);

/** Opens the sheet of an NPC from the list, as the owner does (no reload). */
async function openNpc(page: Page, campaignId: string, name: string) {
  await page.goto(`/campaigns/${campaignId}/npcs`);
  await page.getByRole("link", { name }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText(name);
}

const sheetPortrait = (page: Page) => page.getByTestId("sheet-portrait");
const portraitImage = (scope: Locator) => scope.getByTestId("portrait-image");
const portraitSlot = (scope: Locator) => scope.getByTestId("portrait-slot");
const dialog = (page: Page, name: string) => page.getByRole("dialog", { name });

async function expectSquare(target: Locator, size: number) {
  await expect
    .poll(async () => {
      const box = await target.boundingBox();
      return box ? [Math.round(box.width), Math.round(box.height)] : null;
    })
    .toEqual([size, size]);
}

/** The browser decoded the picture. */
async function expectDecoded(image: Locator) {
  await expect
    .poll(() => image.evaluate((node) => (node as HTMLImageElement).naturalWidth))
    .toBeGreaterThan(0);
}

/** The portrait is drawn before (to the left of) the text of the same row. */
async function expectBefore(portrait: Locator, text: Locator) {
  const [a, b] = [await portrait.boundingBox(), await text.boundingBox()];
  expect(a).not.toBeNull();
  expect(b).not.toBeNull();
  expect(a!.x + a!.width).toBeLessThanOrEqual(b!.x + 1);
}

async function chooseFile(page: Page, scope: Locator, file: Fixture) {
  const chooser = page.waitForEvent("filechooser");
  await scope.getByRole("button", { name: "Subir imagen" }).click();
  await (await chooser).setFiles(file);
}

/**
 * Moves the focus to `target` with Tab presses only (Shift+Tab if it lies before the focus), checking after each press;
 * bounded, so an unreachable control fails the test.
 */
async function tabTo(page: Page, target: Locator, max = 80) {
  const focused = () => target.evaluate((node) => node === document.activeElement);
  for (const key of ["Tab", "Shift+Tab"]) {
    for (let i = 0; i < max; i++) {
      if (await focused()) return expect(target).toBeFocused();
      await page.keyboard.press(key);
    }
  }
  await expect(target).toBeFocused();
}

const group = (page: Page, title: string): Locator =>
  page.getByRole("region", { name: title, exact: true });

// --- Scenarios -------------------------------------------------------------------------------------------------

test("El retrato en la ficha, el listado y los grupos (FR-005, FR-010)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  const image = await uploadImage(request, c, "elira.webp");
  const puerto = await place(request, c, "Puerto Gris");
  const elira = await npc(request, c, "Elira");
  const kael = await pc(request, c, "Kael");
  await setPortrait(request, c, "npcs", elira, image);
  await setPortrait(request, c, "player-characters", kael, image);
  await frequents(request, c, elira, puerto);
  await knows(request, c, kael, puerto);

  await openNpc(page, c, "Elira");
  const portrait = portraitImage(sheetPortrait(page));
  await expect(portrait).toHaveAttribute("src", imageSrc(image));
  await expectDecoded(portrait);
  await expectSquare(sheetPortrait(page).getByTestId("portrait"), 96);
  await expectBefore(portrait, page.getByTestId("npc-heading"));

  await page.getByRole("link", { name: "PNJs", exact: true }).click();
  const npcRow = page.getByTestId("npc-list").getByRole("listitem").filter({ hasText: "Elira" });
  await expectSquare(npcRow.getByTestId("portrait"), 28);
  await expect(portraitImage(npcRow)).toHaveAttribute("loading", "lazy");
  await expectBefore(portraitImage(npcRow), npcRow.getByText("Elira"));

  await page.getByRole("link", { name: "PJs", exact: true }).click();
  const pcRow = page
    .getByTestId("pc-list-active")
    .getByRole("listitem")
    .filter({ hasText: "Kael" });
  await expectSquare(pcRow.getByTestId("portrait"), 28);
  await expectBefore(portraitImage(pcRow), pcRow.getByText("Kael"));

  await page.getByRole("link", { name: "Ubicaciones", exact: true }).click();
  await page.getByRole("treeitem", { name: "Puerto Gris" }).click();
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  const npcs = group(page, "PNJs que la frecuentan")
    .getByRole("listitem")
    .filter({ hasText: "Elira" });
  await expectSquare(npcs.getByTestId("portrait"), 20);
  await expect(portraitImage(npcs)).toHaveAttribute("loading", "lazy");
  await expectBefore(portraitImage(npcs), npcs.getByRole("link", { name: "Elira" }));
  const pcs = group(page, "PJs que la conocen").getByRole("listitem").filter({ hasText: "Kael" });
  await expectSquare(pcs.getByTestId("portrait"), 20);
  await expectBefore(portraitImage(pcs), pcs.getByRole("link", { name: "Kael" }));
});

test("Una imagen que no es cuadrada se ve centrada y recortada (FR-005)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  const image = await uploadImage(request, c, "elira.webp", { wide: true });
  await setPortrait(request, c, "npcs", await npc(request, c, "Elira"), image);

  await openNpc(page, c, "Elira");
  const portrait = portraitImage(sheetPortrait(page));
  await expectDecoded(portrait);
  const natural = await portrait.evaluate((node) => ({
    w: (node as HTMLImageElement).naturalWidth,
    h: (node as HTMLImageElement).naturalHeight,
  }));
  expect(natural).toEqual({ w: 300, h: 200 });
  // Drawn as a 96 px square, covering it and centred: the 3:2 picture is cropped, not squeezed.
  await expectSquare(portrait, 96);
  await expect(portrait).toHaveCSS("object-fit", "cover");
  const position = await portrait.evaluate((node) => getComputedStyle(node).objectPosition);
  expect(position).toBe("50% 50%");
});

test("Sin retrato se ve el hueco, también en PNJs (FR-005)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  const elira = await npc(request, c, "Elira");
  const kael = await pc(request, c, "Kael");
  await frequents(request, c, elira, puerto);

  await openNpc(page, c, "Elira");
  await expect(portraitSlot(sheetPortrait(page))).toBeVisible();
  await expectSquare(portraitSlot(sheetPortrait(page)), 96);

  await page.getByRole("link", { name: "PNJs", exact: true }).click();
  const row = page.getByTestId("npc-list").getByRole("listitem").filter({ hasText: "Elira" });
  await expectSquare(portraitSlot(row), 28);
  await expectBefore(portraitSlot(row), row.getByText("Elira"));

  await page.goto(`/campaigns/${c}/player-characters/${kael}`);
  await expect(page.getByTestId("pc-heading")).toHaveText("Kael");
  await expect(portraitSlot(sheetPortrait(page))).toBeVisible();

  await page.getByRole("link", { name: "Ubicaciones", exact: true }).click();
  await page.getByRole("treeitem", { name: "Puerto Gris" }).click();
  const entry = group(page, "PNJs que la frecuentan")
    .getByRole("listitem")
    .filter({ hasText: "Elira" });
  await expectSquare(portraitSlot(entry), 20);
  await expectBefore(portraitSlot(entry), entry.getByRole("link", { name: "Elira" }));
});

test("Elegir un retrato de las imágenes de la campaña (FR-006)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await uploadImage(request, c, "elira.webp");
  await uploadImage(request, c, "boceto-taberna.png");
  const varo = await npc(request, c, "Varo");

  await openNpc(page, c, "Varo");
  await page.getByRole("button", { name: "Poner retrato de Varo" }).click();
  const box = dialog(page, "Retrato de Varo");
  await expect(box.getByRole("button", { name: "Subir imagen" })).toBeVisible();
  await expect(box.getByText("o arrastra un fichero aquí")).toBeVisible();
  const grid = box.getByRole("list", { name: "Imágenes de la campaña" });
  await expect(grid.getByRole("button")).toHaveText(["boceto-taberna", "elira"]);
  await expect(box.getByRole("textbox", { name: "Filtrar por nombre" })).toBeVisible();

  await grid.getByRole("button", { name: "elira", exact: true }).click();
  await expect(box).toHaveCount(0);
  const portrait = portraitImage(sheetPortrait(page));
  await expect(portrait).toHaveAttribute("src", imageSrc(elira));
  await expectDecoded(portrait);
  await expect.poll(() => portraitOf(request, c, "npcs", varo)).toBe(elira);
});

test("Filtrar por nombre ignora mayúsculas y tildes (FR-006)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const cafe = await uploadImage(request, c, "cafe.png");
  const renamed = await request.patch(`/api/campaigns/${c}/images/${cafe}`, {
    data: { name: "Café del Puerto" },
  });
  expect(renamed.status()).toBe(200);
  await uploadImage(request, c, "elira.webp");
  await npc(request, c, "Varo");

  await openNpc(page, c, "Varo");
  await page.getByRole("button", { name: "Poner retrato de Varo" }).click();
  const box = dialog(page, "Retrato de Varo");
  const grid = box.getByRole("list", { name: "Imágenes de la campaña" });
  const filter = box.getByRole("textbox", { name: "Filtrar por nombre" });
  await expect(grid.getByRole("button")).toHaveCount(2);

  await filter.fill("CAFE");
  await expect(grid.getByRole("button")).toHaveText(["Café del Puerto"]);
  await filter.fill("ÉLI");
  await expect(grid.getByRole("button")).toHaveText(["elira"]);
});

test("Con retrato, el diálogo ofrece Quitar retrato (FR-008, FR-009)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  const elira = await uploadImage(request, c, "elira.webp");
  const boceto = await uploadImage(request, c, "boceto-taberna.png");
  const eliraNpc = await npc(request, c, "Elira");
  const varo = await npc(request, c, "Varo");
  await setPortrait(request, c, "npcs", eliraNpc, elira);
  await setPortrait(request, c, "npcs", varo, elira);

  await openNpc(page, c, "Elira");
  await page.getByRole("button", { name: "Ver retrato de Elira" }).click();
  await page.getByRole("button", { name: "Cambiar" }).click();
  const box = dialog(page, "Retrato de Elira");
  await expect(portraitImage(box.getByTestId("portrait-current"))).toHaveAttribute(
    "src",
    imageSrc(elira),
  );
  await expect(box.getByRole("button", { name: "Quitar retrato" })).toBeVisible();

  await box.getByRole("button", { name: "boceto-taberna", exact: true }).click();
  await expect(portraitImage(sheetPortrait(page))).toHaveAttribute("src", imageSrc(boceto));

  await page.getByRole("button", { name: "Ver retrato de Elira" }).click();
  await page.getByRole("button", { name: "Cambiar" }).click();
  await dialog(page, "Retrato de Elira").getByRole("button", { name: "Quitar retrato" }).click();
  await expect(dialog(page, "Retrato de Elira")).toHaveCount(0);
  await expect(portraitSlot(sheetPortrait(page))).toBeVisible();
  await expect.poll(() => portraitOf(request, c, "npcs", eliraNpc)).toBeNull();
  // Only that entity: Varo keeps it, and the image stays in the campaign.
  await expect.poll(() => portraitOf(request, c, "npcs", varo)).toBe(elira);
  const images = await (await request.get(`/api/campaigns/${c}/images`)).json();
  expect(images.map((image: { name: string }) => image.name).sort()).toEqual([
    "boceto-taberna",
    "elira",
  ]);
  await page.getByRole("button", { name: "Poner retrato de Elira" }).click();
  await expect(
    dialog(page, "Retrato de Elira")
      .getByRole("list", { name: "Imágenes de la campaña" })
      .getByRole("button"),
  ).toHaveText(["boceto-taberna", "elira"]);
});

const CLOSINGS: [string, (page: Page) => Promise<void>][] = [
  ["pulso Esc", (page) => page.keyboard.press("Escape")],
  ["pulso Cerrar", (page) => page.getByRole("button", { name: "Cerrar", exact: true }).click()],
  ["pulso fuera de la imagen", (page) => page.mouse.click(5, 5)],
];

for (const [closing, close] of CLOSINGS) {
  test(`Ver el retrato en grande y cerrarlo: ${closing} (FR-007)`, async ({ page, request }) => {
    const c = await createCampaign(request);
    const image = await uploadImage(request, c, "elira.webp", { wide: true });
    await setPortrait(request, c, "npcs", await npc(request, c, "Elira"), image);

    await openNpc(page, c, "Elira");
    await page.getByRole("button", { name: "Ver retrato de Elira" }).click();
    const viewer = dialog(page, "Elira");
    await expect(viewer).toBeVisible();
    await expect(viewer.getByRole("button", { name: "Cambiar" })).toBeVisible();
    await expect(viewer.getByRole("button", { name: "Cerrar" })).toBeVisible();
    const big = viewer.getByTestId("image-viewer-image");
    await expectDecoded(big);
    // Not larger than its own size (300x200) nor than the window.
    const box = await big.boundingBox();
    const viewport = page.viewportSize();
    expect(box!.width).toBeLessThanOrEqual(300);
    expect(box!.height).toBeLessThanOrEqual(200);
    expect(box!.width).toBeLessThanOrEqual(viewport!.width);
    expect(box!.height).toBeLessThanOrEqual(viewport!.height);

    await close(page);
    await expect(viewer).toHaveCount(0);
    await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  });
}

test("Cerrar el diálogo mientras se guarda el retrato y volver a abrirlo (FR-006, FR-008, FR-010)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  const elira = await uploadImage(request, c, "elira.webp");
  const boceto = await uploadImage(request, c, "boceto-taberna.png");
  const varo = await npc(request, c, "Varo");

  await openNpc(page, c, "Varo");
  // The save is slow: the requests wait until the test lets them through, in the order they were sent.
  const held: { route: import("@playwright/test").Route; imageId: string }[] = [];
  await page.route(`**/api/campaigns/${c}/npcs/${varo}/portrait`, async (route) => {
    if (route.request().method() !== "PUT") return route.continue();
    held.push({ route, imageId: route.request().postDataJSON().imageId });
  });

  await page.getByRole("button", { name: "Poner retrato de Varo" }).click();
  await dialog(page, "Retrato de Varo").getByRole("button", { name: "elira", exact: true }).click();
  await expect(dialog(page, "Retrato de Varo")).toHaveCount(0);
  // Pressed again before the save ends: the sheet already shows the portrait being saved.
  await page.getByRole("button", { name: "Ver retrato de Varo" }).click();
  await expect(portraitImage(sheetPortrait(page))).toHaveAttribute("src", imageSrc(elira));
  await page.getByRole("button", { name: "Cambiar" }).click();
  const box = dialog(page, "Retrato de Varo");
  await expect(portraitImage(box.getByTestId("portrait-current"))).toHaveAttribute(
    "src",
    imageSrc(elira),
  );
  await expect(box.getByRole("button", { name: "Quitar retrato" })).toBeVisible();

  await box.getByRole("button", { name: "boceto-taberna", exact: true }).click();
  await expect.poll(() => held.map((entry) => entry.imageId)).toEqual([elira, boceto]);
  await expect(portraitImage(sheetPortrait(page))).toHaveAttribute("src", imageSrc(boceto));

  // Let the saves through, one after the other, as they were sent.
  for (const { route } of held) await route.fulfill({ response: await route.fetch() });
  await expect.poll(() => portraitOf(request, c, "npcs", varo)).toBe(boceto);
  await expect(portraitImage(sheetPortrait(page))).toHaveAttribute("src", imageSrc(boceto));
});

test("El error de formato se muestra en el diálogo (FR-002, FR-006)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const eliraNpc = await npc(request, c, "Elira");

  await openNpc(page, c, "Elira");
  await page.getByRole("button", { name: "Poner retrato de Elira" }).click();
  const box = dialog(page, "Retrato de Elira");
  await chooseFile(page, box, fixture("mapa.pdf"));
  await expect(box).toBeVisible();
  await expect(box).toContainText("Formato no admitido: usa PNG, JPEG o WebP");
  await expect(portraitSlot(sheetPortrait(page))).toBeVisible();
  await expect.poll(() => portraitOf(request, c, "npcs", eliraNpc)).toBeNull();
  const images = await (await request.get(`/api/campaigns/${c}/images`)).json();
  expect(images).toEqual([]);
});

test("Esta imagen ya estaba en la campaña (FR-003)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await uploadImage(request, c, "elira.webp");
  const eliraNpc = await npc(request, c, "Elira");
  const varo = await npc(request, c, "Varo");
  await setPortrait(request, c, "npcs", eliraNpc, elira);

  await openNpc(page, c, "Varo");
  await page.getByRole("button", { name: "Poner retrato de Varo" }).click();
  const box = dialog(page, "Retrato de Varo");
  await chooseFile(page, box, fixture("elira.webp"));
  await expect(box).toHaveCount(0);
  await expect(portraitImage(sheetPortrait(page))).toHaveAttribute("src", imageSrc(elira));
  await expect(sheetPortrait(page).getByText("Esta imagen ya estaba en la campaña")).toBeVisible();
  await expect.poll(() => portraitOf(request, c, "npcs", varo)).toBe(elira);
  const images = await (await request.get(`/api/campaigns/${c}/images`)).json();
  expect(images).toHaveLength(1);
});

test("Se puede soltar un fichero en el área de subida (FR-006)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const varo = await npc(request, c, "Varo");

  await openNpc(page, c, "Varo");
  await page.getByRole("button", { name: "Poner retrato de Varo" }).click();
  const box = dialog(page, "Retrato de Varo");
  const file = fixture("boceto-taberna.png");
  const transfer = await page.evaluateHandle(
    ({ base64, name, type }) => {
      const bytes = Uint8Array.from(atob(base64), (char) => char.charCodeAt(0));
      const data = new DataTransfer();
      data.items.add(new File([bytes], name, { type }));
      return data;
    },
    { base64: file.buffer.toString("base64"), name: file.name, type: file.mimeType },
  );
  await box.getByTestId("upload-area").dispatchEvent("drop", { dataTransfer: transfer });
  await expect(box).toHaveCount(0);
  const portrait = portraitImage(sheetPortrait(page));
  await expect(portrait).toBeVisible();
  await expectDecoded(portrait);
  await expect.poll(() => portraitOf(request, c, "npcs", varo)).not.toBeNull();
});

test("Poner y ver un retrato solo con el teclado (FR-006, FR-007, NFR-006)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  const elira = await uploadImage(request, c, "elira.webp");
  const eliraNpc = await npc(request, c, "Elira");

  await page.goto(`/campaigns/${c}/npcs`);
  const link = page.getByRole("link", { name: "Elira" });
  await link.focus();
  await page.keyboard.press("Enter");
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");

  await tabTo(page, page.getByRole("button", { name: "Poner retrato de Elira" }));
  await page.keyboard.press("Enter");
  const box = dialog(page, "Retrato de Elira");
  await expect(box).toBeVisible();
  await tabTo(page, box.getByRole("button", { name: "elira", exact: true }));
  await page.keyboard.press("Enter");
  await expect(box).toHaveCount(0);
  await expect.poll(() => portraitOf(request, c, "npcs", eliraNpc)).toBe(elira);

  await tabTo(page, page.getByRole("button", { name: "Ver retrato de Elira" }));
  await page.keyboard.press("Enter");
  const viewer = dialog(page, "Elira");
  await expect(viewer).toBeVisible();
  await page.keyboard.press("Escape");
  await expect(viewer).toHaveCount(0);
});

test("Elira recibe su retrato (FR-001, FR-005, FR-006, FR-007, FR-010)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  const puerto = await place(request, c, "Puerto Gris");
  const eliraNpc = await npc(request, c, "Elira");
  await npc(request, c, "Varo");
  await frequents(request, c, eliraNpc, puerto);

  // The sheet shows the empty slot next to the name; its dialog starts with no images.
  await openNpc(page, c, "Elira");
  await expect(portraitSlot(sheetPortrait(page))).toBeVisible();
  await page.getByRole("button", { name: "Poner retrato de Elira" }).click();
  const box = dialog(page, "Retrato de Elira");
  await expect(box.getByRole("button", { name: "Subir imagen" })).toBeVisible();
  await expect(box.getByText("o arrastra un fichero aquí")).toBeVisible();
  const grid = box.getByRole("list", { name: "Imágenes de la campaña" });
  await expect(grid.getByRole("listitem")).toHaveCount(0);

  await chooseFile(page, box, fixture("elira.webp"));
  await expect(box).toHaveCount(0);
  const portrait = portraitImage(sheetPortrait(page));
  await expectDecoded(portrait);

  // Every place shows it without reloading the page (in-app navigation only).
  await page.getByRole("link", { name: "PNJs", exact: true }).click();
  const list = page.getByTestId("npc-list").getByRole("listitem");
  await expect(portraitImage(list.filter({ hasText: "Elira" }))).toBeVisible();
  await expectSquare(portraitImage(list.filter({ hasText: "Elira" })), 28);
  await expect(portraitSlot(list.filter({ hasText: "Varo" }))).toBeVisible();

  await page.getByRole("link", { name: "Ubicaciones", exact: true }).click();
  await page.getByRole("treeitem", { name: "Puerto Gris" }).click();
  const entry = group(page, "PNJs que la frecuentan")
    .getByRole("listitem")
    .filter({ hasText: "Elira" });
  await expect(portraitImage(entry)).toBeVisible();
  await expectSquare(portraitImage(entry), 20);

  await page.getByRole("link", { name: "PNJs", exact: true }).click();
  await page.getByRole("link", { name: "Elira" }).click();
  await page.getByRole("button", { name: "Ver retrato de Elira" }).click();
  const viewer = dialog(page, "Elira");
  await expect(viewer.getByRole("button", { name: "Cambiar" })).toBeVisible();
  await page.keyboard.press("Escape");
  await expect(viewer).toHaveCount(0);
});
