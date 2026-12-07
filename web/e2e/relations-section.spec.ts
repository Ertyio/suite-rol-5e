// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T04 @ui scenarios of spec 010, run on the production build:
// - relations/relations-section.feature: "La relación de ficha es un chip aparte" (FR-002, FR-003), "El filtro de
//   clase se conserva al volver atrás" (FR-004), "La sección vacía" (FR-006), "Crear una relación de ficha desde
//   Nueva relación" and "Crear una actitud pide su valor" (FR-007), "Dos extremos con relación de ficha lo avisan"
//   (FR-009), "La sección con relaciones de ficha se maneja solo con el teclado" (NFR-005)
// - journeys/relations-section.feature: "Crear una relación de ficha, editar una actitud, encontrarla en la
//   búsqueda y quitarla"
// The `@ui` scenarios of search.feature are in search.spec.ts.
// Every test creates its own campaign with a unique name. The preconditions ("existen el PNJ ...", "existe la
// relación de ficha ...") go through the API.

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

async function put(
  request: APIRequestContext,
  campaignId: string,
  resource: string,
  data?: Record<string, unknown>,
) {
  const written = await request.put(`/api/campaigns/${campaignId}/${resource}`, { data });
  expect(written.ok()).toBe(true);
}

interface World {
  campaignId: string;
  elira: string;
  varo: string;
  kael: string;
  gremio: string;
  puerto: string;
}

/** A campaign with the NPCs Elira and Varo, the PC Kael, the organization Gremio and the location Puerto Gris. */
async function world(request: APIRequestContext): Promise<World> {
  const campaignId = await createCampaign(request);
  const elira = await post(request, campaignId, "npcs", { name: "Elira" });
  const varo = await post(request, campaignId, "npcs", { name: "Varo" });
  const kael = await post(request, campaignId, "player-characters", { name: "Kael" });
  const gremio = await post(request, campaignId, "organizations", { name: "Gremio" });
  const puerto = await post(request, campaignId, "locations", { name: "Puerto Gris" });
  return { campaignId, elira, varo, kael, gremio, puerto };
}

function row(page: Page, title: string): Locator {
  return page.locator(`[data-testid="relation-row"][data-title="${title}"]`);
}

async function unfold(page: Page, title: string) {
  await row(page, title)
    .getByRole("button", { name: /^Desplegar la relación/ })
    .click();
}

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

/** Opens a plain selector (`Clase`, `Categoría`) and picks the option with exactly that name. */
async function choose(page: Page, field: string, name: string) {
  await page.getByRole("combobox", { name: field, exact: true }).click();
  const option = page.getByRole("option", { name, exact: true });
  await expect(option).toBeVisible();
  await option.click();
}

async function openNewDialog(page: Page) {
  await page.getByRole("button", { name: "Nueva relación" }).click();
  const dialog = page.getByRole("dialog");
  await expect(dialog).toBeVisible();
  return dialog;
}

const chip = (scope: Locator) => scope.getByTestId("typed-chip");

test("a typed relation is a chip of its own (FR-002, FR-003)", async ({ page, request }) => {
  // @ui "La relación de ficha es un chip aparte"
  const { campaignId, elira, kael, gremio } = await world(request);
  await put(request, campaignId, `organizations/${gremio}/members/${elira}`);
  await put(request, campaignId, `organizations/${gremio}/members/${kael}`);
  await put(request, campaignId, `npcs/${elira}/attitudes/${kael}`, {
    value: "TRUSTS",
    note: "Le debe un favor",
  });
  await post(request, campaignId, "relations", {
    sourceId: elira,
    targetId: gremio,
    label: "maestra en",
    inverseLabel: "tiene como maestra",
    categories: ["gremios"],
  });

  await openSection(page, campaignId);
  const free = row(page, "Elira — maestra en → Gremio");
  await expect(chip(free)).toHaveText("miembro de");
  // The typed chip comes before the categories, is filled and carries the icon of its relation.
  await expect(chip(free)).toHaveAttribute("data-variant", "filled");
  await expect(chip(free).getByTestId("typed-chip-icon")).toBeVisible();
  const order = await free
    .locator('[data-testid="typed-chip"], [data-testid="relation-category"]')
    .evaluateAll((items) => items.map((item) => item.getAttribute("data-testid")));
  expect(order).toEqual(["typed-chip", "relation-category"]);
  await expect(row(page, "Elira — miembro de → Gremio")).toHaveCount(0);

  const attitude = row(page, "Elira — actitud hacia → Kael");
  await expect(chip(attitude)).toHaveText("actitud hacia · Confía");
  await expect(attitude.getByRole("button", { name: /Destacar/ })).toHaveCount(0);
  await expect(attitude.getByText(/Vigente|Pasada|Futura|Borrador/)).toHaveCount(0);
  await unfold(page, "Elira — actitud hacia → Kael");
  await expect(attitude.getByText("Le debe un favor")).toBeVisible();

  await pick(page, page, "Entidad", "Gremio");
  await expect(row(page, "tiene como miembro: Kael")).toBeVisible();
  const fromGremio = row(page, "tiene como maestra: Elira");
  await expect(fromGremio).toBeVisible();
  await expect(chip(fromGremio)).toHaveText("tiene como miembro");
});

test("the class filter survives going back (FR-004)", async ({ page, request }) => {
  // @ui "El filtro de clase se conserva al volver atrás"
  const { campaignId, elira, varo, gremio } = await world(request);
  await put(request, campaignId, `organizations/${gremio}/members/${elira}`);
  await post(request, campaignId, "relations", {
    sourceId: elira,
    targetId: varo,
    label: "rival de",
    categories: ["enemistad"],
  });

  await openSection(page, campaignId);
  await page.getByRole("combobox", { name: "Categoría", exact: true }).click();
  // The free categories arrive after the group "De ficha".
  await expect(page.getByRole("option", { name: "enemistad", exact: true })).toBeVisible();
  const options = await page.getByRole("option").allTextContents();
  expect(options.slice(0, 7)).toEqual([
    "miembro de",
    "frecuenta",
    "conoce",
    "opera en",
    "dentro de",
    "actitud hacia",
    "rol",
  ]);
  expect(options.length).toBeGreaterThan(7);
  await expect(page.locator(".mantine-Select-groupLabel", { hasText: "De ficha" })).toBeVisible();
  await page.keyboard.press("Escape");

  const clase = page.getByRole("combobox", { name: "Clase", exact: true });
  await expect(clase).toHaveValue("Todas");
  await clase.click();
  await expect(page.getByRole("option")).toHaveText(["Todas", "Libres", "De ficha"]);
  await page.getByRole("option", { name: "De ficha", exact: true }).click();
  await expect(row(page, "Elira — miembro de → Gremio")).toBeVisible();
  await expect(row(page, "Elira — rival de → Varo")).toHaveCount(0);
  expect(new URL(page.url()).search).toBe("?kind=typed");

  await row(page, "Elira — miembro de → Gremio").getByRole("link", { name: "Elira" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await page.goBack();
  await expect(page.getByRole("combobox", { name: "Clase", exact: true })).toHaveValue("De ficha");

  await choose(page, "Clase", "Libres");
  await expect(row(page, "Elira — rival de → Varo")).toBeVisible();
  await expect(row(page, "Elira — miembro de → Gremio")).toHaveCount(0);
  await choose(page, "Categoría", "miembro de");
  await expect(page.getByText("Ninguna relación cumple el filtro")).toBeVisible();
});

test("the empty section says there are no relations yet (FR-006)", async ({ page, request }) => {
  // @ui "La sección vacía"
  const { campaignId, elira, gremio } = await world(request);
  await openSection(page, campaignId);
  await expect(page.getByText("Aún no hay relaciones")).toBeVisible();
  await expect(page.getByRole("button", { name: "Nueva relación" })).toBeVisible();

  await put(request, campaignId, `organizations/${gremio}/members/${elira}`);
  await page.reload();
  await expect(row(page, "Elira — miembro de → Gremio")).toBeVisible();
  await expect(page.getByText("Aún no hay relaciones")).toHaveCount(0);
});

test("a typed relation is created from 'Nueva relación' (FR-007)", async ({ page, request }) => {
  // @ui "Crear una relación de ficha desde Nueva relación"
  const { campaignId, gremio } = await world(request);
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Gremio");
  await expect(dialog.getByText("Relación de ficha:")).toBeVisible();
  await expect(dialog.getByTestId("typed-button")).toHaveText(["miembro de"]);

  await pick(page, dialog, "Desde", "Gremio");
  await pick(page, dialog, "Hacia", "Elira");
  await expect(dialog.getByText("Relación de ficha:")).toHaveCount(0);

  await pick(page, dialog, "Desde", "Elira");
  const between = page.waitForResponse((response) => response.url().includes("otherEntityId"));
  await pick(page, dialog, "Hacia", "Varo");
  await between;
  await expect(dialog.getByText("Relación de ficha:")).toHaveCount(0);

  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Gremio");
  await dialog.getByRole("button", { name: "miembro de", exact: true }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(row(page, "Elira — miembro de → Gremio")).toBeVisible();
  const members = await request.get(`/api/campaigns/${campaignId}/organizations/${gremio}/members`);
  expect(JSON.stringify(await members.json())).toContain("Elira");

  const again = await openNewDialog(page);
  await pick(page, again, "Desde", "Elira");
  await pick(page, again, "Hacia", "Gremio");
  await expect(again.getByTestId("typed-notice")).toBeVisible();
  await expect(again.getByRole("button", { name: "miembro de", exact: true })).toHaveCount(0);
});

test("an attitude asks for its value first (FR-007)", async ({ page, request }) => {
  // @ui "Crear una actitud pide su valor"
  const { campaignId, elira, kael } = await world(request);
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Kael");
  await dialog.getByRole("button", { name: "actitud hacia", exact: true }).click();
  const attitude = page.getByRole("dialog", { name: /Actitud de Elira hacia Kael/ });
  await expect(attitude).toBeVisible();
  await expect(attitude.getByRole("button", { name: "Guardar" })).toBeDisabled();
  await attitude.getByLabel(/^Actitud/).selectOption("TRUSTS");
  await attitude.getByLabel("Nota").fill("Le debe un favor");
  await attitude.getByRole("button", { name: "Guardar" }).click();

  await expect(page.getByRole("dialog")).toHaveCount(0);
  const created = row(page, "Elira — actitud hacia → Kael");
  await expect(created).toBeVisible();
  await expect(chip(created)).toHaveText("actitud hacia · Confía");
  const attitudes = await request.get(`/api/campaigns/${campaignId}/npcs/${elira}/attitudes`);
  const saved = (await attitudes.json()) as { pc: { id: string }; value: string; note: string }[];
  expect(saved.find((item) => item.pc.id === kael)).toMatchObject({
    value: "TRUSTS",
    note: "Le debe un favor",
  });
});

test("two ends with a typed relation say so (FR-009)", async ({ page, request }) => {
  // @ui "Dos extremos con relación de ficha lo avisan"
  const { campaignId, elira, gremio, puerto } = await world(request);
  await put(request, campaignId, `organizations/${gremio}/members/${elira}`);
  await put(request, campaignId, `npcs/${elira}/frequented-locations/${puerto}`);
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  const notice = dialog.getByTestId("typed-notice");

  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Gremio");
  await expect(notice).toHaveText(
    "Elira ya es miembro de Gremio. Añade lo que esta relación tiene de propio.",
  );
  await pick(page, dialog, "Hacia", "Puerto Gris");
  await expect(notice).toHaveText(
    "Elira ya frecuenta Puerto Gris. Añade lo que esta relación tiene de propio.",
  );
  const between = page.waitForResponse((response) => response.url().includes("otherEntityId"));
  await pick(page, dialog, "Hacia", "Varo");
  await between;
  await expect(notice).toHaveCount(0);

  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("maestra en");
  await pick(page, dialog, "Hacia", "Gremio");
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  const free = row(page, "Elira — maestra en → Gremio");
  await expect(free).toBeVisible();
  await expect(chip(free)).toHaveText("miembro de");
});

test("the section with typed relations works with the keyboard alone (NFR-005)", async ({
  page,
  request,
}) => {
  // @ui "La sección con relaciones de ficha se maneja solo con el teclado"
  const { campaignId, elira, kael, gremio } = await world(request);
  await put(request, campaignId, `organizations/${gremio}/members/${elira}`);
  await put(request, campaignId, `npcs/${elira}/attitudes/${kael}`, {
    value: "TRUSTS",
    note: "Le debe un favor",
  });
  await openSection(page, campaignId);

  // Focus reaches "Clase", then the category filter, and "Nueva relación".
  const clase = page.getByRole("combobox", { name: "Clase", exact: true });
  await clase.focus();
  await expect(clase).toBeFocused();
  await page.keyboard.press("Tab");
  await expect(page.getByRole("combobox", { name: "Categoría", exact: true })).toBeFocused();
  const create = page.getByRole("button", { name: "Nueva relación" });
  await create.focus();
  await expect(create).toBeFocused();

  // "Clase" chosen with the arrows and Enter.
  await clase.focus();
  await page.keyboard.press("ArrowDown");
  const wanted = page.getByRole("option", { name: "De ficha", exact: true });
  await expect(wanted).toBeVisible();
  await expect(async () => {
    await page.keyboard.press("ArrowDown");
    await expect(wanted).toHaveAttribute("data-combobox-selected", "true", { timeout: 500 });
  }).toPass();
  await page.keyboard.press("Enter");
  await expect(clase).toHaveValue("De ficha");
  await expect(row(page, "Elira — miembro de → Gremio")).toBeVisible();

  // Unfold, then reach "Editar actitud" and "Quitar".
  const title = "Elira — actitud hacia → Kael";
  await row(page, title)
    .getByRole("button", { name: /^Desplegar la relación/ })
    .focus();
  await page.keyboard.press("Enter");
  const edit = row(page, title).getByRole("button", { name: "Editar actitud" });
  const remove = row(page, title).getByRole("button", { name: "Quitar", exact: true });
  await edit.focus();
  await expect(edit).toBeFocused();
  await remove.focus();
  await expect(remove).toBeFocused();

  await edit.focus();
  await page.keyboard.press("Enter");
  const attitude = page.getByRole("dialog", { name: /Editar la actitud/ });
  await expect(attitude.getByLabel(/^Actitud/)).toHaveValue("TRUSTS");
  await expect(attitude.locator(":focus")).toHaveCount(1);
  await attitude.getByLabel(/^Actitud/).focus();
  await page.keyboard.type("Host");
  await expect(attitude.getByLabel(/^Actitud/)).toHaveValue("HOSTILE");
  await page.keyboard.press("Enter");
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(chip(row(page, title))).toHaveText("actitud hacia · Hostil");

  // The dialog: the line of typed relations and the notice take focus.
  await create.focus();
  await page.keyboard.press("Enter");
  const dialog = page.getByRole("dialog");
  const from = dialog.getByRole("combobox", { name: "Desde", exact: true });
  await from.focus();
  await page.keyboard.type("Elira");
  await expect(page.getByRole("option", { name: /Elira/ }).first()).toBeVisible();
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Enter");
  const to = dialog.getByRole("combobox", { name: "Hacia", exact: true });
  await to.focus();
  await page.keyboard.type("Gremio");
  await expect(page.getByRole("option", { name: /Gremio/ }).first()).toBeVisible();
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Enter");
  const notice = dialog.getByTestId("typed-notice");
  await notice.focus();
  await expect(notice).toBeFocused();
  // Elira is already a member, so the line has no button; Kael, who is not, gets "miembro de".
  await from.focus();
  await page.keyboard.press("ControlOrMeta+A");
  await page.keyboard.type("Kael");
  await expect(page.getByRole("option", { name: /Kael/ }).first()).toBeVisible();
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Enter");
  const button = dialog.getByRole("button", { name: "miembro de", exact: true });
  await expect(button).toBeVisible();
  await button.focus();
  await expect(button).toBeFocused();

  await page.keyboard.press("Escape");
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(create).toBeFocused();
});

test("journey: create a typed relation, edit an attitude, find it in the search and remove it", async ({
  page,
  request,
}) => {
  // @ui "Crear una relación de ficha, editar una actitud, encontrarla en la búsqueda y quitarla"
  const { campaignId, elira, kael, gremio } = await world(request);
  await openSection(page, campaignId);

  let dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Gremio");
  await dialog.getByRole("button", { name: "miembro de", exact: true }).click();
  await expect(row(page, "Elira — miembro de → Gremio")).toBeVisible();

  dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Kael");
  await dialog.getByRole("button", { name: "actitud hacia", exact: true }).click();
  let attitude = page.getByRole("dialog", { name: /Actitud de Elira hacia Kael/ });
  await attitude.getByLabel(/^Actitud/).selectOption("TRUSTS");
  await attitude.getByLabel("Nota").fill("Le debe un favor");
  await attitude.getByRole("button", { name: "Guardar" }).click();
  const title = "Elira — actitud hacia → Kael";
  await expect(chip(row(page, title))).toHaveText("actitud hacia · Confía");

  await unfold(page, title);
  await row(page, title).getByRole("button", { name: "Editar actitud" }).click();
  attitude = page.getByRole("dialog", { name: /Editar la actitud/ });
  await expect(attitude.getByLabel("Nota")).toHaveValue("Le debe un favor");
  await attitude.getByLabel(/^Actitud/).selectOption("HOSTILE");
  await attitude.getByRole("button", { name: "Guardar" }).click();
  await expect(chip(row(page, title))).toHaveText("actitud hacia · Hostil");

  await page.getByTestId("search-box").click();
  const search = page.getByRole("dialog", { name: "Buscar" });
  await search.getByRole("combobox").fill("miembro de Gremio");
  const result = search.getByTestId("search-result").filter({
    has: page.locator('[data-title="Elira — miembro de → Gremio"]'),
  });
  await expect(result).toBeVisible();
  await expect(result.getByText("Relación", { exact: true })).toBeVisible();
  await result.click();

  // Opened from the search: the section is filtered by both ends, read from the first.
  await expect(page.getByRole("combobox", { name: "Entidad", exact: true })).toHaveValue(/Elira/);
  await expect(page.getByRole("combobox", { name: "Con la entidad", exact: true })).toHaveValue(
    /Gremio/,
  );
  const url = new URL(page.url());
  expect(url.searchParams.get("entity")).toBe(elira);
  expect(url.searchParams.get("other")).toBe(gremio);
  await expect(row(page, "miembro de: Gremio")).toBeVisible();
  await expect(page.getByTestId("relation-row")).toHaveCount(1);

  await unfold(page, "miembro de: Gremio");
  await row(page, "miembro de: Gremio")
    .getByRole("button", { name: "Quitar", exact: true })
    .click();
  const confirmation = page.getByRole("dialog");
  await expect(confirmation.getByTestId("typed-removal-header")).toContainText(
    /Elira.*— miembro de →.*Gremio/,
  );
  await confirmation.getByRole("button", { name: "Quitar", exact: true }).click();
  await expect(page.getByText("Ninguna relación cumple el filtro")).toBeVisible();
  const members = await request.get(`/api/campaigns/${campaignId}/organizations/${gremio}/members`);
  expect(JSON.stringify(await members.json())).not.toContain("Elira");
  expect(kael).toBeTruthy();
});
