// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type Page } from "@playwright/test";
import {
  chooseFile,
  createCampaign,
  fixture,
  npc,
  pc,
  setPortrait,
  uploadImage,
  type Fixture,
} from "./imageFixtures";
import { runPendingTimers, tabTo } from "./keyboard";

// @T04 @ui scenarios of spec 012, run on the production build:
// - images/images.feature: "Esta imagen ya estaba en la campaña, subida desde la galería", "Una galería vacía",
//   "Subir varias imágenes a la vez desde la galería", "Ver una imagen de la galería en grande", "Renombrar en el
//   sitio: Enter guarda y Esc cancela", "Renombrar con el guardado pendiente y volver a abrir el campo",
//   "El diálogo nombra a quien la usa", "Gestionar la galería solo con el teclado"
// - journeys/campaign-images.feature: walkthrough cases 2, 3 and 4
// Every test creates its own campaign. The preconditions go through the API; the images are built from bytes.

const nav = (page: Page) => page.getByRole("navigation", { name: "Secciones de la campaña" });
const items = (page: Page) => page.getByTestId("gallery-item");
const names = (page: Page) => page.getByTestId("gallery-item-name");
const item = (page: Page, name: string) =>
  items(page).filter({
    has: page.getByTestId("gallery-item-name").getByText(name, { exact: true }),
  });
const dialog = (page: Page, name: string) => page.getByRole("dialog", { name });
const sheetPortrait = (page: Page) => page.getByTestId("sheet-portrait");

/** Opens the campaign (its first section) and then "Imágenes" from the navigation, without reloading. */
async function openGallery(page: Page, campaignId: string) {
  await page.goto(`/campaigns/${campaignId}/npcs`);
  await goToGallery(page);
}

async function goToGallery(page: Page) {
  await nav(page).getByRole("link", { name: "Imágenes", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Imágenes", level: 2 })).toBeVisible();
}

/** Opens the sheet of an NPC or a PC from its list, as the owner does (no reload). */
async function openSheet(page: Page, section: "PNJs" | "PJs", name: string) {
  await nav(page).getByRole("link", { name: section, exact: true }).click();
  await page.getByRole("link", { name, exact: true }).click();
  await expect(page.getByTestId(section === "PNJs" ? "npc-heading" : "pc-heading")).toHaveText(
    name,
  );
}

async function menuOf(page: Page, name: string) {
  await page.getByRole("button", { name: `Acciones de ${name}`, exact: true }).click();
}

async function openMenuAndChoose(page: Page, name: string, entry: "Renombrar" | "Eliminar") {
  await menuOf(page, name);
  // A menu that was closed may still be in the page: pick the entry of the one opened for this image.
  await page
    .getByRole("menu", { name: `Acciones de ${name}`, exact: true })
    .getByRole("menuitem", { name: entry })
    .click();
}

/** Drops the files on the upload area, as a drag from the file manager would. */
async function dropFiles(page: Page, files: Fixture[]) {
  const data = await page.evaluateHandle(
    (list) => {
      const transfer = new DataTransfer();
      for (const file of list) {
        const bytes = Uint8Array.from(atob(file.base64), (char) => char.charCodeAt(0));
        transfer.items.add(new File([bytes], file.name, { type: file.mimeType }));
      }
      return transfer;
    },
    files.map((file) => ({
      name: file.name,
      mimeType: file.mimeType,
      base64: file.buffer.toString("base64"),
    })),
  );
  await page.getByTestId("upload-area").dispatchEvent("drop", { dataTransfer: data });
}

/** The names of the gallery, which must hold exactly these (in any order). */
async function expectNames(page: Page, expected: string[]) {
  await expect
    .poll(async () => (await names(page).allTextContents()).sort())
    .toEqual([...expected].sort());
}

async function expectUsers(page: Page, name: string, text: string) {
  await expect(item(page, name).getByTestId("gallery-item-users")).toHaveText(text);
}

/** Opens a menu entry with the keyboard: the menu is open, the arrows reach the entry and Enter chooses it. */
async function chooseWithKeys(page: Page, image: string, entry: string) {
  const item = page
    .getByRole("menu", { name: `Acciones de ${image}`, exact: true })
    .getByRole("menuitem", { name: entry });
  await runPendingTimers(page);
  for (let i = 0; i < 4; i++) {
    if (await item.evaluate((node) => node === document.activeElement)) break;
    await page.keyboard.press("ArrowDown");
  }
  await expect(item).toBeFocused();
  await page.keyboard.press("Enter");
}

test("Una galería vacía (FR-011)", async ({ page, request }) => {
  const c = await createCampaign(request);
  await page.goto(`/campaigns/${c}/npcs`);
  await expect(nav(page).getByRole("link", { name: "Imágenes", exact: true })).toBeVisible();
  const links = await nav(page).getByRole("link").allTextContents();
  expect(links.indexOf("Imágenes")).toBe(links.indexOf("Relaciones") + 1);
  await goToGallery(page);
  await expect(page).toHaveURL(new RegExp(`/campaigns/${c}/images$`));
  await expect(page.getByRole("button", { name: "Subir imagen" })).toBeVisible();
  const empty = page.getByText("Aún no hay imágenes en la campaña");
  await expect(empty).toBeVisible();
  const [button, text] = [
    await page.getByRole("button", { name: "Subir imagen" }).boundingBox(),
    await empty.boundingBox(),
  ];
  expect(text!.y).toBeGreaterThan(button!.y);
});

test("Subir varias imágenes a la vez desde la galería (FR-011)", async ({ page, request }) => {
  const c = await createCampaign(request);
  await openGallery(page, c);
  await dropFiles(page, [fixture("uno.png"), fixture("dos.jpg"), fixture("mapa.pdf")]);
  await expectNames(page, ["uno", "dos"]);
  await expect(page.getByTestId("upload-error")).toHaveText(
    "mapa.pdf: Formato no admitido: usa PNG, JPEG o WebP",
  );
  await expect(items(page).filter({ hasText: "mapa" })).toHaveCount(0);
});

test("Esta imagen ya estaba en la campaña, subida desde la galería (FR-003, FR-011)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  await uploadImage(request, c, "elira.webp");
  await openGallery(page, c);
  await chooseFile(page, page, fixture("elira.webp"));
  await expect(page.getByTestId("gallery-notice")).toHaveText(
    "Esta imagen ya estaba en la campaña",
  );
  await expectNames(page, ["elira"]);
});

test("Ver una imagen de la galería en grande (FR-011)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const image = await uploadImage(request, c, "elira.webp");
  await openGallery(page, c);
  await page.getByRole("button", { name: "Ver elira en grande" }).click();
  const viewer = page.getByRole("dialog", { name: "elira" });
  await expect(viewer.getByRole("button", { name: "Cerrar" })).toBeVisible();
  await expect(viewer.getByTestId("image-viewer-image")).toHaveAttribute(
    "src",
    new RegExp(`/images/${image}/content$`),
  );
  await expect(viewer.getByRole("button", { name: "Cambiar" })).toHaveCount(0);
  await page.keyboard.press("Escape");
  await expect(page.getByRole("dialog")).toHaveCount(0);
});

test("Renombrar en el sitio: Enter guarda y Esc cancela (FR-012)", async ({ page, request }) => {
  const c = await createCampaign(request);
  await uploadImage(request, c, "elira.webp");
  await openGallery(page, c);
  await openMenuAndChoose(page, "elira", "Renombrar");
  const field = page.getByRole("textbox", { name: "Nombre de la imagen" });
  await expect(field).toHaveValue("elira");
  await expect(field).toBeFocused();
  await field.fill("Retrato de Elira");
  await page.keyboard.press("Enter");
  await expectNames(page, ["Retrato de Elira"]);

  await openMenuAndChoose(page, "Retrato de Elira", "Renombrar");
  await field.fill("otro nombre");
  await page.keyboard.press("Escape");
  await expectNames(page, ["Retrato de Elira"]);
  await expect(page.getByText("otro nombre")).toHaveCount(0);

  await openMenuAndChoose(page, "Retrato de Elira", "Renombrar");
  await field.fill("");
  await page.keyboard.press("Tab");
  await expect(field).toBeVisible();
  await expect(page.getByText("Este campo es obligatorio.")).toBeVisible();
  await field.fill("Elira vieja");
  await page.keyboard.press("Tab");
  await expectNames(page, ["Elira vieja"]);
  await expect(field).toHaveCount(0);
});

test("Renombrar con el guardado pendiente y volver a abrir el campo (FR-012)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  await uploadImage(request, c, "elira.webp");
  await openGallery(page, c);
  // The first save is held until released; the bodies of the PATCH requests are recorded as they leave.
  let release!: () => void;
  const gate = new Promise<void>((resolve) => (release = resolve));
  const bodies: string[] = [];
  await page.route("**/images/*", async (route) => {
    if (route.request().method() !== "PATCH") return route.fallback();
    bodies.push(route.request().postData() ?? "");
    if (bodies.length === 1) await gate;
    await route.continue();
  });

  const field = page.getByRole("textbox", { name: "Nombre de la imagen" });
  await openMenuAndChoose(page, "elira", "Renombrar");
  await field.fill("Retrato de Elira");
  await page.keyboard.press("Tab");
  await expect.poll(() => bodies.length).toBe(1);
  await page
    .getByRole("button", { name: /^Acciones de/ })
    .first()
    .click();
  await page.getByRole("menuitem", { name: "Renombrar" }).click();
  await expect(field).toHaveValue("Retrato de Elira");
  await field.fill("Elira final");
  await page.keyboard.press("Tab");
  release();
  await expect.poll(() => bodies.length).toBe(2);
  expect(bodies[1]).toContain("Elira final");
  expect(bodies[1]).not.toContain('"elira"');
  await expectNames(page, ["Elira final"]);
});

test("El diálogo nombra a quien la usa (FR-013)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await uploadImage(request, c, "elira.webp");
  await uploadImage(request, c, "boceto-taberna.png");
  await setPortrait(request, c, "npcs", await npc(request, c, "Elira"), elira);
  await setPortrait(request, c, "player-characters", await pc(request, c, "Kael"), elira);
  await openGallery(page, c);

  await openMenuAndChoose(page, "boceto-taberna", "Eliminar");
  const first = dialog(page, "¿Eliminar la imagen «boceto-taberna»?");
  await expect(first.getByRole("button", { name: "Eliminar" })).toBeVisible();
  await expect(first.getByRole("button", { name: "Cancelar" })).toBeVisible();
  await expect(first.getByText(/Es el retrato de/)).toHaveCount(0);
  await first.getByRole("button", { name: "Cancelar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(item(page, "boceto-taberna")).toHaveCount(1);

  await openMenuAndChoose(page, "elira", "Eliminar");
  const second = dialog(page, "¿Eliminar la imagen «elira»?");
  await expect(
    second.getByText("Es el retrato de: Elira, Kael. Se quedarán sin retrato."),
  ).toBeVisible();
  await second.getByRole("button", { name: "Cancelar" }).click();
  await expect(item(page, "elira")).toHaveCount(1);
});

test("Gestionar la galería solo con el teclado (NFR-006)", async ({ page, request }) => {
  const c = await createCampaign(request);
  await uploadImage(request, c, "elira.webp");
  await page.goto(`/campaigns/${c}/npcs`);
  // Reach the section with the keyboard: the "Imágenes" link of the navigation.
  const link = nav(page).getByRole("link", { name: "Imágenes", exact: true });
  await tabTo(page, link);
  await page.keyboard.press("Enter");
  await expect(page.getByRole("heading", { name: "Imágenes", level: 2 })).toBeVisible();

  await tabTo(page, page.getByRole("button", { name: "Subir imagen" }));
  await tabTo(page, page.getByRole("textbox", { name: "Filtrar por nombre" }));

  await tabTo(page, page.getByRole("button", { name: "Ver elira en grande" }));
  await page.keyboard.press("Enter");
  await expect(page.getByRole("dialog", { name: "elira" })).toBeVisible();
  await page.keyboard.press("Escape");
  await expect(page.getByRole("dialog")).toHaveCount(0);

  await tabTo(page, page.getByRole("button", { name: "Acciones de elira" }));
  await page.keyboard.press("Enter");
  await chooseWithKeys(page, "elira", "Renombrar");
  const field = page.getByRole("textbox", { name: "Nombre de la imagen" });
  await expect(field).toBeFocused();
  await page.keyboard.type("Retrato");
  await page.keyboard.press("Enter");
  await expectNames(page, ["Retrato"]);

  await tabTo(page, page.getByRole("button", { name: "Acciones de Retrato" }));
  await page.keyboard.press("Enter");
  await chooseWithKeys(page, "Retrato", "Eliminar");
  const confirm = dialog(page, "¿Eliminar la imagen «Retrato»?");
  await tabTo(page, confirm.getByRole("button", { name: "Eliminar" }));
  await page.keyboard.press("Enter");
  await expect(items(page)).toHaveCount(0);
});

test("Varo comparte el retrato de Elira y luego lo pierde (walkthrough 2)", async ({
  page,
  request,
}) => {
  const c = await createCampaign(request);
  const image = await uploadImage(request, c, "elira.webp");
  await setPortrait(request, c, "npcs", await npc(request, c, "Elira"), image);
  await npc(request, c, "Varo");

  await page.goto(`/campaigns/${c}/npcs`);
  await openSheet(page, "PNJs", "Varo");
  await page.getByRole("button", { name: "Poner retrato de Varo" }).click();
  const box = dialog(page, "Retrato de Varo");
  const grid = box.getByRole("list", { name: "Imágenes de la campaña" });
  await expect(grid.getByRole("button", { name: "elira", exact: true })).toBeVisible();
  await box.getByRole("textbox", { name: "Filtrar por nombre" }).fill("eli");
  await grid.getByRole("button", { name: "elira", exact: true }).click();
  await expect(box).toHaveCount(0);
  await expect(sheetPortrait(page).getByTestId("portrait-image")).toHaveAttribute(
    "src",
    new RegExp(`/images/${image}/content$`),
  );

  await goToGallery(page);
  await expectUsers(page, "elira", "Usada por: Elira, Varo");
  await item(page, "elira").getByRole("link", { name: "Varo" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Varo");
  await page.getByRole("button", { name: "Ver retrato de Varo" }).click();
  await page.getByRole("button", { name: "Cambiar" }).click();
  const change = dialog(page, "Retrato de Varo");
  await expect(
    change.getByTestId("portrait-current").getByTestId("portrait-image"),
  ).toHaveAttribute("src", new RegExp(`/images/${image}/content$`));
  await change.getByRole("button", { name: "Quitar retrato" }).click();
  await expect(change).toHaveCount(0);
  await expect(sheetPortrait(page).getByTestId("portrait-slot")).toBeVisible();

  await openSheet(page, "PNJs", "Elira");
  await expect(sheetPortrait(page).getByTestId("portrait-image")).toHaveAttribute(
    "src",
    new RegExp(`/images/${image}/content$`),
  );
  await goToGallery(page);
  await expectUsers(page, "elira", "Usada por: Elira");
});

test("El mismo fichero dos veces, y un PDF (walkthrough 3)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const image = await uploadImage(request, c, "elira.webp");
  await setPortrait(request, c, "npcs", await npc(request, c, "Elira"), image);
  await pc(request, c, "Kael");

  await page.goto(`/campaigns/${c}/npcs`);
  await openSheet(page, "PJs", "Kael");
  await page.getByRole("button", { name: "Poner retrato de Kael" }).click();
  await chooseFile(page, dialog(page, "Retrato de Kael"), fixture("elira.webp"));
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(sheetPortrait(page).getByTestId("portrait-notice")).toHaveText(
    "Esta imagen ya estaba en la campaña",
  );
  await expect(sheetPortrait(page).getByTestId("portrait-image")).toHaveAttribute(
    "src",
    new RegExp(`/images/${image}/content$`),
  );

  await goToGallery(page);
  await expectNames(page, ["elira"]);
  await expectUsers(page, "elira", "Usada por: Elira, Kael");
  await chooseFile(page, page, fixture("mapa.pdf"));
  await expect(page.getByText("Formato no admitido: usa PNG, JPEG o WebP")).toBeVisible();
  await expectNames(page, ["elira"]);
});

test("Limpio la galería (walkthrough 4)", async ({ page, request }) => {
  const c = await createCampaign(request);
  const elira = await uploadImage(request, c, "elira.webp");
  await uploadImage(request, c, "boceto-taberna.png");
  await setPortrait(request, c, "npcs", await npc(request, c, "Elira"), elira);
  await setPortrait(request, c, "player-characters", await pc(request, c, "Kael"), elira);

  await page.goto(`/campaigns/${c}/npcs`);
  await openSheet(page, "PNJs", "Elira");
  await expect(sheetPortrait(page).getByTestId("portrait-image")).toBeVisible();
  await goToGallery(page);
  await expectUsers(page, "boceto-taberna", "Sin usar");

  await openMenuAndChoose(page, "boceto-taberna", "Eliminar");
  await dialog(page, "¿Eliminar la imagen «boceto-taberna»?")
    .getByRole("button", { name: "Eliminar" })
    .click();
  await expectNames(page, ["elira"]);

  await openMenuAndChoose(page, "elira", "Eliminar");
  const confirm = page.getByRole("dialog");
  await expect(
    confirm.getByText("Es el retrato de: Elira, Kael. Se quedarán sin retrato."),
  ).toBeVisible();
  await confirm.getByRole("button", { name: "Eliminar" }).click();
  await expect(items(page)).toHaveCount(0);

  await openSheet(page, "PNJs", "Elira");
  await expect(sheetPortrait(page).getByTestId("portrait-slot")).toBeVisible();
  await expect(sheetPortrait(page).getByTestId("portrait-image")).toHaveCount(0);
  await openSheet(page, "PJs", "Kael");
  await expect(sheetPortrait(page).getByTestId("portrait-slot")).toBeVisible();
  await expect(sheetPortrait(page).getByTestId("portrait-image")).toHaveCount(0);
});
