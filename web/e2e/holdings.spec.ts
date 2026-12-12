// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { pickWithKeys, tabTo } from "./keyboard";
import { exportedPackage, zipFile } from "./portabilityFixtures";

// @T05 @ui scenarios of spec 016, run on the production build:
// - items/holds-and-located-in.feature: "La cantidad se escribe con coma", "El texto de una cantidad y una unidad"
//   (four rows), "El inventario del PJ", "Añadir al inventario un objeto nuevo abre el diálogo", "Quitar del
//   inventario conserva el objeto", "Cerrar el diálogo con un guardado pendiente y volver a abrirlo muestra lo
//   guardado" (two rows), "El inventario se maneja con el teclado", "Añadir un objeto desde la ubicación" and
//   "Categoría básica tiene pide cantidad y unidad"
// - journeys/objects.feature: "Los lingotes de vidriacanto", "La Aguja del Alba cambia de manos" and "El almacén del
//   puerto"
// Every test creates its own campaign with a unique name. The preconditions ("Dado que abro la campaña ... con ...")
// go through the API; the steps of the scenarios go through the interface.

async function createCampaign(request: APIRequestContext) {
  const name = `La Costa Rota ${randomUUID()}`;
  const created = await request.post("/api/campaigns", { data: { name } });
  expect(created.status()).toBe(201);
  return { campaignId: (await created.json()).id as string, name };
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

async function put(
  request: APIRequestContext,
  campaignId: string,
  resource: string,
  data?: Record<string, unknown>,
) {
  const written = await request.put(`/api/campaigns/${campaignId}/${resource}`, { data });
  expect(written.ok()).toBe(true);
}

/** "Tiene": the holder (NPC or PC) has the object, with an optional quantity (text with a point) and unit. */
const hold = (
  request: APIRequestContext,
  campaignId: string,
  itemId: string,
  holderId: string,
  quantity?: string,
  unit?: string,
) =>
  put(request, campaignId, `items/${itemId}/holders/${holderId}`, {
    quantity: quantity ?? null,
    unit: unit ?? null,
  });

const placeItem = (
  request: APIRequestContext,
  campaignId: string,
  itemId: string,
  locationId: string,
  quantity?: string,
  unit?: string,
) =>
  put(request, campaignId, `items/${itemId}/locations/${locationId}`, {
    quantity: quantity ?? null,
    unit: unit ?? null,
  });

const sheetUrl = (campaignId: string, resource: string, id: string) =>
  `/campaigns/${campaignId}/${resource}/${id}`;

const npcSheet = async (page: Page, campaignId: string, id: string) => {
  await page.goto(sheetUrl(campaignId, "npcs", id));
  await expect(page.getByTestId("npc-heading")).toBeVisible();
};
const itemSheet = async (page: Page, campaignId: string, id: string) => {
  await page.goto(sheetUrl(campaignId, "items", id));
  await expect(page.getByTestId("item-heading")).toBeVisible();
};
const locationSheet = async (page: Page, campaignId: string, id: string) => {
  await page.goto(sheetUrl(campaignId, "locations", id));
  await expect(page.getByTestId("location-heading")).toBeVisible();
};
const pcSheet = async (page: Page, campaignId: string, id: string, tab?: string) => {
  await page.goto(sheetUrl(campaignId, "player-characters", id) + (tab ? `?tab=${tab}` : ""));
  await expect(page.getByTestId("pc-heading")).toBeVisible();
};

const group = (page: Page, title: string): Locator =>
  page.getByRole("region", { name: title, exact: true });
const inventory = (page: Page) => group(page, "Inventario");
const rowOf = (scope: Locator, text: string) =>
  scope.getByRole("listitem").filter({ hasText: text });
const dialogOf = (page: Page, title: string) => page.getByRole("dialog", { name: title });

const QUANTITY_MESSAGE =
  "Escribe un número mayor que cero, con coma para los decimales (hasta 12 cifras y 6 decimales).";

/** Opens "Añadir al inventario" (or the group's "Añadir…"), types the start of a name and picks the option. */
async function addFrom(page: Page, scope: Locator, button: string, search: string, option: string) {
  await scope.getByRole("button", { name: button, exact: true }).click();
  await page.keyboard.type(search);
  await page.getByRole("option", { name: option, exact: true }).click();
}

const dialogFields = (dialog: Locator) => ({
  quantity: dialog.getByRole("textbox", { name: "Cantidad" }),
  unit: dialog.getByRole("textbox", { name: "Unidad" }),
  save: dialog.getByRole("button", { name: "Guardar" }),
});

// --- "La cantidad se escribe con coma" (FR-009, FR-010) ---

test("the quantity is written with a comma and refused with a point, zero or a long unit (FR-009)", async ({
  page,
  request,
}) => {
  // @ui @T05 "La cantidad se escribe con coma"
  const { campaignId } = await createCampaign(request);
  const tobias = await post(request, campaignId, "npcs", { name: "Tobías el mercader" });
  await post(request, campaignId, "items", { name: "lingotes de vidriacanto" });
  await npcSheet(page, campaignId, tobias);

  await addFrom(
    page,
    inventory(page),
    "Añadir al inventario",
    "lingotes",
    "lingotes de vidriacanto",
  );
  const dialog = dialogOf(page, "Tiene «lingotes de vidriacanto»");
  await expect(dialog).toBeVisible();
  const fields = dialogFields(dialog);
  await expect(fields.quantity).toBeVisible();
  await expect(fields.unit).toBeVisible();

  await fields.quantity.fill("2.5");
  await fields.save.click();
  await expect(dialog.getByText(QUANTITY_MESSAGE)).toBeVisible();
  await expect(dialog).toBeVisible();

  await fields.quantity.fill("0");
  await fields.save.click();
  await expect(dialog.getByText(QUANTITY_MESSAGE)).toBeVisible();

  await fields.quantity.fill("2,50");
  await fields.unit.fill("un cargamento muy pero que muy largo");
  await fields.save.click();
  await expect(dialog.getByText("Hasta 20 caracteres.")).toBeVisible();
  await expect(dialog.getByText(QUANTITY_MESSAGE)).toHaveCount(0);

  await fields.unit.fill("kg");
  await fields.save.click();
  await expect(dialog).toHaveCount(0);
  await expect(rowOf(inventory(page), "lingotes de vidriacanto")).toContainText(
    "lingotes de vidriacanto · 2,50 kg",
  );
  await page.reload();
  await expect(rowOf(inventory(page), "lingotes de vidriacanto")).toContainText(
    "lingotes de vidriacanto · 2,50 kg",
  );
});

for (const [quantity, unit, text] of [
  ["2,5", "kg", "mercancía · 2,5 kg"],
  ["3", "", "mercancía · 3"],
  ["", "un saco", "mercancía · un saco"],
  ["", "", "mercancía"],
] as const) {
  test(`the text of a quantity "${quantity}" and a unit "${unit}" is "${text}" (FR-010)`, async ({
    page,
    request,
  }) => {
    // @ui @T05 "El texto de una cantidad y una unidad"
    const { campaignId } = await createCampaign(request);
    const tobias = await post(request, campaignId, "npcs", { name: "Tobías el mercader" });
    await post(request, campaignId, "items", { name: "mercancía" });
    await npcSheet(page, campaignId, tobias);

    await addFrom(page, inventory(page), "Añadir al inventario", "merc", "mercancía");
    const fields = dialogFields(dialogOf(page, "Tiene «mercancía»"));
    await fields.quantity.fill(quantity);
    await fields.unit.fill(unit);
    await fields.save.click();

    // The row reads "<name><suffix>" and then its two buttons.
    await expect(rowOf(inventory(page), "mercancía")).toHaveText(`${text}Editar×`);
  });
}

// --- "El inventario del PJ" (FR-014) ---

test("the PC's inventory is a tab after 'Ubicaciones conocidas' and the NPC's block follows 'Organizaciones' (FR-014)", async ({
  page,
  request,
}) => {
  // @ui @T05 "El inventario del PJ"
  const { campaignId } = await createCampaign(request);
  const kael = await post(request, campaignId, "player-characters", { name: "Kael" });
  const elira = await post(request, campaignId, "npcs", { name: "Elira" });
  const aguja = await post(request, campaignId, "items", { name: "Aguja del Alba" });
  await hold(request, campaignId, aguja, kael, "2.5", "kg");

  await pcSheet(page, campaignId, kael);
  const tabs = page.getByRole("tablist", { name: "Secciones de la ficha del PJ" });
  const names = await tabs.getByRole("tab").allTextContents();
  expect(names.indexOf("Inventario (1)")).toBe(names.indexOf("Ubicaciones conocidas (0)") + 1);
  await tabs.getByRole("tab", { name: /^Inventario/ }).click();
  await expect(rowOf(inventory(page), "Aguja del Alba")).toContainText("Aguja del Alba · 2,5 kg");
  await expect(inventory(page).getByRole("button", { name: "Añadir al inventario" })).toBeVisible();
  await npcSheet(page, campaignId, elira);
  const titles = await page.getByRole("heading", { level: 3 }).allTextContents();
  expect(titles.indexOf("Inventario")).toBe(titles.indexOf("Organizaciones") + 1);
  await expect(page.getByText("Sin objetos en el inventario.")).toBeVisible();
  // The same title and the same action as the PC's tab.
  await expect(inventory(page).getByRole("heading", { level: 3 })).toHaveText("Inventario");
  await expect(inventory(page).getByRole("button", { name: /^Añadir/ })).toHaveText(
    "Añadir al inventario",
  );
});

// --- "Añadir al inventario un objeto nuevo abre el diálogo" (FR-015) ---

test("a new object from the selector opens the dialog, 'Cancelar' keeps the object (FR-015)", async ({
  page,
  request,
}) => {
  // @ui @T05 "Añadir al inventario un objeto nuevo abre el diálogo"
  const { campaignId } = await createCampaign(request);
  const tobias = await post(request, campaignId, "npcs", { name: "Tobías el mercader" });
  await post(request, campaignId, "items", { name: "Aguja del Alba" });
  await npcSheet(page, campaignId, tobias);

  await inventory(page).getByRole("button", { name: "Añadir al inventario" }).click();
  await page.keyboard.type("lingotes de vidriacanto");
  await page.getByRole("option", { name: "Crear objeto «lingotes de vidriacanto»" }).click();
  // The creation dialog of every selector (spec 005 FR-027), then the relation dialog at once.
  await page
    .getByRole("dialog", { name: "Nuevo objeto" })
    .getByRole("button", { name: "Crear" })
    .click();
  const dialog = dialogOf(page, "Tiene «lingotes de vidriacanto»");
  await expect(dialog).toBeVisible();
  const fields = dialogFields(dialog);
  await expect(fields.quantity).toHaveValue("");
  await expect(fields.unit).toHaveValue("");

  await dialog.getByRole("button", { name: "Cancelar" }).click();
  await expect(dialog).toHaveCount(0);
  await expect(rowOf(inventory(page), "lingotes de vidriacanto")).toHaveCount(0);
  const items = await request.get(`/api/campaigns/${campaignId}/items`);
  expect((await items.json()).map((item: { name: string }) => item.name)).toContain(
    "lingotes de vidriacanto",
  );

  await inventory(page).getByRole("button", { name: "Añadir al inventario" }).click();
  await page.keyboard.type("aguja");
  await expect(page.getByRole("option", { name: "Aguja del Alba", exact: true })).toBeVisible();
  await expect(page.getByRole("option", { name: "Crear objeto «aguja»" })).toHaveCount(0);
  await page.keyboard.press("Escape");
  await inventory(page).getByRole("button", { name: "Cancelar" }).click();

  await addFrom(page, inventory(page), "Añadir al inventario", "lingo", "lingotes de vidriacanto");
  const again = dialogFields(dialogOf(page, "Tiene «lingotes de vidriacanto»"));
  await again.quantity.fill("2,5");
  await again.unit.fill("kg");
  await again.save.click();
  await expect(rowOf(inventory(page), "lingotes de vidriacanto")).toContainText(
    "lingotes de vidriacanto · 2,5 kg",
  );

  await inventory(page).getByRole("button", { name: "Añadir al inventario" }).click();
  await page.keyboard.type("lingotes");
  await expect(page.getByRole("option", { name: "Aguja del Alba", exact: true })).toHaveCount(0);
  await expect(
    page.getByRole("option", { name: "lingotes de vidriacanto", exact: true }),
  ).toHaveCount(0);
});

// --- "Quitar del inventario conserva el objeto" (FR-015) ---

test("removing from the inventory asks first and keeps the object (FR-015)", async ({
  page,
  request,
}) => {
  // @ui @T05 "Quitar del inventario conserva el objeto"
  const { campaignId } = await createCampaign(request);
  const elira = await post(request, campaignId, "npcs", { name: "Elira" });
  const lingotes = await post(request, campaignId, "items", { name: "Lingotes de vidriacanto" });
  await hold(request, campaignId, lingotes, elira);
  await npcSheet(page, campaignId, elira);

  const remove = inventory(page).getByRole("button", { name: "Quitar Lingotes de vidriacanto" });
  await expect(remove).toHaveText("×");
  await remove.click();
  const dialog = dialogOf(page, "¿Quitar «Lingotes de vidriacanto» del inventario de Elira?");
  await expect(dialog).toBeVisible();
  await dialog.getByRole("button", { name: "Cancelar" }).click();
  await expect(rowOf(inventory(page), "Lingotes de vidriacanto")).toBeVisible();

  await remove.click();
  await dialog.getByRole("button", { name: "Quitar", exact: true }).click();
  await expect(rowOf(inventory(page), "Lingotes de vidriacanto")).toHaveCount(0);
  await expect(page.getByText("Sin objetos en el inventario.")).toBeVisible();
  const items = await request.get(`/api/campaigns/${campaignId}/items`);
  expect((await items.json()).map((item: { name: string }) => item.name)).toContain(
    "Lingotes de vidriacanto",
  );
});

// --- "Cerrar el diálogo con un guardado pendiente y volver a abrirlo muestra lo guardado" (FR-015) ---

for (const [first, firstApi, second] of [
  ["4", "4", "piezas"],
  ["0,75", "0.75", "barras"],
] as const) {
  test(`closing the dialog with a pending save and reopening it shows what was saved: ${first} (FR-015)`, async ({
    page,
    request,
  }) => {
    // @ui @T05 "Cerrar el diálogo con un guardado pendiente y volver a abrirlo muestra lo guardado"
    const { campaignId } = await createCampaign(request);
    const elira = await post(request, campaignId, "npcs", { name: "Elira" });
    const lingotes = await post(request, campaignId, "items", { name: "Lingotes de vidriacanto" });
    await hold(request, campaignId, lingotes, elira, "2.5", "kg");
    await npcSheet(page, campaignId, elira);

    // The first save waits, so the dialog is closed before it ends.
    let release: () => void = () => undefined;
    const gate = new Promise<void>((resolve) => (release = resolve));
    await page.route("**/holders/**", async (route) => {
      if (route.request().method() === "PUT") await gate;
      await route.continue();
    });
    const edit = inventory(page).getByRole("button", { name: "Editar Lingotes de vidriacanto" });
    await edit.click();
    const dialog = dialogOf(page, "Tiene «Lingotes de vidriacanto»");
    const fields = dialogFields(dialog);
    await expect(fields.quantity).toHaveValue("2,5");
    await fields.quantity.fill(first);
    await fields.save.click();
    await page.keyboard.press("Escape");
    await expect(dialog).toHaveCount(0);

    await edit.click();
    release();
    await expect(fields.quantity).toHaveValue(first);

    await page.unroute("**/holders/**");
    await fields.unit.fill(second);
    const sent = page.waitForRequest((r) => r.method() === "PUT" && r.url().includes("/holders/"));
    await fields.save.click();
    expect((await sent).postDataJSON()).toEqual({ quantity: firstApi, unit: second });
    await expect(rowOf(inventory(page), "Lingotes de vidriacanto")).toContainText(
      `Lingotes de vidriacanto · ${first} ${second}`,
    );
  });
}

// --- "El inventario se maneja con el teclado" (FR-015, NFR-005) ---

test("the inventory is used with the keyboard only (FR-015, NFR-005)", async ({
  page,
  request,
}) => {
  // @ui @T05 "El inventario se maneja con el teclado"
  const { campaignId } = await createCampaign(request);
  const tobias = await post(request, campaignId, "npcs", { name: "Tobías el mercader" });
  await post(request, campaignId, "items", { name: "Aguja del Alba" });
  await npcSheet(page, campaignId, tobias);

  const add = inventory(page).getByRole("button", { name: "Añadir al inventario" });
  await tabTo(page, add);
  await page.keyboard.press("Enter");
  await pickWithKeys(page, page.getByRole("combobox", { name: "Objeto" }), "Aguja", {
    alreadyOpen: true,
    keepsValue: false,
  });
  const dialog = dialogOf(page, "Tiene «Aguja del Alba»");
  const fields = dialogFields(dialog);
  await expect(fields.quantity).toBeFocused();

  await page.keyboard.type("3");
  await page.keyboard.press("Tab");
  await expect(fields.unit).toBeFocused();
  await page.keyboard.type("piezas");
  await tabTo(page, fields.save);
  await page.keyboard.press("Enter");
  await expect(dialog).toHaveCount(0);
  await expect(rowOf(inventory(page), "Aguja del Alba")).toContainText("Aguja del Alba · 3 piezas");

  const edit = inventory(page).getByRole("button", { name: "Editar Aguja del Alba" });
  await tabTo(page, edit);
  await page.keyboard.press("Enter");
  await expect(fields.quantity).toHaveValue("3");
  await expect(fields.unit).toHaveValue("piezas");
  await page.keyboard.press("Escape");
  await expect(dialog).toHaveCount(0);
  await expect(edit).toBeFocused();
});

// --- "Añadir un objeto desde la ubicación" (FR-013, FR-016) ---

test("an object is added from the location and shown with the contained locations (FR-013, FR-016)", async ({
  page,
  request,
}) => {
  // @ui @T05 "Añadir un objeto desde la ubicación"
  const { campaignId } = await createCampaign(request);
  const puerto = await post(request, campaignId, "locations", { name: "Puerto Gris" });
  const almacen = await post(request, campaignId, "locations", {
    name: "Almacén del puerto",
    parentId: puerto,
  });
  await post(request, campaignId, "items", { name: "Aguja del Alba" });
  await locationSheet(page, campaignId, almacen);

  const titles = await page.getByRole("heading", { level: 3 }).allTextContents();
  expect(titles.indexOf("Objetos")).toBe(titles.indexOf("PNJs que la frecuentan") + 1);
  const objects = group(page, "Objetos");
  await expect(page.getByText("No hay objetos en esta ubicación.")).toBeVisible();

  await objects.getByRole("button", { name: "Añadir…" }).click();
  await page.keyboard.type("cuerno de bruma");
  await page.getByRole("option", { name: "Crear objeto «cuerno de bruma»" }).click();
  await page
    .getByRole("dialog", { name: "Nuevo objeto" })
    .getByRole("button", { name: "Crear" })
    .click();
  const dialog = dialogOf(page, "«cuerno de bruma» está aquí");
  await expect(dialog).toBeVisible();
  const fields = dialogFields(dialog);
  await expect(fields.quantity).toHaveValue("");
  await expect(fields.unit).toHaveValue("");
  await fields.quantity.fill("3");
  await fields.save.click();
  await expect(rowOf(objects, "cuerno de bruma")).toContainText("cuerno de bruma · 3");

  await addFrom(page, objects, "Añadir…", "Aguja", "Aguja del Alba");
  await dialogFields(dialogOf(page, "«Aguja del Alba» está aquí")).save.click();
  await expect(rowOf(objects, "Aguja del Alba")).toBeVisible();

  await objects.getByRole("button", { name: "Editar cuerno de bruma" }).click();
  await expect(dialogFields(dialog).quantity).toHaveValue("3");
  await dialog.getByRole("button", { name: "Cancelar" }).click();

  await locationSheet(page, campaignId, puerto);
  await expect(rowOf(group(page, "Objetos"), "cuerno de bruma")).toHaveCount(0);
  await page.getByRole("checkbox", { name: "Incluir las ubicaciones contenidas" }).first().check();
  const contained = group(page, "Objetos");
  await expect(rowOf(contained, "cuerno de bruma")).toContainText("cuerno de bruma · 3");
  await expect(rowOf(contained, "cuerno de bruma")).toContainText("en Almacén del puerto");
  await expect(rowOf(contained, "Aguja del Alba")).toContainText("en Almacén del puerto");
  await expect(rowOf(contained, "Aguja del Alba")).not.toContainText("·");
});

// --- "Categoría básica tiene pide cantidad y unidad" (FR-018) ---

async function openSection(page: Page, campaignId: string, search = "") {
  await page.goto(`/campaigns/${campaignId}/relations${search}`);
  await expect(page.getByRole("heading", { name: "Relaciones", level: 2 })).toBeVisible();
}

/** Opens a selector (`Entidad`, `Desde`...) and picks the option that starts with `name`. */
async function pick(page: Page, scope: Page | Locator, field: string, name: string) {
  await scope.getByRole("combobox", { name: field, exact: true }).click();
  const option = page
    .getByRole("option")
    .filter({ hasText: new RegExp(`^${name}`) })
    .first();
  await expect(option).toBeVisible();
  await option.click();
}

const relationRow = (page: Page, title: string): Locator =>
  page.locator(`[data-testid="relation-row"][data-title="${title}"]`);
const chip = (scope: Locator) => scope.getByTestId("typed-chip");
const basic = (dialog: Locator, name: string) => dialog.getByRole("button", { name, exact: true });

test("the basic category 'tiene' asks the quantity and the unit (FR-018)", async ({
  page,
  request,
}) => {
  // @ui @T05 "Categoría básica tiene pide cantidad y unidad"
  const { campaignId } = await createCampaign(request);
  await post(request, campaignId, "npcs", { name: "Elira" });
  await post(request, campaignId, "items", { name: "Aguja del Alba" });
  await openSection(page, campaignId);

  await page.getByRole("button", { name: "Nueva relación" }).click();
  const dialog = page.getByRole("dialog");
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Aguja del Alba");
  await expect(dialog.getByTestId("basic-category")).toHaveText(["tiene"]);
  await expect(basic(dialog, "está en")).toHaveCount(0);
  await expect(dialog.getByRole("textbox", { name: "Cantidad" })).toHaveCount(0);

  await basic(dialog, "tiene").click();
  const fields = dialogFields(dialog);
  await expect(fields.quantity).toBeVisible();
  await expect(fields.unit).toBeVisible();
  await fields.quantity.fill("2,5");
  await fields.unit.fill("kg");
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);

  const created = relationRow(page, "Elira — tiene → Aguja del Alba");
  await expect(chip(created)).toHaveText("tiene · 2,5 kg");
  await created.getByRole("button", { name: /^Desplegar la relación/ }).click();
  await created.getByRole("button", { name: "Editar" }).click();
  const edit = page.getByRole("dialog");
  await expect(basic(edit, "tiene")).toHaveAttribute("aria-pressed", "true");
  await expect(dialogFields(edit).quantity).toHaveValue("2,5");
  await expect(dialogFields(edit).unit).toHaveValue("kg");
  await edit.getByRole("button", { name: "Cancelar" }).click();

  const aguja = (await (await request.get(`/api/campaigns/${campaignId}/items`)).json())[0].id;
  await itemSheet(page, campaignId, aguja);
  const holders = group(page, "Lo tienen");
  await expect(rowOf(holders, "Elira")).toContainText("PNJ");
  await expect(rowOf(holders, "Elira")).toContainText("· 2,5 kg");
});

// --- Walkthrough 1: "Los lingotes de vidriacanto" ---

test("walkthrough 1: Los lingotes de vidriacanto", async ({ page, request }) => {
  // @ui @T05 journeys/objects.feature "Los lingotes de vidriacanto"
  const { campaignId, name } = await createCampaign(request);
  const puerto = await post(request, campaignId, "locations", { name: "Puerto Gris" });
  const almacen = await post(request, campaignId, "locations", {
    name: "Almacén del puerto",
    parentId: puerto,
  });
  await post(request, campaignId, "npcs", { name: "Elira" });
  const tobias = await post(request, campaignId, "npcs", { name: "Tobías el mercader" });

  await npcSheet(page, campaignId, tobias);
  await expect(page.getByText("Sin objetos en el inventario.")).toBeVisible();
  await inventory(page).getByRole("button", { name: "Añadir al inventario" }).click();
  await page.keyboard.type("lingotes de vidriacanto");
  await page.getByRole("option", { name: "Crear objeto «lingotes de vidriacanto»" }).click();
  await page
    .getByRole("dialog", { name: "Nuevo objeto" })
    .getByRole("button", { name: "Crear" })
    .click();
  const holding = dialogOf(page, "Tiene «lingotes de vidriacanto»");
  await expect(holding).toBeVisible();
  await dialogFields(holding).quantity.fill("2,5");
  await dialogFields(holding).unit.fill("kg");
  await dialogFields(holding).save.click();
  await expect(rowOf(inventory(page), "lingotes de vidriacanto")).toContainText(
    "lingotes de vidriacanto · 2,5 kg",
  );

  await locationSheet(page, campaignId, almacen);
  await expect(page.getByText("No hay objetos en esta ubicación.")).toBeVisible();
  await addFrom(page, group(page, "Objetos"), "Añadir…", "lingotes", "lingotes de vidriacanto");
  const here = dialogOf(page, "«lingotes de vidriacanto» está aquí");
  await dialogFields(here).quantity.fill("120");
  await dialogFields(here).unit.fill("kg");
  await dialogFields(here).save.click();
  await expect(rowOf(group(page, "Objetos"), "lingotes de vidriacanto")).toContainText(
    "lingotes de vidriacanto · 120 kg",
  );

  await locationSheet(page, campaignId, puerto);
  await expect(page.getByText("No hay objetos en esta ubicación.")).toBeVisible();
  await page.getByRole("checkbox", { name: "Incluir las ubicaciones contenidas" }).first().check();
  const inside = rowOf(group(page, "Objetos"), "lingotes de vidriacanto");
  await expect(inside).toContainText("lingotes de vidriacanto · 120 kg");
  await expect(inside).toContainText("en Almacén del puerto");

  await page
    .getByRole("navigation", { name: "Secciones de la campaña" })
    .getByRole("link", { name: "Objetos" })
    .click();
  await page
    .getByTestId("item-list")
    .getByRole("link", { name: "lingotes de vidriacanto" })
    .click();
  await expect(page.getByTestId("item-heading")).toHaveText("lingotes de vidriacanto");
  await expect(rowOf(group(page, "Lo tienen"), "Tobías el mercader")).toContainText("· 2,5 kg");
  await expect(rowOf(group(page, "Está en"), "Almacén del puerto")).toContainText("· 120 kg");
  // No total of the quantities anywhere (FR-011): each group shows only its own quantity, and the page shows no sum.
  await expect(group(page, "Lo tienen")).not.toContainText("120");
  await expect(group(page, "Está en")).not.toContainText("2,5");
  await expect(page.locator("body")).not.toContainText("122,5");
  await expect(page.locator("body")).not.toContainText(/total/i);

  // Export through the API and import through the interface: the copy keeps both relations.
  const bytes = await exportedPackage(request, campaignId);
  await page.goto("/");
  await page.getByRole("button", { name: "Importar campaña" }).click();
  const importDialog = page.getByRole("dialog", { name: "Importar campaña" });
  const chooser = page.waitForEvent("filechooser");
  await importDialog.getByRole("button", { name: "Elegir fichero" }).click();
  await (await chooser).setFiles(zipFile(`${name}.zip`, bytes));
  await importDialog.getByRole("button", { name: "Importar", exact: true }).click();
  await expect(importDialog).toHaveCount(0);
  await expect(page.getByTestId("campaign-name")).toHaveText(`${name} (importada)`);

  await page
    .getByRole("navigation", { name: "Secciones de la campaña" })
    .getByRole("link", { name: "Objetos" })
    .click();
  await page
    .getByTestId("item-list")
    .getByRole("link", { name: "lingotes de vidriacanto" })
    .click();
  await expect(page.getByTestId("item-heading")).toHaveText("lingotes de vidriacanto");
  await expect(rowOf(group(page, "Lo tienen"), "Tobías el mercader")).toContainText("· 2,5 kg");
  await expect(rowOf(group(page, "Está en"), "Almacén del puerto")).toContainText("· 120 kg");
});

// --- Walkthrough 2: "La Aguja del Alba cambia de manos" ---

test("walkthrough 2: La Aguja del Alba cambia de manos", async ({ page, request }) => {
  // @ui @T05 journeys/objects.feature "La Aguja del Alba cambia de manos"
  const { campaignId } = await createCampaign(request);
  const puerto = await post(request, campaignId, "locations", { name: "Puerto Gris" });
  const elira = await post(request, campaignId, "npcs", { name: "Elira" });
  await put(request, campaignId, `npcs/${elira}/frequented-locations/${puerto}`);
  const kael = await post(request, campaignId, "player-characters", { name: "Kael" });
  await post(request, campaignId, "player-characters", { name: "Mira" });

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await page
    .getByRole("navigation", { name: "Secciones de la campaña" })
    .getByRole("link", { name: "Objetos" })
    .click();
  await page.getByRole("button", { name: "Nuevo objeto" }).click();
  await page
    .getByRole("dialog", { name: "Nuevo objeto" })
    .getByRole("textbox", { name: "Nombre" })
    .fill("Aguja del Alba");
  await page
    .getByRole("dialog", { name: "Nuevo objeto" })
    .getByRole("button", { name: "Crear" })
    .click();
  await expect(page.getByTestId("item-heading")).toHaveText("Aguja del Alba");

  await page.getByRole("textbox", { name: "Tipos" }).focus();
  await page.getByRole("option", { name: "reliquia", exact: true }).click();
  await expect(page.locator(".mantine-Pill-label", { hasText: "reliquia" })).toBeVisible();

  await page.getByRole("textbox", { name: "Descripción" }).click();
  await page.keyboard.type("Forjada por @eli");
  await page.getByRole("option", { name: /Elira/ }).click();
  await page.getByRole("textbox", { name: "Nombre", exact: true }).focus();
  await expect(page.getByRole("status").filter({ hasText: "Guardado" })).toBeVisible();

  await addFrom(page, group(page, "Lo tienen"), "Añadir…", "Eli", "Elira PNJ");
  const holding = dialogOf(page, "Tiene «Aguja del Alba»");
  await expect(dialogFields(holding).quantity).toHaveValue("");
  await expect(dialogFields(holding).unit).toHaveValue("");
  await dialogFields(holding).save.click();
  await expect(rowOf(group(page, "Lo tienen"), "Elira")).toContainText("PNJ");

  const agujaId = page.url().split("/").pop()!;
  await npcSheet(page, campaignId, elira);
  await expect(rowOf(inventory(page), "Aguja del Alba")).toBeVisible();
  await expect(group(page, "Ubicaciones que frecuenta").getByRole("listitem")).toHaveText([
    "Puerto Gris×",
  ]);

  await itemSheet(page, campaignId, agujaId);
  await expect(group(page, "Está en").getByRole("listitem")).toHaveCount(0);

  await pcSheet(page, campaignId, kael);
  await page.getByRole("tab", { name: /^Inventario/ }).click();
  await addFrom(page, inventory(page), "Añadir al inventario", "Aguja", "Aguja del Alba");
  await dialogFields(dialogOf(page, "Tiene «Aguja del Alba»")).save.click();
  await expect(rowOf(inventory(page), "Aguja del Alba")).toBeVisible();

  await npcSheet(page, campaignId, elira);
  await inventory(page).getByRole("button", { name: "Quitar Aguja del Alba" }).click();
  const confirm = dialogOf(page, "¿Quitar «Aguja del Alba» del inventario de Elira?");
  await expect(confirm).toBeVisible();
  await confirm.getByRole("button", { name: "Quitar", exact: true }).click();
  await expect(page.getByText("Sin objetos en el inventario.")).toBeVisible();
  await expect(rowOf(group(page, "Mencionada en"), "Aguja del Alba")).toContainText("descripción");

  await itemSheet(page, campaignId, agujaId);
  const holders = group(page, "Lo tienen").getByRole("listitem");
  await expect(holders).toHaveCount(1);
  await expect(holders.first()).toContainText("Kael");
  await expect(holders.first()).toContainText("PJ");
  await expect(group(page, "Está en").getByRole("listitem")).toHaveCount(0);
});

// --- Walkthrough 3: "El almacén del puerto" ---

test("walkthrough 3: El almacén del puerto", async ({ page, request }) => {
  // @ui @T05 journeys/objects.feature "El almacén del puerto"
  const { campaignId } = await createCampaign(request);
  const puerto = await post(request, campaignId, "locations", { name: "Puerto Gris" });
  const almacen = await post(request, campaignId, "locations", {
    name: "Almacén del puerto",
    parentId: puerto,
  });
  const lingotes = await post(request, campaignId, "items", { name: "lingotes de vidriacanto" });
  await placeItem(request, campaignId, lingotes, almacen, "120", "kg");
  const aguja = await post(request, campaignId, "items", { name: "Aguja del Alba" });
  const elira = await post(request, campaignId, "npcs", { name: "Elira" });
  await hold(request, campaignId, aguja, elira);

  await openSection(page, campaignId);
  await pick(page, page, "Entidad", "Puerto Gris › Almacén del puerto");
  const alberga = relationRow(page, "Almacén del puerto — alberga → lingotes de vidriacanto");
  await expect(alberga).toBeVisible();
  await expect(chip(alberga)).toHaveText("alberga · 120 kg");

  await page.getByRole("button", { name: "Nueva relación" }).click();
  const dialog = page.getByRole("dialog");
  await pick(page, dialog, "Desde", "Aguja del Alba");
  await pick(page, dialog, "Hacia", "Puerto Gris › Almacén del puerto");
  await expect(dialog.getByTestId("basic-category")).toHaveText(["está en"]);
  await basic(dialog, "está en").click();
  const fields = dialogFields(dialog);
  await expect(fields.quantity).toBeVisible();
  await expect(fields.unit).toBeVisible();
  await expect(fields.quantity).toHaveValue("");
  await expect(fields.unit).toHaveValue("");
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);

  // The section is still filtered by the warehouse, so its row reads from there; without the filter it reads
  // from the object.
  await expect(relationRow(page, "Almacén del puerto — alberga → Aguja del Alba")).toBeVisible();
  await page.getByRole("button", { name: "Quitar filtros" }).click();
  await expect(relationRow(page, "Aguja del Alba — está en → Almacén del puerto")).toBeVisible();

  await itemSheet(page, campaignId, aguja);
  await expect(rowOf(group(page, "Está en"), "Almacén del puerto")).toBeVisible();

  await page.getByTestId("search-box").click();
  const search = page.getByRole("dialog", { name: "Buscar" });
  await search.getByRole("combobox").fill("en manos de");
  const results = search.getByTestId("search-result");
  await expect(results).toHaveCount(1);
  await expect(results.first().getByTestId("relation-result-title")).toHaveAttribute(
    "data-title",
    "Aguja del Alba — en manos de → Elira",
  );
});
