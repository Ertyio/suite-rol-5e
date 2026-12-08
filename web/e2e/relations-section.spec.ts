// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T04 and @T05 @ui scenarios of spec 010, run on the production build:
// - relations/relations-section.feature: "La relación de ficha es un chip aparte" (FR-002, FR-003), "Con el filtro
//   la línea completa empieza por la entidad filtrada" (FR-003), "El filtro de clase se conserva al volver atrás"
//   (FR-004), "La sección vacía" (FR-006, @T04), "Marcar una categoría básica crea la relación de ficha junto a la
//   libre", "Una categoría básica sin etiqueta crea solo la relación de ficha", "Marcar actitud hacia pide su
//   valor en el diálogo" and "Desmarcar una categoría básica quita la relación de ficha" (FR-007), "Editar una fila
//   solo de ficha y darle etiqueta" (FR-008), "Dos extremos con relación de ficha lo avisan" (FR-009), "La sección
//   con relaciones de ficha se maneja solo con el teclado" (NFR-005)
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

/** The basic category buttons of the dialog's "Categorías" field, as named from "Desde". */
const basic = (dialog: Locator, name: string) => dialog.getByRole("button", { name, exact: true });

const labelOf = (dialog: Locator) => dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/);

async function membersOf(request: APIRequestContext, campaignId: string, gremio: string) {
  const members = await request.get(`/api/campaigns/${campaignId}/organizations/${gremio}/members`);
  return JSON.stringify(await members.json());
}

test("a typed relation is a chip of its own (FR-002, FR-003)", async ({ page, request }) => {
  // @ui @T05 "La relación de ficha es un chip aparte"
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
  await expect(row(page, "Gremio — tiene como miembro → Kael")).toBeVisible();
  const fromGremio = row(page, "Gremio — tiene como maestra → Elira");
  await expect(fromGremio).toBeVisible();
  await expect(chip(fromGremio)).toHaveText("tiene como miembro");
});

test("with the filter the whole line starts with the filtered entity (FR-003)", async ({
  page,
  request,
}) => {
  // @ui @T05 "Con el filtro la línea completa empieza por la entidad filtrada"
  const { campaignId, elira, varo, gremio } = await world(request);
  await put(request, campaignId, `organizations/${gremio}/members/${elira}`);
  await post(request, campaignId, "relations", {
    sourceId: elira,
    targetId: varo,
    label: "hermana de",
    inverseLabel: "hermano de",
  });
  await post(request, campaignId, "relations", {
    sourceId: elira,
    targetId: varo,
    label: "rival de",
  });
  // A free relation stored from Gremio to Elira: the typed link of the pair is a chip of its row, not a row.
  await post(request, campaignId, "relations", {
    sourceId: gremio,
    targetId: elira,
    label: "tiene como maestra a",
  });

  await openSection(page, campaignId);
  await expect(row(page, "Elira — hermana de → Varo")).toBeVisible();
  await expect(row(page, "Elira — miembro de → Gremio")).toHaveCount(0);
  await expect(chip(row(page, "Gremio — tiene como maestra a → Elira"))).toHaveText(
    "tiene como miembro",
  );

  await pick(page, page, "Entidad", "Varo");
  const fromVaro = row(page, "Varo — hermano de → Elira");
  await expect(fromVaro).toBeVisible();
  await expect(fromVaro.getByRole("link", { name: "Varo" })).toBeVisible();
  await expect(fromVaro.getByRole("link", { name: "Elira" })).toBeVisible();
  // Without an inverse label the line keeps its stored direction.
  await expect(row(page, "Elira — rival de → Varo")).toBeVisible();

  await pick(page, page, "Entidad", "Gremio");
  await expect(row(page, "Gremio — tiene como maestra a → Elira")).toBeVisible();
  await pick(page, page, "Con la entidad", "Elira");
  await expect(row(page, "Gremio — tiene como maestra a → Elira")).toBeVisible();
  await expect(page.getByTestId("relation-row")).toHaveCount(1);
});

test("the class filter survives going back (FR-004)", async ({ page, request }) => {
  // @ui @T05 "El filtro de clase se conserva al volver atrás"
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
  // The seven kinds come first, with their icon, and then the free categories; there is no group heading.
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
  await expect(page.locator(".mantine-Select-groupLabel")).toHaveCount(0);
  await expect(
    page.getByRole("option", { name: "miembro de", exact: true }).getByTestId("typed-chip-icon"),
  ).toBeVisible();
  await page.keyboard.press("Escape");

  const clase = page.getByRole("combobox", { name: "Clase", exact: true });
  await expect(clase).toHaveValue("Todas");
  await clase.click();
  await expect(page.getByRole("option")).toHaveText(["Todas", "Libres", "De ficha"]);
  await page.getByRole("option", { name: "De ficha", exact: true }).click();
  await expect(row(page, "Elira — miembro de → Gremio")).toBeVisible();
  await expect(row(page, "Elira — rival de → Varo")).toHaveCount(0);
  expect(new URL(page.url()).search).toBe("?kind=typed");
  // With "De ficha" the category filter offers only the typed kinds.
  await page.getByRole("combobox", { name: "Categoría", exact: true }).click();
  await expect(page.getByRole("option")).toHaveCount(7);
  await page.keyboard.press("Escape");

  await row(page, "Elira — miembro de → Gremio").getByRole("link", { name: "Elira" }).click();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await page.goBack();
  await expect(page.getByRole("combobox", { name: "Clase", exact: true })).toHaveValue("De ficha");

  await choose(page, "Clase", "Libres");
  await expect(row(page, "Elira — rival de → Varo")).toBeVisible();
  await expect(row(page, "Elira — miembro de → Gremio")).toHaveCount(0);
  // With "Libres" only the free categories are offered.
  await page.getByRole("combobox", { name: "Categoría", exact: true }).click();
  await expect(page.getByRole("option", { name: "miembro de", exact: true })).toHaveCount(0);
  await expect(page.getByRole("option", { name: "enemistad", exact: true })).toBeVisible();
  await page.keyboard.press("Escape");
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

test("marking a basic category creates the typed relation next to the free one (FR-007)", async ({
  page,
  request,
}) => {
  // @ui @T05 "Marcar una categoría básica crea la relación de ficha junto a la libre"
  const { campaignId, elira, kael, gremio } = await world(request);
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Gremio");
  // The "Categorías" field offers the basic category first, named from "Desde", and nothing for the other direction.
  await expect(dialog.getByTestId("basic-category")).toHaveText(["miembro de"]);
  await expect(basic(dialog, "miembro de")).toHaveAttribute("aria-pressed", "false");
  await pick(page, dialog, "Desde", "Gremio");
  await pick(page, dialog, "Hacia", "Elira");
  await expect(dialog.getByTestId("basic-category")).toHaveText(["tiene como miembro"]);
  await pick(page, dialog, "Desde", "Elira");
  const between = page.waitForResponse((response) => response.url().includes("otherEntityId"));
  await pick(page, dialog, "Hacia", "Varo");
  await between;
  await expect(dialog.getByTestId("basic-category")).toHaveCount(0);

  await pick(page, dialog, "Hacia", "Gremio");
  await labelOf(dialog).fill("es maestra del");
  await basic(dialog, "miembro de").click();
  await expect(basic(dialog, "miembro de")).toHaveAttribute("aria-pressed", "true");
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  const created = row(page, "Elira — es maestra del → Gremio");
  await expect(created).toBeVisible();
  await expect(chip(created)).toHaveText("miembro de");
  await expect(row(page, "Elira — miembro de → Gremio")).toHaveCount(0);
  expect(await membersOf(request, campaignId, gremio)).toContain("Elira");

  // From the other end: "tiene como miembro" saves the link in its stored direction (Kael, member of Gremio).
  const again = await openNewDialog(page);
  await pick(page, again, "Desde", "Gremio");
  await pick(page, again, "Hacia", "Kael");
  await labelOf(again).fill("cuenta con");
  await basic(again, "tiene como miembro").click();
  await again.getByRole("button", { name: "Guardar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  const fromGremio = row(page, "Gremio — cuenta con → Kael");
  await expect(chip(fromGremio)).toHaveText("tiene como miembro");
  expect(await membersOf(request, campaignId, gremio)).toContain("Kael");
  expect(elira).toBeTruthy();
  expect(kael).toBeTruthy();
});

test("a basic category without a label creates only the typed relation (FR-007)", async ({
  page,
  request,
}) => {
  // @ui @T05 "Una categoría básica sin etiqueta crea solo la relación de ficha"
  const { campaignId, elira, puerto } = await world(request);
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Puerto Gris");
  await expect(dialog.getByRole("button", { name: "Guardar" })).toBeDisabled();
  await basic(dialog, "frecuenta").click();
  await expect(dialog.getByRole("button", { name: "Guardar" })).toBeEnabled();
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  const created = row(page, "Elira — frecuenta → Puerto Gris");
  await expect(created).toBeVisible();
  await expect(created).toHaveAttribute("data-typed-only", "true");
  const free = await request.get(`/api/campaigns/${campaignId}/relations?kind=FREE`);
  expect(await free.json()).toEqual([]);
  const frequented = await request.get(
    `/api/campaigns/${campaignId}/npcs/${elira}/frequented-locations`,
  );
  expect(JSON.stringify(await frequented.json())).toContain(puerto);
});

test("marking 'actitud hacia' asks for its value in the dialog (FR-007)", async ({
  page,
  request,
}) => {
  // @ui @T05 "Marcar actitud hacia pide su valor en el diálogo"
  const { campaignId, elira, kael } = await world(request);
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Kael");
  await expect(dialog.getByLabel("Nota")).toHaveCount(0);
  await basic(dialog, "actitud hacia").click();
  await expect(dialog.getByLabel(/^Valor/)).toBeVisible();
  await expect(dialog.getByLabel("Nota")).toBeVisible();
  await expect(dialog.getByRole("button", { name: "Guardar" })).toBeDisabled();
  await dialog.getByLabel(/^Valor/).selectOption("TRUSTS");
  await dialog.getByLabel("Nota").fill("Le debe un favor");
  await dialog.getByRole("button", { name: "Guardar" }).click();

  await expect(page.getByRole("dialog")).toHaveCount(0);
  const created = row(page, "Elira — actitud hacia → Kael");
  await expect(chip(created)).toHaveText("actitud hacia · Confía");
  const attitudes = await request.get(`/api/campaigns/${campaignId}/npcs/${elira}/attitudes`);
  const saved = (await attitudes.json()) as { pc: { id: string }; value: string; note: string }[];
  expect(saved.find((item) => item.pc.id === kael)).toMatchObject({
    value: "TRUSTS",
    note: "Le debe un favor",
  });

  // The dialog opened from the row shows the value and note that exist, and changes them.
  await unfold(page, "Elira — actitud hacia → Kael");
  await created.getByRole("button", { name: "Editar", exact: true }).click();
  const edit = page.getByRole("dialog");
  await expect(edit.getByLabel(/^Valor/)).toHaveValue("TRUSTS");
  await expect(edit.getByLabel("Nota")).toHaveValue("Le debe un favor");
  await edit.getByLabel(/^Valor/).selectOption("HOSTILE");
  await edit.getByRole("button", { name: "Guardar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(chip(row(page, "Elira — actitud hacia → Kael"))).toHaveText(
    "actitud hacia · Hostil",
  );
});

test("unmarking a basic category removes the typed relation after confirming (FR-007)", async ({
  page,
  request,
}) => {
  // @ui @T05 "Desmarcar una categoría básica quita la relación de ficha"
  const { campaignId, elira, gremio } = await world(request);
  await put(request, campaignId, `organizations/${gremio}/members/${elira}`);
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Gremio");
  await expect(basic(dialog, "miembro de")).toHaveAttribute("aria-pressed", "true");
  await basic(dialog, "miembro de").click();
  await expect(basic(dialog, "miembro de")).toHaveAttribute("aria-pressed", "false");
  await dialog.getByRole("button", { name: "Guardar" }).click();

  const confirmation = page.getByRole("dialog", { name: "Quitar la relación de ficha" });
  await expect(confirmation.getByTestId("unmark-line")).toContainText(
    /Elira.*— miembro de →.*Gremio/,
  );
  await confirmation.getByRole("button", { name: "Cancelar" }).click();
  expect(await membersOf(request, campaignId, gremio)).toContain("Elira");
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await confirmation.getByRole("button", { name: "Quitar y guardar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(page.getByText("Aún no hay relaciones")).toBeVisible();
  expect(await membersOf(request, campaignId, gremio)).not.toContain("Elira");
});

test("editing a typed-only row and giving it a label (FR-008)", async ({ page, request }) => {
  // @ui @T05 "Editar una fila solo de ficha y darle etiqueta"
  const { campaignId, elira, gremio } = await world(request);
  await put(request, campaignId, `organizations/${gremio}/members/${elira}`);
  await openSection(page, campaignId);
  const title = "Elira — miembro de → Gremio";
  await expect(row(page, title)).toHaveAttribute("data-typed-only", "true");
  await unfold(page, title);
  await expect(row(page, title).getByRole("button", { name: "Editar", exact: true })).toBeVisible();
  await expect(row(page, title).getByRole("button", { name: "×", exact: true })).toBeVisible();
  await row(page, title).getByRole("button", { name: "Editar", exact: true }).click();
  const dialog = page.getByRole("dialog");
  await expect(dialog.getByRole("combobox", { name: "Desde", exact: true })).toBeDisabled();
  await expect(dialog.getByRole("combobox", { name: "Hacia", exact: true })).toBeDisabled();
  await expect(labelOf(dialog)).toHaveValue("");
  await expect(basic(dialog, "miembro de")).toHaveAttribute("aria-pressed", "true");
  await labelOf(dialog).fill("maestra en");
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);

  const free = row(page, "Elira — maestra en → Gremio");
  await expect(free).toBeVisible();
  await expect(chip(free)).toHaveText("miembro de");
  await expect(row(page, title)).toHaveCount(0);

  // "×" on a free row deletes only the free relation: the typed link goes back to a row of its own.
  await unfold(page, "Elira — maestra en → Gremio");
  await free.getByRole("button", { name: "×", exact: true }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Eliminar", exact: true }).click();
  await expect(row(page, title)).toBeVisible();
  expect(await membersOf(request, campaignId, gremio)).toContain("Elira");

  // "×" on a typed-only row confirms with its line and deletes the typed link.
  await unfold(page, title);
  await row(page, title).getByRole("button", { name: "×", exact: true }).click();
  const confirmation = page.getByRole("dialog");
  await expect(confirmation.getByTestId("typed-removal-header")).toContainText(
    /Elira.*— miembro de →.*Gremio/,
  );
  await confirmation.getByRole("button", { name: "Quitar", exact: true }).click();
  await expect(page.getByText("Aún no hay relaciones")).toBeVisible();
  expect(await membersOf(request, campaignId, gremio)).not.toContain("Elira");
});

test("two ends with a typed relation say so and show it marked (FR-009)", async ({
  page,
  request,
}) => {
  // @ui @T05 "Dos extremos con relación de ficha lo avisan"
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
  await expect(basic(dialog, "miembro de")).toHaveAttribute("aria-pressed", "true");
  await pick(page, dialog, "Hacia", "Puerto Gris");
  await expect(notice).toHaveText(
    "Elira ya frecuenta Puerto Gris. Añade lo que esta relación tiene de propio.",
  );
  await pick(page, dialog, "Desde", "Gremio");
  await pick(page, dialog, "Hacia", "Elira");
  await expect(notice).toHaveText(
    "Gremio ya tiene como miembro a Elira. Añade lo que esta relación tiene de propio.",
  );
  await expect(basic(dialog, "tiene como miembro")).toHaveAttribute("aria-pressed", "true");
  const between = page.waitForResponse((response) => response.url().includes("otherEntityId"));
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Varo");
  await between;
  await expect(notice).toHaveCount(0);

  await labelOf(dialog).fill("maestra en");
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
  // @ui @T05 "La sección con relaciones de ficha se maneja solo con el teclado"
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

  // Unfold, then reach "Editar" and "×" of the row.
  const title = "Elira — actitud hacia → Kael";
  await row(page, title)
    .getByRole("button", { name: /^Desplegar la relación/ })
    .focus();
  await page.keyboard.press("Enter");
  const edit = row(page, title).getByRole("button", { name: "Editar", exact: true });
  const remove = row(page, title).getByRole("button", { name: "×", exact: true });
  await edit.focus();
  await expect(edit).toBeFocused();
  await remove.focus();
  await expect(remove).toBeFocused();

  // "Editar" opens the dialog with the attitude's fields, reachable and changeable with the keyboard.
  await edit.focus();
  await page.keyboard.press("Enter");
  const editing = page.getByRole("dialog");
  await expect(editing.getByLabel(/^Valor/)).toHaveValue("TRUSTS");
  await expect(editing.locator(":focus")).toHaveCount(1);
  await editing.getByLabel(/^Valor/).focus();
  await page.keyboard.type("Host");
  await expect(editing.getByLabel(/^Valor/)).toHaveValue("HOSTILE");
  await editing.getByRole("button", { name: "Guardar" }).focus();
  await page.keyboard.press("Enter");
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(chip(row(page, title))).toHaveText("actitud hacia · Hostil");

  // The dialog: the basic categories and the notice take focus and toggle with Enter and Space.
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
  const member = basic(dialog, "miembro de");
  await expect(member).toHaveAttribute("aria-pressed", "true");
  await member.focus();
  await expect(member).toBeFocused();
  await page.keyboard.press("Enter");
  await expect(member).toHaveAttribute("aria-pressed", "false");
  await page.keyboard.press("Space");
  await expect(member).toHaveAttribute("aria-pressed", "true");

  await page.keyboard.press("Escape");
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(create).toBeFocused();
});

test("journey: create a typed relation, edit an attitude, find it in the search and remove it", async ({
  page,
  request,
}) => {
  // @ui @T05 "Crear una relación de ficha, editar una actitud, encontrarla en la búsqueda y quitarla"
  const { campaignId, elira, kael, gremio } = await world(request);
  await openSection(page, campaignId);

  let dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Gremio");
  await labelOf(dialog).fill("es maestra del");
  await basic(dialog, "miembro de").click();
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(row(page, "Elira — es maestra del → Gremio")).toBeVisible();

  dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await pick(page, dialog, "Hacia", "Kael");
  await basic(dialog, "actitud hacia").click();
  await dialog.getByLabel(/^Valor/).selectOption("TRUSTS");
  await dialog.getByLabel("Nota").fill("Le debe un favor");
  await dialog.getByRole("button", { name: "Guardar" }).click();
  const title = "Elira — actitud hacia → Kael";
  await expect(chip(row(page, title))).toHaveText("actitud hacia · Confía");

  await unfold(page, title);
  await row(page, title).getByRole("button", { name: "Editar", exact: true }).click();
  const attitude = page.getByRole("dialog");
  await expect(attitude.getByLabel("Nota")).toHaveValue("Le debe un favor");
  await attitude.getByLabel(/^Valor/).selectOption("HOSTILE");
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

  // Opened from the search: the section is filtered by both ends, the first one being the entity filter.
  await expect(page.getByRole("combobox", { name: "Entidad", exact: true })).toHaveValue(/Elira/);
  await expect(page.getByRole("combobox", { name: "Con la entidad", exact: true })).toHaveValue(
    /Gremio/,
  );
  const url = new URL(page.url());
  expect(url.searchParams.get("entity")).toBe(elira);
  expect(url.searchParams.get("other")).toBe(gremio);
  const line = "Elira — es maestra del → Gremio";
  await expect(row(page, line)).toBeVisible();
  await expect(page.getByTestId("relation-row")).toHaveCount(1);
  await expect(chip(row(page, line))).toHaveText("miembro de");

  // Deleting the free relation leaves the typed one in a row of its own; "×" on that one confirms with its line.
  await unfold(page, line);
  await row(page, line).getByRole("button", { name: "×", exact: true }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Eliminar", exact: true }).click();
  const typedTitle = "Elira — miembro de → Gremio";
  await expect(row(page, typedTitle)).toBeVisible();
  await unfold(page, typedTitle);
  await row(page, typedTitle).getByRole("button", { name: "×", exact: true }).click();
  const confirmation = page.getByRole("dialog");
  await expect(confirmation.getByTestId("typed-removal-header")).toContainText(
    /Elira.*— miembro de →.*Gremio/,
  );
  await confirmation.getByRole("button", { name: "Quitar", exact: true }).click();
  await expect(page.getByText("Ninguna relación cumple el filtro")).toBeVisible();
  expect(await membersOf(request, campaignId, gremio)).not.toContain("Elira");
  expect(kael).toBeTruthy();
});
