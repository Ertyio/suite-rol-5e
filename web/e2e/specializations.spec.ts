// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { runPendingTimers, tabTo } from "./keyboard";

// @T05 @ui scenarios of spec 014, run on the production build:
// - character-classes/specializations.feature: "Cerrar la ficha de la clase con un guardado pendiente y volver a
//   abrirla muestra lo guardado" (FR-015), "Crear un oficio desde Especializaciones" and "Quitar una
//   especialización pide confirmación" (FR-016), "El selector desactiva lo que crearía un ciclo" (FR-017),
//   "Categoría básica es especialización de" (FR-018) and "Conceptos y especializaciones solo con el teclado"
//   (NFR-005)
// - journeys/world-concepts.feature: "El Forjador de ecos" (walkthrough 3)
// The preconditions ("abro la campaña ... con las clases u oficios ...") go through the API. Every test creates its
// own campaign with a unique name.

const CYCLE_REASON = "Crearía un ciclo: «Forjador de ecos» ya es especialización de «Herrero»";

async function createCampaign(request: APIRequestContext) {
  const created = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

async function create(
  request: APIRequestContext,
  campaignId: string,
  resource: string,
  data: Record<string, unknown>,
) {
  const created = await request.post(`/api/campaigns/${campaignId}/${resource}`, { data });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

async function put(request: APIRequestContext, campaignId: string, path: string) {
  const written = await request.put(`/api/campaigns/${campaignId}/${path}`);
  expect(written.ok()).toBe(true);
}

/** `child` is a specialization of `parent`. */
const specialize = (
  request: APIRequestContext,
  campaignId: string,
  child: string,
  parent: string,
) => put(request, campaignId, `character-classes/${child}/parents/${parent}`);

/** A campaign with the classes Herrero and Forjador de ecos, a specialization of Herrero. */
async function forgeWorld(request: APIRequestContext) {
  const campaignId = await createCampaign(request);
  const herrero = await create(request, campaignId, "character-classes", { name: "Herrero" });
  const forjador = await create(request, campaignId, "character-classes", {
    name: "Forjador de ecos",
  });
  await specialize(request, campaignId, forjador, herrero);
  return { campaignId, herrero, forjador };
}

const classUrl = (campaignId: string, classId: string) =>
  `/campaigns/${campaignId}/character-classes/${classId}`;

const heading = (page: Page) => page.getByTestId("class-heading");
const sideBar = (page: Page) => page.getByRole("navigation", { name: "Secciones de la campaña" });
const group = (page: Page, title: string): Locator =>
  page.getByRole("region", { name: title, exact: true });

async function openClass(page: Page, campaignId: string, classId: string, name: string) {
  await page.goto(classUrl(campaignId, classId));
  await expect(heading(page)).toHaveText(name);
}

/** Opens a sheet from the list of the section. */
async function openFromList(page: Page, name: string) {
  await page.getByTestId("class-list").getByRole("link", { name, exact: true }).click();
  await expect(heading(page)).toHaveText(name);
}

/** Closes the open sheet: another section first, as the side bar's link keeps the open sheet. */
async function closeSheet(page: Page) {
  await sideBar(page).getByRole("link", { name: "Ubicaciones" }).click();
  await sideBar(page).getByRole("link", { name: "Clases y oficios" }).click();
  await expect(
    page.getByText("Elige una clase u oficio de la lista o crea una nueva."),
  ).toBeVisible();
}

/** Types into the description replacing what it held, and leaves the field so it saves. */
async function replaceDescription(page: Page, text: string) {
  const editor = page.getByRole("textbox", { name: "Descripción", exact: true });
  await editor.click();
  await page.keyboard.press("ControlOrMeta+A");
  await page.keyboard.type(text);
  await page.getByRole("textbox", { name: "Nombre", exact: true }).focus();
}

const options = (page: Page) => page.getByRole("listbox").getByRole("option");

/** Opens "Añadir…" of a group; the selector takes the focus. */
async function startAdding(page: Page, title: string) {
  await group(page, title).getByRole("button", { name: "Añadir…" }).click();
  await expect(group(page, title).getByRole("combobox")).toBeFocused();
}

/** Types in the focused selector and picks the first option that starts with `name` with the arrow keys. */
async function addWithKeys(page: Page, title: string, name: string) {
  await startAdding(page, title);
  await page.keyboard.type(name);
  await expect(options(page).first()).toContainText(name);
  await runPendingTimers(page);
  await page.keyboard.press("ArrowDown");
  await expect(page.getByRole("listbox").locator("[data-combobox-selected]")).toContainText(name);
  await page.keyboard.press("Enter");
}

test("closing the class's sheet with a pending save and opening it again shows what was saved (FR-015)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const herrero = await create(request, campaignId, "character-classes", { name: "Herrero" });
  const writes: Record<string, unknown>[] = [];
  let reached = false;
  let release!: () => void;
  const gate = new Promise<void>((resolve) => (release = resolve));
  // The first save reaches the server but its answer is held: the sheet is closed and opened meanwhile.
  await page.route(/\/api\/campaigns\/[^/]+\/character-classes\/[^/]+$/, async (route) => {
    if (route.request().method() !== "PATCH") return route.fallback();
    writes.push(route.request().postDataJSON());
    if (writes.length > 1) return route.fallback();
    const response = await route.fetch();
    reached = true;
    await gate;
    return route.fulfill({ response });
  });

  await openClass(page, campaignId, herrero, "Herrero");
  const before = page.getByRole("textbox", { name: "Descripción", exact: true });
  await before.click();
  await page.keyboard.type("Templan el metal con canciones");
  await closeSheet(page);
  // The sheet is opened again only once the write has been stored; the browser's answer stays held.
  await expect.poll(() => reached).toBe(true);

  await openFromList(page, "Herrero");
  const after = page.getByRole("textbox", { name: "Descripción", exact: true });
  await expect(after).toHaveText("Templan el metal con canciones");

  await replaceDescription(page, "Templan el metal con fuego");
  await expect.poll(() => writes.length).toBe(2);
  expect(writes[1]).toEqual({ description: "Templan el metal con fuego" });
  expect(writes.every((body) => !("name" in body))).toBe(true);
  release();
  await expect(after).toHaveText("Templan el metal con fuego");
});

test("a class is created from 'Especializaciones' and the link shows on both sheets (FR-016)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const herrero = await create(request, campaignId, "character-classes", { name: "Herrero" });
  // "La tienen" only shows with someone in it (spec 011 FR-004).
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  await put(request, campaignId, `npcs/${elira}/classes/${herrero}`);

  await openClass(page, campaignId, herrero, "Herrero");
  await expect(
    page.getByRole("heading", { level: 3 }).filter({
      hasText: /^(La tienen|Es especialización de|Especializaciones)$/,
    }),
  ).toHaveText(["La tienen", "Es especialización de", "Especializaciones"]);

  await group(page, "Especializaciones").getByRole("button", { name: "Añadir…" }).click();
  await page.keyboard.type("Forjador de ecos");
  const create_ = page.getByRole("option", { name: "Crear clase u oficio «Forjador de ecos»" });
  await expect(create_).toBeVisible();
  await create_.click();
  const dialog = page.getByRole("dialog", { name: "Nueva clase u oficio" });
  await expect(dialog.getByRole("textbox", { name: "Nombre" })).toHaveValue("Forjador de ecos");
  await dialog.getByRole("button", { name: "Crear" }).click();

  await expect(
    group(page, "Especializaciones").getByRole("link", { name: "Forjador de ecos" }),
  ).toBeVisible();
  await expect(heading(page)).toHaveText("Herrero");

  await group(page, "Especializaciones").getByRole("link", { name: "Forjador de ecos" }).click();
  await expect(heading(page)).toHaveText("Forjador de ecos");
  await expect(
    group(page, "Es especialización de").getByRole("link", { name: "Herrero" }),
  ).toBeVisible();
  await expect(group(page, "Especializaciones").getByRole("link")).toHaveCount(0);
  await expect(group(page, "Especializaciones").getByTestId("class-specializations")).toHaveCount(
    0,
  );
});

test("removing a specialization asks for a confirmation that names it (FR-016)", async ({
  page,
  request,
}) => {
  const { campaignId, herrero, forjador } = await forgeWorld(request);
  await openClass(page, campaignId, herrero, "Herrero");

  const children = group(page, "Especializaciones");
  await children.getByRole("button", { name: "Quitar Forjador de ecos" }).click();
  const dialog = page.getByRole("dialog", { name: "Quitar la especialización" });
  await expect(dialog).toContainText(
    "«Forjador de ecos» dejará de ser especialización de «Herrero»",
  );
  await dialog.getByRole("button", { name: "Cancelar" }).click();
  await expect(dialog).toHaveCount(0);
  await expect(children.getByRole("link", { name: "Forjador de ecos" })).toBeVisible();

  await children.getByRole("button", { name: "Quitar Forjador de ecos" }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Quitar", exact: true }).click();
  await expect(children.getByRole("link")).toHaveCount(0);

  await openFromList(page, "Forjador de ecos");
  await expect(group(page, "Es especialización de").getByRole("link")).toHaveCount(0);
  const lineage = await request.get(
    `/api/campaigns/${campaignId}/character-classes/${forjador}/specializations`,
  );
  expect((await lineage.json()).parents).toEqual([]);
});

test("the selector disables what would close a cycle and says why (FR-017)", async ({
  page,
  request,
}) => {
  const { campaignId, herrero } = await forgeWorld(request);
  const writes: string[] = [];
  page.on("request", (call) => {
    if (call.method() === "PUT") writes.push(call.url());
  });
  await openClass(page, campaignId, herrero, "Herrero");

  await startAdding(page, "Es especialización de");
  await page.keyboard.type("forj");
  const option = page.getByRole("option", { name: /Forjador de ecos/ });
  await expect(option).toHaveAttribute("aria-disabled", "true");
  await expect(option).toContainText(CYCLE_REASON);
  await expect(page.getByTestId("option-reasons")).toHaveText(`Forjador de ecos: ${CYCLE_REASON}`);
  await option.dispatchEvent("click");
  await runPendingTimers(page);
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Enter");
  expect(writes).toEqual([]);
  await expect(group(page, "Es especialización de").getByRole("link")).toHaveCount(0);

  // The class itself is not offered.
  await page.keyboard.press("ControlOrMeta+A");
  await page.keyboard.type("herr");
  await expect(page.getByRole("option", { name: /Herrero/ })).toHaveCount(0);
});

test("the relation dialog offers 'es especialización de' where no cycle is closed (FR-018)", async ({
  page,
  request,
}) => {
  const { campaignId } = await forgeWorld(request);
  await create(request, campaignId, "character-classes", { name: "Grabador" });
  await page.goto(`/campaigns/${campaignId}/npcs`);
  await sideBar(page).getByRole("link", { name: "Relaciones" }).click();
  await page.getByRole("button", { name: "Nueva relación" }).click();
  const dialog = page.getByRole("dialog");

  const choose = async (field: "Desde" | "Hacia", name: string) => {
    await dialog.getByRole("combobox", { name: field, exact: true }).click();
    const found = page
      .getByRole("option")
      .filter({ hasText: new RegExp(`^${name}`) })
      .first();
    await expect(found).toBeVisible();
    await found.click();
  };
  // "Offered" is a category that can be marked: the stored link of a pair is shown pressed, not offered.
  const offered = dialog.getByRole("button", { name: "es especialización de", pressed: false });
  const stored = dialog.getByRole("button", { name: /especialización/, pressed: true });

  await choose("Desde", "Forjador de ecos");
  await choose("Hacia", "Grabador");
  await expect(offered).toHaveCount(1);

  await choose("Hacia", "Herrero");
  await expect(stored).toHaveText("es especialización de");
  await expect(offered).toHaveCount(0);

  await choose("Desde", "Herrero");
  await choose("Hacia", "Forjador de ecos");
  await expect(stored).toHaveText("tiene como especialización");
  await expect(offered).toHaveCount(0);

  await choose("Desde", "Grabador");
  await choose("Hacia", "Forjador de ecos");
  await expect(offered).toHaveCount(1);
  await offered.click();
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  const row = page.locator(
    '[data-testid="relation-row"][data-title="Grabador — es especialización de → Forjador de ecos"]',
  );
  await expect(row.getByTestId("typed-chip")).toHaveText("es especialización de");
});

test("concepts and specializations are used with the keyboard only (NFR-005)", async ({
  page,
  request,
}) => {
  const { campaignId } = await forgeWorld(request);
  const writes: string[] = [];
  page.on("request", (call) => {
    if (call.method() === "PUT") writes.push(call.url());
  });
  await page.goto(`/campaigns/${campaignId}/npcs`);
  await expect(sideBar(page)).toBeVisible();

  // The concept: the section, "Nuevo concepto", the dialog, "Tipos".
  await tabTo(page, sideBar(page).getByRole("link", { name: "Conceptos del mundo" }));
  await page.keyboard.press("Enter");
  const newConcept = page.getByRole("button", { name: "Nuevo concepto" });
  await tabTo(page, newConcept);
  await page.keyboard.press("Enter");
  await expect(page.getByRole("dialog", { name: "Nuevo concepto" })).toBeVisible();
  await expect(page.getByRole("textbox", { name: "Nombre" })).toBeFocused();
  await page.keyboard.type("Lengua de las Mareas");
  await page.keyboard.press("Enter");
  await expect(page.getByTestId("concept-heading")).toHaveText("Lengua de las Mareas");

  const types = page.getByRole("textbox", { name: "Tipos", exact: true });
  await tabTo(page, types);
  await runPendingTimers(page);
  await page.keyboard.press("ArrowDown");
  const listbox = page.getByRole("listbox");
  await expect(listbox.getByRole("option").first()).toHaveText("idioma");
  await expect(listbox.locator("[data-combobox-selected]")).toHaveText("idioma");
  await page.keyboard.press("Enter");
  await expect(page.locator(".mantine-Pill-label")).toHaveText(["idioma"]);
  await page.keyboard.press("Backspace");
  await expect(page.locator(".mantine-Pill-label")).toHaveCount(0);

  // The class: its sheet from the side bar and the list, then "Añadir…" and "×".
  await tabTo(page, sideBar(page).getByRole("link", { name: "Clases y oficios" }));
  await page.keyboard.press("Enter");
  await tabTo(page, page.getByTestId("class-list").getByRole("link", { name: "Herrero" }));
  await page.keyboard.press("Enter");
  await expect(heading(page)).toHaveText("Herrero");

  await tabTo(page, group(page, "Es especialización de").getByRole("button", { name: "Añadir…" }));
  await page.keyboard.press("Enter");
  await expect(group(page, "Es especialización de").getByRole("combobox")).toBeFocused();
  await page.keyboard.type("forj");
  const option = page.getByRole("option", { name: /Forjador de ecos/ });
  await expect(option).toHaveAttribute("aria-disabled", "true");
  await expect(page.getByTestId("option-reasons")).toContainText(CYCLE_REASON);
  await runPendingTimers(page);
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Enter");
  expect(writes).toEqual([]);
  await expect(group(page, "Es especialización de").getByRole("link")).toHaveCount(0);

  await page.keyboard.press("Escape");
  await tabTo(
    page,
    group(page, "Especializaciones").getByRole("button", { name: "Quitar Forjador de ecos" }),
  );
  await page.keyboard.press("Enter");
  const dialog = page.getByRole("dialog", { name: "Quitar la especialización" });
  await expect(dialog.locator(":focus")).toHaveCount(1);
  await page.keyboard.press("Escape");
  await expect(dialog).toHaveCount(0);
  await expect(
    group(page, "Especializaciones").getByRole("link", { name: "Forjador de ecos" }),
  ).toBeVisible();
});

test("walkthrough: El Forjador de ecos (FR-015 to FR-019)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  const herrero = await create(request, campaignId, "character-classes", { name: "Herrero" });
  await create(request, campaignId, "character-classes", { name: "Grabador" });
  const forjador = await create(request, campaignId, "character-classes", {
    name: "Forjador de ecos",
  });
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  await put(request, campaignId, `npcs/${elira}/classes/${herrero}`);
  const kael = await create(request, campaignId, "player-characters", { name: "Kael" });
  await put(request, campaignId, `player-characters/${kael}/classes/${forjador}`);
  const block = await request.put(
    `/api/campaigns/${campaignId}/common-knowledge/blocks/${herrero}`,
    { data: { text: "Los herreros de la costa marcan cada pieza con su sello." } },
  );
  expect(block.status()).toBe(200);

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await sideBar(page).getByRole("link", { name: "Clases y oficios" }).click();
  await openFromList(page, "Forjador de ecos");

  const saved = page.waitForResponse(
    (response) =>
      response.request().method() === "PATCH" && response.url().includes("/character-classes/"),
  );
  await replaceDescription(page, "Herreros que templan el metal con canciones");
  expect((await saved).status()).toBe(200);

  await addWithKeys(page, "Es especialización de", "Herrero");
  await expect(group(page, "Es especialización de").getByRole("link")).toHaveText(["Herrero"]);
  await addWithKeys(page, "Es especialización de", "Grabador");
  await expect(group(page, "Es especialización de").getByRole("link")).toHaveText([
    "Grabador",
    "Herrero",
  ]);

  await openFromList(page, "Herrero");
  await expect(group(page, "Especializaciones").getByRole("link")).toHaveText(["Forjador de ecos"]);

  await startAdding(page, "Es especialización de");
  await page.keyboard.type("forj");
  const option = page.getByRole("option", { name: /Forjador de ecos/ });
  await expect(option).toHaveAttribute("aria-disabled", "true");
  await expect(option).toContainText(CYCLE_REASON);
  await option.dispatchEvent("click");
  await expect(group(page, "Es especialización de").getByRole("link")).toHaveCount(0);

  await sideBar(page).getByRole("link", { name: "Relaciones" }).click();
  await page.getByRole("combobox", { name: "Entidad", exact: true }).click();
  await page
    .getByRole("option")
    .filter({ hasText: /^Herrero/ })
    .first()
    .click();
  const row = page.locator(
    '[data-testid="relation-row"][data-title="Herrero — tiene como especialización → Forjador de ecos"]',
  );
  await expect(row.getByTestId("typed-chip")).toHaveText("tiene como especialización");

  // Nothing is inherited: Kael has only his own class, and there is nothing to update from Herrero.
  await page.goto(`/campaigns/${campaignId}/player-characters/${kael}`);
  await page.getByRole("tab", { name: "Ficha" }).click();
  const chips = page.getByTestId("class-chip");
  await expect(chips).toHaveCount(1);
  await expect(chips).toContainText("Forjador de ecos");
  await expect(page.getByRole("button", { name: "Actualizar conocimiento común" })).toBeDisabled();
});
