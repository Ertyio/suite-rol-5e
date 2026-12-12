// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { pickWithKeys } from "./keyboard";

// @T04 and @T05 @ui scenarios of spec 009, run on the production build:
// - relations/free-relations.feature: every `@ui` scenario (FR-006 to FR-017, FR-019, NFR-006)
// - deletion/deletion.feature "El diálogo de eliminar muestra las relaciones libres" (FR-019)
// - journeys/free-relations.feature "Crear la relación entre Elira y Varo con su inversa, filtrar por Varo y
//   leerla desde él"
// - search/search.feature "El resultado separa las etiquetas" (FR-018, @T05)
// - relations/add-relation-from-sheet.feature: the four `@ui` scenarios of spec 017 (FR-027 to FR-029, @T04)
// Every test creates its own campaign with a unique name. The preconditions ("existen los PNJs ...") go through
// the API; the journey creates its PNJs through the interface.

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

interface World {
  campaignId: string;
  elira: string;
  varo: string;
}

/** A campaign with the NPCs Elira and Varo. */
async function world(request: APIRequestContext): Promise<World> {
  const campaignId = await createCampaign(request);
  const elira = await post(request, campaignId, "npcs", { name: "Elira" });
  const varo = await post(request, campaignId, "npcs", { name: "Varo" });
  return { campaignId, elira, varo };
}

async function relate(
  request: APIRequestContext,
  campaignId: string,
  sourceId: string,
  targetId: string,
  label: string,
  extra: Record<string, unknown> = {},
) {
  return post(request, campaignId, "relations", { sourceId, targetId, label, ...extra });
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

async function openNewDialog(page: Page) {
  await page.getByRole("button", { name: "Nueva relación" }).click();
  const dialog = page.getByRole("dialog");
  await expect(dialog).toBeVisible();
  return dialog;
}

test("the section lists each relation with its ends, chips and marks (FR-006, FR-007)", async ({
  page,
  request,
}) => {
  const { campaignId, elira, varo } = await world(request);
  await page.goto(`/campaigns/${campaignId}/npcs`);
  const sideBar = page.getByRole("navigation", { name: "Secciones de la campaña" });
  await expect(sideBar.getByRole("link", { name: "Relaciones" })).toBeVisible();
  const links = await sideBar.getByRole("link").allTextContents();
  expect(links.indexOf("Relaciones")).toBe(links.indexOf("Información") + 1);

  await page.getByRole("link", { name: "Relaciones" }).click();
  await expect(page.getByText("Aún no hay relaciones")).toBeVisible();
  await expect(page.getByRole("button", { name: "Nueva relación" })).toBeVisible();

  await relate(request, campaignId, elira, varo, "hermana de", {
    inverseLabel: "hermano de",
    categories: ["parentesco"],
    validity: "PAST",
    draft: true,
  });
  await page.reload();
  const header = row(page, "Elira — hermana de → Varo");
  await expect(header.getByRole("link", { name: "Elira" })).toBeVisible();
  await expect(header.getByRole("link", { name: "Varo" })).toBeVisible();
  await expect(header.getByText("PNJ", { exact: true })).toHaveCount(2);
  await expect(header.getByText("parentesco")).toBeVisible();
  await expect(header.getByText("Pasada")).toBeVisible();
  await expect(header.getByText("Borrador")).toBeVisible();

  await unfold(page, "Elira — hermana de → Varo");
  await expect(header.getByText("Desde Varo: hermano de")).toBeVisible();
  await expect(header.getByRole("button", { name: "Editar" })).toBeVisible();
  await expect(header.getByRole("button", { name: "×" })).toBeVisible();
});

test("a future relation shows its mark and the order respects the validity (FR-007, FR-010)", async ({
  page,
  request,
}) => {
  const { campaignId, elira, varo } = await world(request);
  await relate(request, campaignId, elira, varo, "rival de", { validity: "PAST" });
  await relate(request, campaignId, elira, varo, "aliada de", { validity: "FUTURE" });
  await relate(request, campaignId, elira, varo, "conoce a");

  await openSection(page, campaignId);
  await expect(row(page, "Elira — conoce a → Varo")).toBeVisible();
  const titles = await page
    .getByTestId("relation-row")
    .evaluateAll((rows) => rows.map((element) => element.getAttribute("data-title")));
  expect(titles).toEqual([
    "Elira — conoce a → Varo",
    "Elira — aliada de → Varo",
    "Elira — rival de → Varo",
  ]);
  await expect(row(page, "Elira — aliada de → Varo").getByText("Futura")).toBeVisible();
});

test("with an entity filter each row shows its whole line, starting with it (FR-008, spec 010)", async ({
  page,
  request,
}) => {
  const { campaignId, elira, varo } = await world(request);
  await relate(request, campaignId, elira, varo, "hermana de", { inverseLabel: "hermano de" });
  await relate(request, campaignId, varo, elira, "teme a");
  await relate(request, campaignId, elira, varo, "sirve a");

  await openSection(page, campaignId);
  await pick(page, page, "Entidad", "Elira");
  await expect(row(page, "Elira — hermana de → Varo")).toBeVisible();
  await expect(row(page, "Varo — teme a → Elira")).toBeVisible();

  await pick(page, page, "Entidad", "Varo");
  await expect(row(page, "Varo — hermano de → Elira")).toBeVisible();
  // A relation without an inverse label, filtered by its target, keeps its stored direction.
  await expect(row(page, "Elira — sirve a → Varo")).toBeVisible();
  await expect(row(page, "Varo — teme a → Elira")).toBeVisible();
});

test("a filter without matches says so (FR-008, FR-010)", async ({ page, request }) => {
  const { campaignId, elira, varo } = await world(request);
  await relate(request, campaignId, elira, varo, "hermana de", { inverseLabel: "hermano de" });

  await openSection(page, campaignId);
  await pick(page, page, "Vigencia", "Futura");
  await expect(page.getByText("Ninguna relación cumple el filtro")).toBeVisible();
});

test("the filter survives going back (FR-008)", async ({ page, request }) => {
  const { campaignId, elira, varo } = await world(request);
  await relate(request, campaignId, elira, varo, "hermana de", {
    inverseLabel: "hermano de",
    categories: ["parentesco"],
  });

  await openSection(page, campaignId);
  await pick(page, page, "Entidad", "Varo");
  await pick(page, page, "Categoría", "parentesco");
  await expect(row(page, "Varo — hermano de → Elira")).toBeVisible();
  const url = new URL(page.url());
  expect([...url.searchParams.keys()].sort()).toEqual(["category", "entity"]);
  expect(url.searchParams.get("entity")).toBe(varo);
  expect(url.searchParams.get("category")).toBe("parentesco");

  await row(page, "Varo — hermano de → Elira").getByRole("link", { name: "Elira" }).click();
  await expect(page).toHaveURL(new RegExp(`/npcs/${elira}$`));
  await page.goBack();
  await expect(row(page, "Varo — hermano de → Elira")).toBeVisible();
  await expect(page.getByRole("combobox", { name: "Entidad", exact: true })).toHaveValue("Varo");
  await expect(page.getByRole("combobox", { name: "Categoría", exact: true })).toHaveValue(
    "parentesco",
  );

  await page.goto(`/campaigns/${campaignId}/relations?entity=${varo}&validity=PAST`);
  await expect(page.getByRole("combobox", { name: "Entidad", exact: true })).toHaveValue("Varo");
  await expect(page.getByRole("combobox", { name: "Vigencia", exact: true })).toHaveValue("Pasada");
});

test("'Nueva relación' starts with the filtered entity (FR-009)", async ({ page, request }) => {
  const { campaignId } = await world(request);
  await openSection(page, campaignId);
  await pick(page, page, "Entidad", "Varo");
  const dialog = await openNewDialog(page);
  await expect(dialog.getByRole("combobox", { name: "Desde", exact: true })).toHaveValue("Varo");
});

test("the dialog asks only for the ends and the label (FR-011)", async ({ page, request }) => {
  const { campaignId } = await world(request);
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await expect(dialog.getByRole("combobox", { name: "Desde", exact: true })).toBeVisible();
  await expect(dialog.getByLabel(/^Etiqueta/).first()).toBeVisible();
  await expect(dialog.getByRole("combobox", { name: "Hacia", exact: true })).toBeVisible();
  await expect(dialog.getByRole("button", { name: /Enriquecer/ })).toHaveAttribute(
    "aria-expanded",
    "false",
  );
  await expect(dialog.getByLabel("Etiqueta inversa")).toHaveCount(0);
  const save = dialog.getByRole("button", { name: "Guardar" });
  await expect(save).toBeDisabled();

  await pick(page, dialog, "Desde", "Elira");
  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("hermana de");
  await pick(page, dialog, "Hacia", "Varo");
  await expect(save).toBeEnabled();
  await save.click();
  await expect(row(page, "Elira — hermana de → Varo")).toBeVisible();
});

test("the ends of the dialog admit the six types of entity (FR-011)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  await post(request, campaignId, "npcs", { name: "Elira" });
  await post(request, campaignId, "player-characters", { name: "Lena" });
  await post(request, campaignId, "locations", { name: "Puerto Gris" });
  await post(request, campaignId, "organizations", { name: "Gremio" });
  await post(request, campaignId, "information", { text: "El faro lleva años apagado" });
  await post(request, campaignId, "character-classes", { name: "Herrero" });

  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await dialog.getByRole("combobox", { name: "Desde", exact: true }).click();
  const options = page.getByRole("option");
  for (const [name, badge] of [
    ["Elira", "PNJ"],
    ["Lena", "PJ"],
    ["Puerto Gris", "Ubicación"],
    ["Gremio", "Organización"],
    ["El faro lleva años apagado", "Información"],
    ["Herrero", "Clase u oficio"],
  ] as const) {
    const option = options.filter({ hasText: name });
    await expect(option).toBeVisible();
    await expect(option.getByText(badge, { exact: true })).toBeVisible();
  }
});

test("editing opens 'Enriquecer' and reads the relation from the other end (FR-012)", async ({
  page,
  request,
}) => {
  const { campaignId, elira, varo } = await world(request);
  await relate(request, campaignId, elira, varo, "hermana de", { inverseLabel: "hermano de" });
  await relate(request, campaignId, varo, elira, "teme a");

  await openSection(page, campaignId);
  await unfold(page, "Elira — hermana de → Varo");
  await row(page, "Elira — hermana de → Varo").getByRole("button", { name: "Editar" }).click();
  const dialog = page.getByRole("dialog");
  await expect(dialog.getByLabel("Etiqueta inversa")).toHaveValue("hermano de");
  await expect(dialog.getByRole("combobox", { name: "Desde", exact: true })).toBeDisabled();
  await expect(dialog.getByRole("combobox", { name: "Hacia", exact: true })).toBeDisabled();

  await dialog.getByRole("button", { name: "Leer desde el otro extremo" }).click();
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(row(page, "Varo — hermano de → Elira")).toBeVisible();
  // The edited row stays unfolded, so its detail is already there.
  const swapped = row(page, "Varo — hermano de → Elira");
  await expect(swapped).toContainText("Desde Elira: hermana de");

  await unfold(page, "Varo — teme a → Elira");
  await row(page, "Varo — teme a → Elira").getByRole("button", { name: "Editar" }).click();
  const second = page.getByRole("dialog");
  await expect(second.getByRole("button", { name: /Enriquecer/ })).toHaveAttribute(
    "aria-expanded",
    "false",
  );
  await expect(second.getByRole("button", { name: "Leer desde el otro extremo" })).toHaveCount(0);
});

test("a similar label between the same two warns without preventing saving (FR-020)", async ({
  page,
  request,
}) => {
  const { campaignId, elira, varo } = await world(request);
  await relate(request, campaignId, elira, varo, "hermana de", { inverseLabel: "hermano de" });

  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("Hermana");
  await pick(page, dialog, "Hacia", "Varo");
  const warning = dialog.getByTestId("similar-label-warning");
  await expect(warning).toHaveText("Ya existe «hermana de» entre Elira y Varo");

  await pick(page, dialog, "Desde", "Varo");
  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("hermano");
  await pick(page, dialog, "Hacia", "Elira");
  await expect(warning).toHaveText("Ya existe «hermano de» entre Varo y Elira");

  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("rival de");
  await expect(warning).toHaveCount(0);

  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("hermano");
  await expect(warning).toBeVisible();
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(row(page, "Varo — hermano → Elira")).toBeVisible();

  await unfold(page, "Varo — hermano → Elira");
  await row(page, "Varo — hermano → Elira").getByRole("button", { name: "Editar" }).click();
  await expect(page.getByRole("dialog").getByTestId("similar-label-warning")).toHaveText(
    "Ya existe «hermano de» entre Varo y Elira",
  );
});

test("the star highlights the relation at once (FR-013)", async ({ page, request }) => {
  const { campaignId, elira, varo } = await world(request);
  await relate(request, campaignId, elira, varo, "conoce a");
  await relate(request, campaignId, elira, varo, "rival de");

  await openSection(page, campaignId);
  const rival = row(page, "Elira — rival de → Varo");
  await rival.getByRole("button", { name: /^Destacar la relación/ }).click();
  await expect(page.getByTestId("relation-row").first()).toHaveAttribute(
    "data-title",
    "Elira — rival de → Varo",
  );
  await expect(rival).toHaveAttribute("data-highlighted", "true");

  await rival.getByRole("button", { name: /^Quitar el destacado/ }).click();
  await expect(rival).toHaveAttribute("data-highlighted", "false");
});

test("the cross asks for confirmation before deleting (FR-014)", async ({ page, request }) => {
  const { campaignId, elira, varo } = await world(request);
  await relate(request, campaignId, elira, varo, "hermana de", { inverseLabel: "hermano de" });

  await openSection(page, campaignId);
  await unfold(page, "Elira — hermana de → Varo");
  await row(page, "Elira — hermana de → Varo").getByRole("button", { name: "×" }).click();
  const dialog = page.getByRole("dialog");
  await expect(dialog).toContainText("Elira");
  await expect(dialog).toContainText("hermana de");
  await expect(dialog).toContainText("Varo");
  await dialog.getByRole("button", { name: "Cancelar" }).click();
  await expect(row(page, "Elira — hermana de → Varo")).toBeVisible();

  await row(page, "Elira — hermana de → Varo").getByRole("button", { name: "×" }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Eliminar" }).click();
  await expect(page.getByText("Aún no hay relaciones")).toBeVisible();
});

test("choosing a label suggestion fills only its field (FR-015)", async ({ page, request }) => {
  const { campaignId, elira, varo } = await world(request);
  await relate(request, campaignId, elira, varo, "hermana de", { inverseLabel: "hermano de" });

  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  const label = dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/);
  await label.fill("herm");
  const suggestion = page.getByRole("option", { name: "hermana de ↔ hermano de" });
  await expect(suggestion).toBeVisible();
  await suggestion.click();
  await expect(label).toHaveValue("hermana de");
  await dialog.getByRole("button", { name: /Enriquecer/ }).click();
  await expect(dialog.getByLabel("Etiqueta inversa")).toHaveValue("");
});

test("the categories field suggests the twelve and accepts any text (FR-016)", async ({
  page,
  request,
}) => {
  const { campaignId } = await world(request);
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await dialog.getByRole("button", { name: /Enriquecer/ }).click();
  const categories = dialog.getByLabel("Categorías");
  await categories.focus();
  const twelve = [
    "parentesco",
    "amistad",
    "íntima",
    "profesional",
    "comercial",
    "política",
    "militar",
    "jerárquica",
    "ideológica o religiosa",
    "deuda u obligación",
    "enemistad",
    "rivalidad",
  ];
  await expect(page.getByRole("option")).toHaveText(twelve);

  await categories.fill("Corsarios");
  await categories.press("Enter");
  await expect(dialog.getByText("Corsarios", { exact: true })).toBeVisible();
});

test("typing 'miembro de' between an NPC and an organization offers the sheet link (FR-017)", async ({
  page,
  request,
}) => {
  const { campaignId } = await world(request);
  const gremio = await post(request, campaignId, "organizations", { name: "Gremio" });
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("Miembro de");
  await pick(page, dialog, "Hacia", "Gremio");
  await expect(
    dialog.getByText("También es una relación de ficha: ¿marcar que Elira es miembro de Gremio?"),
  ).toBeVisible();
  // Accepting only marks the basic category (spec 010 §8): nothing is created until saving.
  await dialog.getByRole("button", { name: "Marcar la categoría" }).click();
  await expect(dialog.getByRole("button", { name: "miembro de", exact: true })).toHaveAttribute(
    "aria-pressed",
    "true",
  );
  await expect(dialog.getByTestId("typed-relation-hint")).toHaveCount(0);
  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("");
  await dialog.getByRole("button", { name: "Guardar" }).click();

  await expect(page.getByRole("dialog")).toHaveCount(0);
  // The typed link is not a free relation, but the section lists it in a row of its own (spec 010 FR-001).
  await expect(row(page, "Elira — miembro de → Gremio")).toBeVisible();
  await expect(row(page, "Elira — miembro de → Gremio")).toHaveAttribute("data-typed-only", "true");
  const members = await request.get(`/api/campaigns/${campaignId}/organizations/${gremio}/members`);
  expect(JSON.stringify(await members.json())).toContain("Elira");
});

test("the sheet link is offered only in its direction and between its types (FR-017)", async ({
  page,
  request,
}) => {
  const { campaignId } = await world(request);
  await post(request, campaignId, "organizations", { name: "Gremio" });
  await post(request, campaignId, "locations", { name: "Puerto Gris" });
  await post(request, campaignId, "locations", { name: "Faro" });
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  const label = dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/);
  const hint = dialog.getByTestId("typed-relation-hint");

  await pick(page, dialog, "Desde", "Gremio");
  await label.fill("miembro de");
  await pick(page, dialog, "Hacia", "Elira");
  await expect(hint).toHaveCount(0);

  await pick(page, dialog, "Desde", "Faro");
  await label.fill("dentro de");
  await pick(page, dialog, "Hacia", "Puerto Gris");
  await expect(hint).toHaveCount(0);

  // "Puerto Gris" is still in "Hacia": choosing it again would clear it.
  await pick(page, dialog, "Desde", "Elira");
  await label.fill("frecuenta");
  await expect(hint).toContainText("frecuenta");
});

test("ignoring the hint lets the free relation be saved (FR-017)", async ({ page, request }) => {
  const { campaignId } = await world(request);
  await post(request, campaignId, "organizations", { name: "Gremio" });
  await openSection(page, campaignId);
  const dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("miembro de");
  await pick(page, dialog, "Hacia", "Gremio");
  await expect(dialog.getByTestId("typed-relation-hint")).toBeVisible();
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(row(page, "Elira — miembro de → Gremio")).toBeVisible();
});

test("the deletion dialog of an entity counts its free relations (FR-019)", async ({
  page,
  request,
}) => {
  const { campaignId, elira, varo } = await world(request);
  await relate(request, campaignId, elira, varo, "hermana de");
  await relate(request, campaignId, elira, varo, "rival de");

  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await page.getByRole("button", { name: "Menú de la ficha" }).click();
  await page.getByRole("menuitem", { name: "Eliminar" }).click();
  const dialog = page.getByRole("dialog");
  await expect(dialog).toContainText("2 relaciones libres");
  await dialog.getByRole("button", { name: "Eliminar", exact: true }).click();
  await expect(page.getByTestId("npc-heading")).toHaveCount(0);

  await page.getByRole("link", { name: "Relaciones" }).click();
  await expect(page.getByText("Aún no hay relaciones")).toBeVisible();
});

test("the section works with the keyboard alone (NFR-006)", async ({ page, request }) => {
  const { campaignId, elira, varo } = await world(request);
  const gremio = await post(request, campaignId, "organizations", { name: "Gremio" });
  await relate(request, campaignId, elira, varo, "hermana de", { inverseLabel: "hermano de" });

  await openSection(page, campaignId);
  // Filter: type in the selector, choose with the arrows and Enter.
  const entity = page.getByRole("combobox", { name: "Entidad", exact: true });
  await pickWithKeys(page, entity, "Varo");
  await expect(page).toHaveURL(new RegExp(`entity=${varo}`));
  const reading = "Varo — hermano de → Elira";

  // Fold, star, edit and cross are buttons that take focus.
  const toggle = row(page, reading).getByRole("button", { name: /^Desplegar la relación/ });
  await toggle.focus();
  await page.keyboard.press("Enter");
  await expect(row(page, reading).getByText("Desde Varo: hermano de")).toBeVisible();
  await row(page, reading)
    .getByRole("button", { name: /^Destacar la relación/ })
    .focus();
  await page.keyboard.press("Space");
  await expect(row(page, reading)).toHaveAttribute("data-highlighted", "true");

  await row(page, reading).getByRole("button", { name: "×" }).focus();
  await page.keyboard.press("Enter");
  await expect(page.getByRole("dialog")).toContainText("hermano de");
  await page.keyboard.press("Escape");
  await expect(page.getByRole("dialog")).toHaveCount(0);

  await row(page, reading).getByRole("button", { name: "Editar" }).focus();
  await page.keyboard.press("Enter");
  const edit = page.getByRole("dialog");
  await expect(edit.getByLabel("Etiqueta inversa")).toHaveValue("hermano de");
  await page.keyboard.press("Escape");
  await expect(page.getByRole("dialog")).toHaveCount(0);

  // The dialog: label suggestions with the arrows, then the sheet hint with the keyboard.
  await page.getByRole("button", { name: "Nueva relación" }).focus();
  await page.keyboard.press("Enter");
  const dialog = page.getByRole("dialog");
  const label = dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/);
  await label.focus();
  await page.keyboard.type("herm");
  await expect(page.getByRole("option", { name: "hermana de ↔ hermano de" })).toBeVisible();
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Enter");
  await expect(label).toHaveValue("hermana de");
  await label.fill("miembro de");
  const from = dialog.getByRole("combobox", { name: "Desde", exact: true });
  // FR-009: with the "Varo" filter the dialog starts with Varo in "Desde"; replace it.
  await expect(from).toHaveValue(/Varo/);
  await pickWithKeys(page, from, "Elira", { replace: true });
  const to = dialog.getByRole("combobox", { name: "Hacia", exact: true });
  await pickWithKeys(page, to, "Gremio");
  const accept = dialog.getByRole("button", { name: "Marcar la categoría" });
  await expect(accept).toBeVisible();
  await accept.focus();
  await page.keyboard.press("Enter");
  const marked = dialog.getByRole("button", { name: "miembro de", exact: true });
  await expect(marked).toHaveAttribute("aria-pressed", "true");
  // The basic category is reached and toggled with the keyboard.
  await marked.focus();
  await page.keyboard.press("Enter");
  await expect(marked).toHaveAttribute("aria-pressed", "false");
  await page.keyboard.press("Space");
  await expect(marked).toHaveAttribute("aria-pressed", "true");
  await label.fill("");
  await dialog.getByRole("button", { name: "Guardar" }).focus();
  await page.keyboard.press("Enter");
  await expect(page.getByRole("dialog")).toHaveCount(0);
  // The section is still filtered by Varo; the typed link was saved on Gremio's sheet.
  await expect(row(page, "Elira — miembro de → Gremio")).toHaveCount(0);
  const members = await request.get(`/api/campaigns/${campaignId}/organizations/${gremio}/members`);
  expect(JSON.stringify(await members.json())).toContain("Elira");
});

test("journey: create Elira and Varo's relation with its inverse, filter by Varo and read it from him", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  await page.goto(`/campaigns/${campaignId}/npcs`);
  for (const name of ["Elira", "Varo"]) {
    await page.getByRole("button", { name: "Nuevo PNJ" }).click();
    await page.getByRole("dialog").getByLabel("Nombre").fill(name);
    await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();
    await expect(page.getByTestId("npc-heading")).toHaveText(name);
  }

  await page.getByRole("link", { name: "Relaciones" }).click();
  const dialog = await openNewDialog(page);
  await pick(page, dialog, "Desde", "Elira");
  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("hermana de");
  await pick(page, dialog, "Hacia", "Varo");
  await dialog.getByRole("button", { name: /Enriquecer/ }).click();
  await dialog.getByLabel("Etiqueta inversa").fill("hermano de");
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(row(page, "Elira — hermana de → Varo")).toBeVisible();

  await pick(page, page, "Entidad", "Varo");
  await expect(row(page, "Varo — hermano de → Elira")).toBeVisible();
  await unfold(page, "Varo — hermano de → Elira");
  await expect(
    row(page, "Varo — hermano de → Elira").getByText("Desde Varo: hermano de"),
  ).toBeVisible();
  await row(page, "Varo — hermano de → Elira")
    .getByRole("button", { name: /^Destacar la relación/ })
    .click();
  await expect(row(page, "Varo — hermano de → Elira")).toHaveAttribute("data-highlighted", "true");
});

// "Añadir relación" in the sheets (spec 017 FR-027 to FR-029, walkthrough 4).

test("'Añadir relación' on a sheet opens the dialog over it, keeps the sheet and shows the relation (FR-027, FR-028)", async ({
  page,
  request,
}) => {
  const { campaignId, elira } = await world(request);
  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const group = page.getByRole("region", { name: "Relaciones" });
  await expect(group.getByRole("button", { name: "Añadir relación" })).toBeVisible();
  await expect(group.getByRole("link", { name: "Gestionar en Relaciones" })).toHaveCount(0);

  await group.getByRole("button", { name: "Añadir relación" }).click();
  const dialog = page.getByRole("dialog", { name: "Nueva relación" });
  await expect(dialog).toBeVisible();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(dialog.getByRole("combobox", { name: "Desde", exact: true })).toHaveValue("Elira");
  await pick(page, dialog, "Hacia", "Varo");
  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("rival de");
  await dialog.getByRole("button", { name: "Guardar" }).click();

  await expect(dialog).toHaveCount(0);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(group.getByTestId("free-relation")).toHaveText("rival de → Varo");
  await expect(group.getByRole("link", { name: "Gestionar en Relaciones" })).toBeVisible();
  await expect(group.getByRole("button", { name: "Añadir relación" })).toBeFocused();
});

test("cancelling 'Añadir relación' creates nothing and returns the focus to the button (FR-028)", async ({
  page,
  request,
}) => {
  const { campaignId, elira } = await world(request);
  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const group = page.getByRole("region", { name: "Relaciones" });
  await group.getByRole("button", { name: "Añadir relación" }).click();
  const dialog = page.getByRole("dialog", { name: "Nueva relación" });
  await pick(page, dialog, "Hacia", "Varo");
  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("rival de");
  await dialog.getByRole("button", { name: "Cancelar" }).click();

  await expect(dialog).toHaveCount(0);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(group.getByText("rival de")).toHaveCount(0);
  await expect(group.getByRole("button", { name: "Añadir relación" })).toBeFocused();
  await openSection(page, campaignId);
  await expect(page.getByText("Aún no hay relaciones")).toBeVisible();
});

test("with relations the group keeps 'Gestionar en Relaciones' and has no 'Añadir en Relaciones' (FR-027, FR-029)", async ({
  page,
  request,
}) => {
  const { campaignId, elira, varo } = await world(request);
  await relate(request, campaignId, elira, varo, "rival de");
  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const group = page.getByRole("region", { name: "Relaciones" });
  await expect(group.getByRole("button", { name: "Añadir relación" })).toBeVisible();
  await expect(group.getByRole("link", { name: "Gestionar en Relaciones" })).toBeVisible();
  await expect(group.getByRole("button", { name: "Añadir en Relaciones" })).toHaveCount(0);
});

test("the PC's tab 'Relaciones (0)' has 'Añadir relación' starting from the PC (FR-027)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const kael = await post(request, campaignId, "player-characters", { name: "Kael" });
  await post(request, campaignId, "npcs", { name: "Elira" });
  await page.goto(`/campaigns/${campaignId}/player-characters/${kael}`);
  await expect(page.getByTestId("pc-heading")).toHaveText("Kael");
  await page.getByRole("tab", { name: "Relaciones (0)" }).click();
  await page.getByRole("button", { name: "Añadir relación" }).click();
  const dialog = page.getByRole("dialog", { name: "Nueva relación" });
  await expect(dialog.getByRole("combobox", { name: "Desde", exact: true })).toHaveValue("Kael");
});
