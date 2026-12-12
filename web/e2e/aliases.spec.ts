// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T04 @ui scenarios of spec 017, run on the production build (walkthrough 1):
// - aliases/aliases.feature: "Marcar y desmarcar un alias", "Solo la descripción y la parte secreta tienen la acción
//   Alias", "Un alias no puede contener una mención", "Mencionar con un alias" (FR-001 to FR-003, FR-006, FR-010)
// - aliases/mentions-own-text.feature: "Dar texto propio a una mención y devolverla al nombre", "Cancelar el texto de
//   una mención no cambia nada", "No se guarda un texto vacío, y uno igual al nombre sigue al nombre", "Un clic en una
//   mención sigue abriendo su ficha" (FR-011, FR-014)
// Every test creates its own campaign with a unique name. The preconditions go through the API.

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

const description = (page: Page) => page.getByRole("textbox", { name: "Descripción" });
const toolbar = (page: Page, name = "Descripción") =>
  page.getByRole("toolbar", { name: `Barra de ${name}` });

/** Waits for the autosave of the sheet: the field loses focus and "Guardado" shows. */
async function saved(page: Page) {
  await page.getByLabel("Nombre").first().focus();
  await expect(page.getByRole("status").filter({ hasText: "Guardado" })).toBeVisible();
}

/** Selects `text` inside `field`, as a drag over it would (it may cross a mention). */
async function select(field: Locator, text: string) {
  await field.focus();
  await field.evaluate((root, wanted) => {
    const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
    const nodes: Text[] = [];
    for (let node = walker.nextNode(); node; node = walker.nextNode()) nodes.push(node as Text);
    const all = nodes.map((node) => node.data).join("");
    const from = all.indexOf(wanted);
    if (from < 0) throw new Error(`no text ${wanted} in ${all}`);
    const locate = (offset: number, end: boolean): [Text, number] => {
      let seen = 0;
      for (const node of nodes) {
        const next = seen + node.data.length;
        if (end ? offset <= next : offset < next) return [node, offset - seen];
        seen = next;
      }
      throw new Error("offset out of range");
    };
    const range = document.createRange();
    range.setStart(...locate(from, false));
    range.setEnd(...locate(from + wanted.length, true));
    const selection = window.getSelection()!;
    selection.removeAllRanges();
    selection.addRange(range);
  }, text);
}

/** Selects the mention that ends the text, with the left arrow from the end, as a keyboard user does. */
async function selectLastMention(page: Page) {
  await description(page).focus();
  await page.keyboard.press("ControlOrMeta+End");
  await page.keyboard.press("ArrowLeft");
}

async function pickSuggestion(page: Page, name: string) {
  const option = page
    .getByRole("listbox", { name: "Menciones sugeridas" })
    .getByRole("option")
    .filter({ hasText: name })
    .first();
  await expect(option).toBeVisible();
  await page.keyboard.press("ArrowDown");
  await expect(option).toHaveAttribute("aria-selected", "true");
  await page.keyboard.press("Enter");
  await expect(page.getByRole("listbox")).toHaveCount(0);
}

async function renameOrganization(request: APIRequestContext, campaignId: string, id: string) {
  const patched = await request.patch(`/api/campaigns/${campaignId}/organizations/${id}`, {
    data: { name: "Gremio de la Sal" },
  });
  expect(patched.status()).toBe(200);
}

test("marking and unmarking an alias (FR-001, FR-002)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  const gremio = await create(request, campaignId, "organizations", {
    name: "Gremio de Mercaderes",
  });
  await page.goto(`/campaigns/${campaignId}/organizations/${gremio}`);
  await expect(page.getByTestId("organization-heading")).toHaveText("Gremio de Mercaderes");
  const text = description(page);
  await text.click();
  await page.keyboard.type(
    "En los muelles los llaman la Hermandad de la Sal. Controlan la **Lonja**.",
  );
  await select(text, "la Hermandad de la Sal");
  await toolbar(page).getByRole("button", { name: "Alias" }).click();

  const alias = text.locator("[data-alias]");
  await expect(alias).toHaveText("la Hermandad de la Sal");
  await expect(alias).toHaveCSS("text-decoration-style", "dotted");
  await expect(alias).toHaveCSS("text-decoration-line", "underline");
  await expect(alias).toHaveAccessibleDescription("Alias");
  await expect(text.locator("strong")).toHaveText("Lonja");
  await expect(text.locator("[data-alias] strong")).toHaveCount(0);

  await saved(page);
  await page.reload();
  await expect(page.getByTestId("organization-heading")).toHaveText("Gremio de Mercaderes");
  await expect(text.locator("[data-alias]")).toHaveText("la Hermandad de la Sal");
  await expect(text.locator("[data-alias]")).toHaveCSS("text-decoration-style", "dotted");

  await select(text, "la Hermandad de la Sal");
  await toolbar(page).getByRole("button", { name: "Alias" }).click();
  await expect(text.locator("[data-alias]")).toHaveCount(0);
});

test("only the description and the secret part have the Alias action (FR-001)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(toolbar(page).getByRole("button", { name: "Alias" })).toBeVisible();
  await page.getByRole("button", { name: /Parte secreta/ }).click();
  await expect(toolbar(page, "Parte secreta").getByRole("button", { name: "Alias" })).toBeVisible();
  // "Motivaciones" is a plain text field: it has no toolbar, so no action of any kind.
  await expect(page.getByRole("textbox", { name: "Motivaciones" })).toBeVisible();
  await expect(toolbar(page, "Motivaciones")).toHaveCount(0);
});

test("an alias cannot hold a mention (FR-003)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  const gremio = await create(request, campaignId, "organizations", {
    name: "Gremio de Mercaderes",
  });
  await create(request, campaignId, "npcs", { name: "Elira" });
  await page.goto(`/campaigns/${campaignId}/organizations/${gremio}`);
  await expect(page.getByTestId("organization-heading")).toHaveText("Gremio de Mercaderes");
  const text = description(page);
  await text.click();
  await page.keyboard.type("Lo dirige @Eli");
  await pickSuggestion(page, "Elira");
  const alias = toolbar(page).getByRole("button", { name: "Alias" });

  await select(text, "Lo dirige Elira");
  await expect(alias).toBeDisabled();
  await select(text, "Lo");
  await expect(alias).toBeEnabled();
  await text.focus();
  await page.keyboard.press("ControlOrMeta+End");
  await expect(alias).toBeDisabled();
});

test("mentioning with an alias shows the alias and keeps it as the mention's own text (FR-006, FR-010)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  await create(request, campaignId, "organizations", {
    name: "Gremio de Mercaderes",
    description:
      "En los muelles los llaman [la Hermandad de la Sal]{.alias}. Controlan la **Lonja**.",
  });
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const text = description(page);
  await text.click();
  await page.keyboard.type("Le debe dinero a @Herm");
  const suggestions = page.getByRole("listbox", { name: "Menciones sugeridas" });
  await expect(suggestions.getByRole("option")).toContainText(
    "Gremio de Mercaderes · alias: la Hermandad de la Sal",
  );
  await pickSuggestion(page, "alias: la Hermandad de la Sal");
  await expect(text.getByRole("link", { name: "la Hermandad de la Sal" })).toBeVisible();

  await saved(page);
  await page.reload();
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(text.getByRole("link", { name: "la Hermandad de la Sal" })).toBeVisible();

  await text.click();
  await page.keyboard.press("ControlOrMeta+End");
  await page.keyboard.type(" Compra a @Lonja");
  await expect(suggestions).toHaveCount(0);
  await page.keyboard.type(" y a @Gremio");
  await expect(suggestions.getByRole("option").first()).toContainText("Gremio de Mercaderes");
});

test("giving a mention its own text, then returning it to the name (FR-011, FR-014)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const gremio = await create(request, campaignId, "organizations", {
    name: "Gremio de Mercaderes",
  });
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const text = description(page);
  await text.click();
  await page.keyboard.type("Compra a @Gremio");
  await pickSuggestion(page, "Gremio de Mercaderes");
  await expect(text.getByRole("link", { name: "Gremio de Mercaderes" })).toBeVisible();

  await selectLastMention(page);
  await toolbar(page).getByRole("button", { name: "Texto de la mención" }).click();
  const dialog = page.getByRole("dialog", { name: "Texto de la mención" });
  await expect(dialog.getByRole("textbox", { name: "Texto mostrado" })).toHaveValue(
    "Gremio de Mercaderes",
  );
  await expect(dialog.getByTestId("mention-entity-name")).toHaveText("Gremio de Mercaderes");
  await dialog.getByRole("textbox", { name: "Texto mostrado" }).fill("los Mercaderes");
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(dialog).toHaveCount(0);
  const mention = text.getByRole("link", { name: "los Mercaderes" });
  await expect(mention).toBeVisible();
  await expect(mention).toHaveAccessibleDescription("Gremio de Mercaderes");

  await saved(page);
  await renameOrganization(request, campaignId, gremio);
  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(text.getByRole("link", { name: "los Mercaderes" })).toBeVisible();

  await text.focus();
  await page.keyboard.press("ControlOrMeta+End");
  await toolbar(page).getByRole("button", { name: "Texto de la mención" }).click();
  await page
    .getByRole("dialog", { name: "Texto de la mención" })
    .getByRole("button", { name: "Mostrar el nombre" })
    .click();
  await expect(text.getByRole("link", { name: "Gremio de la Sal" })).toBeVisible();
});

test("cancelling the text of a mention changes nothing and returns to the mention (FR-011)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const gremio = await create(request, campaignId, "organizations", {
    name: "Gremio de Mercaderes",
  });
  const elira = await create(request, campaignId, "npcs", {
    name: "Elira",
    description: `Compra a @[Gremio de Mercaderes](entity:${gremio})`,
  });
  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const text = description(page);
  const mention = text.getByRole("link", { name: "Gremio de Mercaderes" });

  const closers = [
    (dialog: Locator) => dialog.getByRole("button", { name: "Cancelar" }).click(),
    () => page.keyboard.press("Escape"),
  ];
  for (const close of closers) {
    await selectLastMention(page);
    await toolbar(page).getByRole("button", { name: "Texto de la mención" }).click();
    const dialog = page.getByRole("dialog", { name: "Texto de la mención" });
    await dialog.getByRole("textbox", { name: "Texto mostrado" }).fill("los Mercaderes");
    await close(dialog);
    await expect(dialog).toHaveCount(0);
    await expect(mention).toBeVisible();
    await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
    await expect(text).toBeFocused();
    await expect(mention).toHaveClass(/ProseMirror-selectednode/);
  }
});

test("an empty text cannot be saved and one equal to the name follows the name (FR-011)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const gremio = await create(request, campaignId, "organizations", {
    name: "Gremio de Mercaderes",
  });
  const elira = await create(request, campaignId, "npcs", {
    name: "Elira",
    description: `Compra a @[los Mercaderes](entity:${gremio}?own)`,
  });
  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const text = description(page);
  await selectLastMention(page);
  await toolbar(page).getByRole("button", { name: "Texto de la mención" }).click();
  const dialog = page.getByRole("dialog", { name: "Texto de la mención" });
  const field = dialog.getByRole("textbox", { name: "Texto mostrado" });
  await field.fill("");
  await expect(dialog.getByRole("button", { name: "Guardar" })).toBeDisabled();
  await field.fill("GREMIO DE MERCADERES");
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(text.getByRole("link", { name: "Gremio de Mercaderes" })).toBeVisible();
});

test("a click on a mention with its own text still opens its sheet (FR-011)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const gremio = await create(request, campaignId, "organizations", {
    name: "Gremio de Mercaderes",
  });
  const elira = await create(request, campaignId, "npcs", {
    name: "Elira",
    description: `Compra a @[los Mercaderes](entity:${gremio}?own)`,
  });
  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await description(page).getByRole("link", { name: "los Mercaderes" }).click();
  await expect(page.getByTestId("organization-heading")).toHaveText("Gremio de Mercaderes");
});
