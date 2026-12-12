// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { pickWithKeys, runPendingTimers } from "./keyboard";

// @T04 @ui scenarios of spec 016, run on the production build:
// - items/objects.feature: "Sin objetos la sección invita a crear el primero", "La sección lista los objetos con sus
//   tipos", "La ficha del objeto", "Cerrar la ficha con un guardado pendiente y volver a abrirla muestra lo guardado"
//   and "Buscar un objeto en el buscador"
// Also by keyboard (NFR-005): creating an object, writing its types and linking existing information (FR-003, FR-020).
// Every test creates its own campaign with a unique name.

const STARTING_TYPES = ["reliquia", "mágico", "mundano", "material", "arma", "documento", "tesoro"];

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

async function patch(
  request: APIRequestContext,
  campaignId: string,
  path: string,
  data: Record<string, unknown>,
) {
  const updated = await request.patch(`/api/campaigns/${campaignId}/${path}`, { data });
  expect(updated.status()).toBe(200);
}

const itemUrl = (campaignId: string, itemId: string) => `/campaigns/${campaignId}/items/${itemId}`;

const sideBar = (page: Page) => page.getByRole("navigation", { name: "Secciones de la campaña" });

const group = (page: Page, title: string): Locator =>
  page.getByRole("region", { name: title, exact: true });

const typeLabels = (page: Page) => page.locator(".mantine-Pill-label");

const heading = (page: Page) => page.getByTestId("item-heading");

async function openItemSheet(page: Page, campaignId: string, itemId: string) {
  await page.goto(itemUrl(campaignId, itemId));
  await expect(heading(page)).toBeVisible();
}

/** Types into a rich text field replacing what it held, and leaves it so it saves. */
async function replaceText(page: Page, editor: Locator, text: string) {
  await editor.click();
  await page.keyboard.press("ControlOrMeta+A");
  await page.keyboard.type(text);
  await page.getByRole("textbox", { name: "Nombre", exact: true }).focus();
}

/** Closes the open object's sheet: another section first, as the side bar's link keeps the open sheet. */
async function closeSheet(page: Page) {
  await sideBar(page).getByRole("link", { name: "Ubicaciones" }).click();
  await sideBar(page).getByRole("link", { name: "Objetos" }).click();
  await expect(page.getByText("Elige un objeto de la lista o crea uno nuevo.")).toBeVisible();
}

/** The editor of an object sheet's text field; the secret part is unfolded first, as it opens folded. */
async function fieldEditor(page: Page, field: string): Promise<Locator> {
  if (field === "Parte secreta") {
    await page.getByRole("button", { name: /Parte secreta/ }).click();
    return page.getByTestId("secret-part").getByRole("textbox", { name: field });
  }
  return page.getByRole("textbox", { name: field });
}

test("without objects the section invites to create the first one, by keyboard (FR-002, NFR-005)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  await page.goto(`/campaigns/${campaignId}/npcs`);

  await sideBar(page).getByRole("link", { name: "Objetos" }).click();
  await expect(page.getByRole("heading", { name: "Objetos", level: 2 })).toBeVisible();
  await expect(page.getByText("Todavía no hay objetos. Crea el primero.")).toBeVisible();

  const open = page.getByRole("button", { name: "Nuevo objeto" });
  await open.focus();
  await page.keyboard.press("Enter");
  const dialog = page.getByRole("dialog", { name: "Nuevo objeto" });
  await expect(dialog.getByRole("textbox", { name: "Nombre" })).toBeFocused();
  await expect(dialog.getByRole("textbox", { name: "Distintivo" })).toBeVisible();
  await page.keyboard.type("Aguja del Alba");
  await page.keyboard.press("Enter");

  await expect(heading(page)).toHaveText("Aguja del Alba");
  await expect(page).toHaveURL(new RegExp(`/campaigns/${campaignId}/items/[0-9a-f-]+$`));
});

test("the section lists the objects in order with their types (FR-002)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  await create(request, campaignId, "items", {
    name: "Aguja del Alba",
    types: ["reliquia", "mágico"],
  });
  await create(request, campaignId, "items", { name: "Ámbar Antiguo" });
  await page.goto(`/campaigns/${campaignId}/npcs`);
  await expect(sideBar(page).getByRole("link", { name: "Objetos" })).toBeVisible();

  const links = await sideBar(page).getByRole("link").allTextContents();
  expect(links.indexOf("Objetos")).toBe(links.indexOf("Conceptos del mundo") + 1);

  await sideBar(page).getByRole("link", { name: "Objetos" }).click();
  const rows = page.getByTestId("item-list").getByRole("listitem");
  await expect(rows).toHaveCount(2);
  // Alphabetical order ignoring accents: "Aguja" comes before "Ámbar".
  await expect(rows.nth(0)).toContainText("Aguja del Alba");
  await expect(rows.nth(1)).toContainText("Ámbar Antiguo");
  await expect(rows.nth(0).getByText("reliquia")).toBeVisible();
  await expect(rows.nth(0).getByText("mágico")).toBeVisible();
  await expect(rows.nth(1).getByTestId("item-types")).toHaveCount(0);
  await expect(page.getByText("Todavía no hay objetos. Crea el primero.")).toHaveCount(0);
});

test("types are written with suggestions and removed, by keyboard (FR-003, NFR-005)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const item = await create(request, campaignId, "items", { name: "Aguja del Alba" });
  await openItemSheet(page, campaignId, item);

  const field = page.getByRole("textbox", { name: "Tipos", exact: true });
  await field.focus();
  const options = page.getByRole("listbox").getByRole("option");
  await expect(options).toHaveText(STARTING_TYPES);

  await page.keyboard.type("ma");
  await expect(options).toHaveText(["mágico", "material"]);
  await runPendingTimers(page);
  await page.keyboard.press("ArrowDown");
  await expect(page.getByRole("listbox").locator("[data-combobox-selected]")).toHaveText("mágico");
  await page.keyboard.press("Enter");
  await expect(typeLabels(page)).toHaveText(["mágico"]);

  await page.keyboard.type("botín de puerto");
  await page.keyboard.press("Enter");
  await expect(typeLabels(page)).toHaveText(["mágico", "botín de puerto"]);
  await expect(page.getByRole("status").filter({ hasText: "Guardado" })).toBeVisible();

  const removed = page.waitForResponse(
    (response) => response.request().method() === "PATCH" && response.url().includes("/items/"),
  );
  await page.getByLabel("Quitar el tipo mágico").click();
  expect((await removed).status()).toBe(200);
  await expect(typeLabels(page)).toHaveText(["botín de puerto"]);

  await closeSheet(page);
  await page
    .getByTestId("item-list")
    .getByRole("link", { name: /Aguja del Alba/ })
    .click();
  await expect(typeLabels(page)).toHaveText(["botín de puerto"]);
});

test("the object's sheet has its groups in order and its own address (FR-004, FR-005)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const mira = await create(request, campaignId, "player-characters", { name: "Mira" });
  const item = await create(request, campaignId, "items", {
    name: "Aguja del Alba",
    secret: "Late cuando hay peligro",
  });
  await create(request, campaignId, "relations", {
    sourceId: mira,
    targetId: item,
    label: "la busca",
  });
  // The group "Mencionada en" only shows when a text mentions the object.
  await patch(request, campaignId, `player-characters/${mira}`, {
    description: `Busca la @[Aguja del Alba](entity:${item})`,
  });

  await openItemSheet(page, campaignId, item);
  await expect(group(page, "Mencionada en")).toBeVisible();
  await expect(group(page, "Relaciones")).toBeVisible();
  const parts = [
    heading(page),
    page.getByRole("textbox", { name: "Nombre", exact: true }),
    page.getByRole("textbox", { name: "Distintivo", exact: true }),
    page.getByRole("textbox", { name: "Descripción" }),
    page.getByRole("textbox", { name: "Tipos", exact: true }),
    group(page, "Relaciones"),
    group(page, "Información"),
    group(page, "Mencionada en"),
    page.getByTestId("secret-part"),
  ];
  const tops: number[] = [];
  for (const part of parts) tops.push((await part.boundingBox())!.y);
  expect(tops).toEqual([...tops].sort((a, b) => a - b));
  expect(new Set(tops).size).toBe(tops.length);

  await expect(page.getByText("Conocimiento común")).toHaveCount(0);
  for (const attribute of ["Peso", "Valor", "Rareza", "Estado"]) {
    await expect(page.getByRole("textbox", { name: attribute })).toHaveCount(0);
  }
  const relations = group(page, "Relaciones").getByTestId("free-relation");
  await expect(relations).toHaveCount(1);
  await expect(relations.getByRole("link", { name: "Mira" })).toBeVisible();
  await expect(relations).toContainText("la busca");

  await expect(page).toHaveURL(itemUrl(campaignId, item));
  await page.reload();
  await expect(heading(page)).toHaveText("Aguja del Alba");
  await expect(page).toHaveURL(itemUrl(campaignId, item));
});

for (const { field, first, second, body } of [
  {
    field: "Descripción",
    first: "Forjada por los herreros",
    second: "Forjada por una herrera",
    body: (text: string) => ({ description: text }),
  },
  {
    field: "Parte secreta",
    first: "Late cuando hay peligro",
    second: "Late cuando hay un traidor",
    body: (text: string) => ({ secret: text }),
  },
]) {
  test(`closing the sheet with a pending save and opening it again shows what was saved: ${field} (FR-004)`, async ({
    page,
    request,
  }) => {
    const campaignId = await createCampaign(request);
    const item = await create(request, campaignId, "items", { name: "Aguja del Alba" });
    const writes: unknown[] = [];
    let reached = false;
    let release!: () => void;
    const gate = new Promise<void>((resolve) => (release = resolve));
    // The first save reaches the server but its answer is held: the sheet is closed and opened meanwhile.
    await page.route(/\/api\/campaigns\/[^/]+\/items\/[^/]+$/, async (route) => {
      if (route.request().method() !== "PATCH") return route.fallback();
      writes.push(route.request().postDataJSON());
      if (writes.length > 1) return route.fallback();
      const response = await route.fetch();
      reached = true;
      await gate;
      return route.fulfill({ response });
    });

    await openItemSheet(page, campaignId, item);
    const before = await fieldEditor(page, field);
    await before.click();
    await page.keyboard.type(first);
    await closeSheet(page);
    // The sheet is opened again only once the write has been stored; the browser's answer stays held.
    await expect.poll(() => reached).toBe(true);

    await page
      .getByTestId("item-list")
      .getByRole("link", { name: /Aguja del Alba/ })
      .click();
    await expect(heading(page)).toBeVisible();
    const after = await fieldEditor(page, field);
    await expect(after).toHaveText(first);

    await replaceText(page, after, second);
    await expect.poll(() => writes.length).toBe(2);
    expect(writes[1]).toEqual(body(second));
    release();
    await expect(after).toHaveText(second);
  });
}

test("an object is found in the search with its mark and filter (FR-006)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const item = await create(request, campaignId, "items", { name: "Aguja de Marea" });
  await create(request, campaignId, "npcs", { name: "Mareo" });
  await page.goto(`/campaigns/${campaignId}/npcs`);

  await expect(page.getByTestId("campaign-name")).toBeVisible();
  await page.keyboard.press("Control+K");
  const dialog = page.getByRole("dialog", { name: "Buscar" });
  await dialog.getByRole("combobox", { name: "Texto a buscar" }).fill("marea");
  const aguja = dialog.getByRole("option", { name: /Aguja de Marea/ });
  const mareo = dialog.getByRole("option", { name: /Mareo/ });
  await expect(aguja).toContainText("Objeto");
  await expect(mareo).toContainText("PNJ");

  await dialog.getByRole("button", { name: "Objeto", exact: true }).click();
  await expect(aguja).toBeVisible();
  await expect(mareo).toHaveCount(0);
  await page.getByRole("combobox", { name: "Texto a buscar" }).focus();
  await page.keyboard.press("Enter");

  await expect(page).toHaveURL(itemUrl(campaignId, item));
  await expect(heading(page)).toHaveText("Aguja de Marea");
});

test("Vincular a… offers the object with its mark and the sheet links information by keyboard (FR-020, NFR-005)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const item = await create(request, campaignId, "items", { name: "Aguja del Alba" });
  const info = await create(request, campaignId, "information", {
    text: "Nadie recuerda quién la forjó",
  });

  await page.goto(`/campaigns/${campaignId}/information/${info}`);
  await page.getByRole("button", { name: "Vincular a…" }).click();
  const select = page.getByRole("combobox", { name: "Entidad a la que vincular" });
  await select.focus();
  await page.keyboard.type("aguja");
  const options = page.getByRole("listbox").getByRole("option");
  await expect(options).toHaveText(["Aguja del AlbaObjeto"]);
  await options.first().click();
  await expect(group(page, "Vinculada a")).toContainText("Objeto");
  await expect(
    group(page, "Vinculada a").getByRole("link", { name: "Aguja del Alba" }),
  ).toBeVisible();

  await page.goto(itemUrl(campaignId, item));
  const block = group(page, "Información");
  await expect(block.getByRole("link", { name: "Nadie recuerda quién la forjó" })).toBeVisible();
  await block
    .getByRole("button", { name: "Quitar el vínculo con Nadie recuerda quién la forjó" })
    .click();
  await expect(block.getByRole("link", { name: "Nadie recuerda quién la forjó" })).toHaveCount(0);

  await block.getByRole("button", { name: "Vincular información existente" }).click();
  await pickWithKeys(
    page,
    block.getByRole("combobox", { name: "Información existente" }),
    "Nadie recuerda",
    { keepsValue: false, alreadyOpen: true },
  );
  await expect(block.getByRole("link", { name: "Nadie recuerda quién la forjó" })).toBeVisible();
});
