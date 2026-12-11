// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Locator, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { pickWithKeys, runPendingTimers } from "./keyboard";

// @T04 @ui scenarios of spec 014, run on the production build:
// - concepts/world-concepts.feature: "Sin conceptos la sección invita a crear el primero", "La sección lista los
//   conceptos con sus tipos", "Escribir tipos con sugerencias y quitarlos", "La ficha del concepto", "Cerrar la
//   ficha con un guardado pendiente y volver a abrirla muestra lo guardado" and "Buscar un concepto en el buscador"
// - knowledge/concept-knowledge.feature: "La copia lleva la marca Concepto"
// - information/about-concepts-and-classes.feature: "La ficha del concepto vincula información existente",
//   "El selector Vincular a… ofrece seis tipos con su marca" and "La ficha de la clase muestra su información"
// - journeys/world-concepts.feature: "La Lengua de las Mareas" and "Una relación libre no enseña nada"
// Keyboard-driven where it applies (NFR-005). Every test creates its own campaign with a unique name.

const STARTING_TYPES = [
  "idioma",
  "cultura",
  "pueblo",
  "material",
  "doctrina",
  "tradición",
  "tecnología",
  "historia",
  "criatura",
  "fenómeno",
];
const BLOCK_TEXT = "Los marineros de la costa la usan para cantar las mareas.";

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

async function writeBlock(
  request: APIRequestContext,
  campaignId: string,
  sourceId: string,
  text: string,
) {
  const put = await request.put(
    `/api/campaigns/${campaignId}/common-knowledge/blocks/${sourceId}`,
    { data: { text } },
  );
  expect(put.status()).toBe(200);
}

async function giveCopy(
  request: APIRequestContext,
  campaignId: string,
  sourceId: string,
  pcIds: string[],
) {
  const post = await request.post(`/api/campaigns/${campaignId}/common-knowledge/copies`, {
    data: { sourceId, pcIds },
  });
  expect(post.status()).toBe(200);
}

async function linkInformation(
  request: APIRequestContext,
  campaignId: string,
  infoId: string,
  entityId: string,
) {
  const put = await request.put(
    `/api/campaigns/${campaignId}/information/${infoId}/about/${entityId}`,
  );
  expect(put.status()).toBe(204);
}

const conceptUrl = (campaignId: string, conceptId: string) =>
  `/campaigns/${campaignId}/concepts/${conceptId}`;

const sideBar = (page: Page) => page.getByRole("navigation", { name: "Secciones de la campaña" });

const group = (page: Page, title: string): Locator =>
  page.getByRole("region", { name: title, exact: true });

const typeLabels = (page: Page) => page.locator(".mantine-Pill-label");

const heading = (page: Page) => page.getByTestId("concept-heading");

async function openConceptSheet(page: Page, campaignId: string, conceptId: string) {
  await page.goto(conceptUrl(campaignId, conceptId));
  await expect(heading(page)).toBeVisible();
}

/** Types into a rich text field replacing what it held, and leaves it so it saves. */
async function replaceText(page: Page, editor: Locator, text: string) {
  await editor.click();
  await page.keyboard.press("ControlOrMeta+A");
  await page.keyboard.type(text);
  await page.getByRole("textbox", { name: "Nombre", exact: true }).focus();
}

/** Closes the open concept's sheet: another section first, as the side bar's link keeps the open sheet. */
async function closeSheet(page: Page) {
  await sideBar(page).getByRole("link", { name: "Ubicaciones" }).click();
  await sideBar(page).getByRole("link", { name: "Conceptos del mundo" }).click();
  await expect(page.getByText("Elige un concepto de la lista o crea uno nuevo.")).toBeVisible();
}

async function savedMark(page: Page) {
  await expect(page.getByRole("status").filter({ hasText: "Guardado" })).toBeVisible();
}

/** The editor of a concept sheet's text field; the secret part is unfolded first, as it opens folded. */
async function fieldEditor(page: Page, field: string): Promise<Locator> {
  switch (field) {
    case "Parte secreta":
      await page.getByRole("button", { name: /Parte secreta/ }).click();
      return page.getByTestId("secret-part").getByRole("textbox", { name: field });
    case "Conocimiento común":
      return group(page, field).getByRole("textbox", { name: field });
    default:
      return page.getByRole("textbox", { name: field });
  }
}

test("without concepts the section invites to create the first one (FR-002)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  await page.goto(`/campaigns/${campaignId}/npcs`);

  await sideBar(page).getByRole("link", { name: "Conceptos del mundo" }).click();
  await expect(page.getByRole("heading", { name: "Conceptos del mundo", level: 2 })).toBeVisible();
  await expect(page.getByText("Todavía no hay conceptos. Crea el primero.")).toBeVisible();

  await page.getByRole("button", { name: "Nuevo concepto" }).click();
  const dialog = page.getByRole("dialog", { name: "Nuevo concepto" });
  await expect(dialog.getByRole("textbox", { name: "Nombre" })).toBeVisible();
  await expect(dialog.getByRole("textbox", { name: "Distintivo" })).toBeVisible();
  await dialog.getByRole("textbox", { name: "Nombre" }).fill("Lengua de las Mareas");
  await dialog.getByRole("button", { name: "Crear" }).click();

  await expect(heading(page)).toHaveText("Lengua de las Mareas");
  await expect(page).toHaveURL(new RegExp(`/campaigns/${campaignId}/concepts/[0-9a-f-]+$`));
});

test("the section lists the concepts in order with their types (FR-002)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  await create(request, campaignId, "concepts", {
    name: "Lengua de las Mareas",
    types: ["idioma", "tradición"],
  });
  await create(request, campaignId, "concepts", { name: "Ámbar Antiguo" });
  await page.goto(`/campaigns/${campaignId}/npcs`);
  await expect(sideBar(page).getByRole("link", { name: "Conceptos del mundo" })).toBeVisible();

  const links = await sideBar(page).getByRole("link").allTextContents();
  expect(links.indexOf("Conceptos del mundo")).toBe(links.indexOf("Clases y oficios") + 1);

  await sideBar(page).getByRole("link", { name: "Conceptos del mundo" }).click();
  const rows = page.getByTestId("concept-list").getByRole("listitem");
  await expect(rows).toHaveCount(2);
  await expect(rows.nth(0)).toContainText("Ámbar Antiguo");
  await expect(rows.nth(1)).toContainText("Lengua de las Mareas");
  await expect(rows.nth(1).getByText("idioma")).toBeVisible();
  await expect(rows.nth(1).getByText("tradición")).toBeVisible();
  await expect(rows.nth(0).getByTestId("concept-types")).toHaveCount(0);
  await expect(page.getByText("Todavía no hay conceptos. Crea el primero.")).toHaveCount(0);
});

test("types are written with suggestions and removed (FR-003)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  const concept = await create(request, campaignId, "concepts", { name: "Lengua de las Mareas" });
  await openConceptSheet(page, campaignId, concept);

  const field = page.getByRole("textbox", { name: "Tipos", exact: true });
  await field.focus();
  const options = page.getByRole("listbox").getByRole("option");
  await expect(options).toHaveText(STARTING_TYPES);

  await page.keyboard.type("tr");
  await expect(options).toHaveText(["tradición"]);
  await runPendingTimers(page);
  await page.keyboard.press("ArrowDown");
  await expect(page.getByRole("listbox").locator("[data-combobox-selected]")).toHaveText(
    "tradición",
  );
  await page.keyboard.press("Enter");
  await expect(typeLabels(page)).toHaveText(["tradición"]);

  await page.keyboard.type("costumbre de puerto");
  await page.keyboard.press("Enter");
  await expect(typeLabels(page)).toHaveText(["tradición", "costumbre de puerto"]);
  await savedMark(page);

  const removed = page.waitForResponse(
    (response) => response.request().method() === "PATCH" && response.url().includes("/concepts/"),
  );
  await page.getByLabel("Quitar el tipo tradición").click();
  expect((await removed).status()).toBe(200);
  await expect(typeLabels(page)).toHaveText(["costumbre de puerto"]);

  // Closing and opening the sheet again shows what was saved.
  await closeSheet(page);
  await page
    .getByTestId("concept-list")
    .getByRole("link", { name: /Lengua de las Mareas/ })
    .click();
  await expect(heading(page)).toHaveText("Lengua de las Mareas");
  await expect(typeLabels(page)).toHaveText(["costumbre de puerto"]);
});

test("the concept's sheet has its groups in order and its own address (FR-004, FR-005)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const mira = await create(request, campaignId, "player-characters", { name: "Mira" });
  const concept = await create(request, campaignId, "concepts", {
    name: "Lengua de las Mareas",
    secret: "Los ahogados la entienden",
  });
  await create(request, campaignId, "relations", {
    sourceId: mira,
    targetId: concept,
    label: "habla",
  });
  // The group "Mencionada en" only shows when a text mentions the concept.
  await patch(request, campaignId, `player-characters/${mira}`, {
    description: `Habla @[Lengua de las Mareas](entity:${concept})`,
  });

  await openConceptSheet(page, campaignId, concept);
  await expect(group(page, "Mencionada en")).toBeVisible();
  await expect(group(page, "Relaciones")).toBeVisible();
  const parts = [
    heading(page),
    page.getByRole("textbox", { name: "Nombre", exact: true }),
    page.getByRole("textbox", { name: "Distintivo", exact: true }),
    page.getByRole("textbox", { name: "Descripción" }),
    group(page, "Conocimiento común"),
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

  const relations = group(page, "Relaciones").getByTestId("free-relation");
  await expect(relations).toHaveCount(1);
  await expect(relations.getByRole("link", { name: "Mira" })).toBeVisible();
  await expect(relations).toContainText("habla");

  await expect(page).toHaveURL(conceptUrl(campaignId, concept));
  await page.reload();
  await expect(heading(page)).toHaveText("Lengua de las Mareas");
  await expect(page).toHaveURL(conceptUrl(campaignId, concept));
});

for (const { field, first, second, body } of [
  {
    field: "Descripción",
    first: "La hablan los pescadores",
    second: "La cantan los pescadores",
    body: (text: string) => ({ description: text }),
  },
  {
    field: "Conocimiento común",
    first: "Se usa para cantar las mareas",
    second: "Se usa para contar los muertos",
    body: (text: string) => ({ text }),
  },
  {
    field: "Parte secreta",
    first: "Los ahogados la entienden",
    second: "Los ahogados la responden",
    body: (text: string) => ({ secret: text }),
  },
]) {
  test(`closing the sheet with a pending save and opening it again shows what was saved: ${field} (FR-004)`, async ({
    page,
    request,
  }) => {
    const campaignId = await createCampaign(request);
    const concept = await create(request, campaignId, "concepts", {
      name: "Lengua de las Mareas",
    });
    const writes: unknown[] = [];
    let reached = false;
    let release!: () => void;
    const gate = new Promise<void>((resolve) => (release = resolve));
    // The first save reaches the server but its answer is held: the sheet is closed and opened meanwhile.
    await page.route(
      /\/api\/campaigns\/[^/]+\/(concepts\/[^/]+|common-knowledge\/blocks\/[^/]+)$/,
      async (route) => {
        const method = route.request().method();
        if (method !== "PATCH" && method !== "PUT") return route.fallback();
        writes.push(route.request().postDataJSON());
        if (writes.length > 1) return route.fallback();
        const response = await route.fetch();
        reached = true;
        await gate;
        return route.fulfill({ response });
      },
    );

    await openConceptSheet(page, campaignId, concept);
    const before = await fieldEditor(page, field);
    await before.click();
    await page.keyboard.type(first);
    await closeSheet(page);
    // The sheet is opened again only once the write has been stored; the browser's answer stays held.
    await expect.poll(() => reached).toBe(true);

    await page
      .getByTestId("concept-list")
      .getByRole("link", { name: /Lengua de las Mareas/ })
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

test("a concept is found in the search with its mark and filter (FR-006)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const concept = await create(request, campaignId, "concepts", { name: "Lengua de las Mareas" });
  await create(request, campaignId, "npcs", { name: "Mareo" });
  await page.goto(`/campaigns/${campaignId}/npcs`);

  await expect(page.getByTestId("campaign-name")).toBeVisible();
  await page.keyboard.press("Control+K");
  const dialog = page.getByRole("dialog", { name: "Buscar" });
  await dialog.getByRole("combobox", { name: "Texto a buscar" }).fill("marea");
  const lengua = dialog.getByRole("option", { name: /Lengua de las Mareas/ });
  const mareo = dialog.getByRole("option", { name: /Mareo/ });
  await expect(lengua).toContainText("Concepto");
  await expect(mareo).toContainText("PNJ");

  await dialog.getByRole("button", { name: "Concepto", exact: true }).click();
  await expect(lengua).toBeVisible();
  await expect(mareo).toHaveCount(0);
  await page.getByRole("combobox", { name: "Texto a buscar" }).focus();
  await page.keyboard.press("Enter");

  await expect(page).toHaveURL(conceptUrl(campaignId, concept));
  await expect(heading(page)).toHaveText("Lengua de las Mareas");
});

test("a PC's copy of a concept's block carries the mark Concepto (FR-009)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const kael = await create(request, campaignId, "player-characters", { name: "Kael" });
  const concept = await create(request, campaignId, "concepts", { name: "Lengua de las Mareas" });
  await writeBlock(request, campaignId, concept, BLOCK_TEXT);
  await giveCopy(request, campaignId, concept, [kael]);

  await page.goto(`/campaigns/${campaignId}/player-characters/${kael}`);
  await page.getByRole("tab", { name: "Ficha" }).click();
  const toggle = page.getByRole("button", { name: "Conocimiento común (1)" });
  await toggle.focus();
  await page.keyboard.press("Enter");
  const tab = page.getByRole("tab", { name: /Lengua de las Mareas/ });
  await expect(tab).toContainText("Concepto");
  const panel = page.getByRole("tabpanel", { name: /Lengua de las Mareas/ });
  await expect(panel).toContainText(BLOCK_TEXT);
  await expect(panel.getByText("Desactualizado")).toHaveCount(0);
  // No button of the sheet is for this concept; the roles button acts on classes only and has nothing to do.
  await expect(page.getByRole("button", { name: /Lengua de las Mareas/ })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Actualizar conocimiento común" })).toBeDisabled();
});

test("the concept's sheet links existing information and unlinks it (FR-013)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const concept = await create(request, campaignId, "concepts", { name: "Lengua de las Mareas" });
  await create(request, campaignId, "information", { text: "Solo los ancianos la hablan" });
  await openConceptSheet(page, campaignId, concept);

  const info = group(page, "Información");
  await expect(info.getByRole("link", { name: "Solo los ancianos la hablan" })).toHaveCount(0);
  await info.getByRole("button", { name: "Vincular información existente" }).click();
  await pickWithKeys(
    page,
    info.getByRole("combobox", { name: "Información existente" }),
    "Solo los ancianos",
    { keepsValue: false, alreadyOpen: true },
  );
  await expect(info.getByRole("link", { name: "Solo los ancianos la hablan" })).toBeVisible();

  await info
    .getByRole("button", { name: "Quitar el vínculo con Solo los ancianos la hablan" })
    .click();
  await expect(info.getByRole("link", { name: "Solo los ancianos la hablan" })).toHaveCount(0);
  const items = await request.get(`/api/campaigns/${campaignId}/information`);
  expect(
    ((await items.json()) as { displayName: string }[]).map((item) => item.displayName),
  ).toEqual(["Solo los ancianos la hablan"]);
});

test("Vincular a… offers six types with their mark (FR-013)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  await create(request, campaignId, "npcs", { name: "Mara Lengua" });
  await create(request, campaignId, "locations", { name: "Muelle de la Lengua" });
  await create(request, campaignId, "player-characters", { name: "Lenguaraz" });
  await create(request, campaignId, "organizations", { name: "Gremio de la Lengua" });
  await create(request, campaignId, "character-classes", { name: "Lengüista" });
  await create(request, campaignId, "concepts", { name: "Lengua de las Mareas" });
  const info = await create(request, campaignId, "information", {
    text: "Nadie recuerda el origen",
  });

  await page.goto(`/campaigns/${campaignId}/information/${info}`);
  await page.getByRole("button", { name: "Vincular a…" }).click();
  const select = page.getByRole("combobox", { name: "Entidad a la que vincular" });
  await select.focus();
  await page.keyboard.type("leng");
  const options = page.getByRole("listbox").getByRole("option");
  await expect(options).toHaveCount(6);
  const found = (await options.allTextContents()).sort();
  expect(found).toEqual(
    [
      "Mara LenguaPNJ",
      "LenguarazPJ",
      "Muelle de la LenguaUbicación",
      "Gremio de la LenguaOrganización",
      "LengüistaClase u oficio",
      "Lengua de las MareasConcepto",
    ].sort(),
  );

  await options.filter({ hasText: "Lengua de las Mareas" }).click();
  await expect(
    group(page, "Vinculada a").getByRole("link", { name: "Lengua de las Mareas" }),
  ).toBeVisible();
  await expect(group(page, "Vinculada a")).toContainText("Concepto");
});

test("the class's sheet shows its information and unlinks it (FR-013)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const herrero = await create(request, campaignId, "character-classes", { name: "Herrero" });
  const info = await create(request, campaignId, "information", {
    text: "Los herreros del norte no firman sus piezas",
  });
  await linkInformation(request, campaignId, info, herrero);

  await page.goto(`/campaigns/${campaignId}/character-classes/${herrero}`);
  await expect(page.getByTestId("class-heading")).toHaveText("Herrero");
  const block = group(page, "Información");
  await expect(
    block.getByRole("link", { name: "Los herreros del norte no firman sus piezas" }),
  ).toBeVisible();
  await expect(block.getByRole("button", { name: "Vincular información existente" })).toBeVisible();

  await block
    .getByRole("button", {
      name: "Quitar el vínculo con Los herreros del norte no firman sus piezas",
    })
    .click();
  await expect(
    block.getByRole("link", { name: "Los herreros del norte no firman sus piezas" }),
  ).toHaveCount(0);
  const items = await request.get(`/api/campaigns/${campaignId}/information`);
  expect((await items.json()) as unknown[]).toHaveLength(1);
});

test("walkthrough: la Lengua de las Mareas (FR-002, FR-003, FR-004, FR-006, FR-009, FR-013)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const puerto = await create(request, campaignId, "locations", { name: "Puerto Gris" });
  await create(request, campaignId, "npcs", { name: "Elira" });
  const kael = await create(request, campaignId, "player-characters", { name: "Kael" });
  const mira = await create(request, campaignId, "player-characters", { name: "Mira" });

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await sideBar(page).getByRole("link", { name: "Conceptos del mundo" }).click();
  await expect(page.getByText("Todavía no hay conceptos. Crea el primero.")).toBeVisible();
  await page.getByRole("button", { name: "Nuevo concepto" }).click();
  const dialog = page.getByRole("dialog", { name: "Nuevo concepto" });
  await dialog.getByRole("textbox", { name: "Nombre" }).fill("Lengua de las Mareas");
  await dialog.getByRole("button", { name: "Crear" }).click();
  await expect(heading(page)).toHaveText("Lengua de las Mareas");
  const conceptId = page.url().split("/").at(-1)!;

  // Types: the suggestions on focusing the empty field, in order; "idioma" and a typed "tradición".
  const types = page.getByRole("textbox", { name: "Tipos", exact: true });
  await types.focus();
  const suggestions = page.getByRole("listbox").getByRole("option");
  await expect(suggestions).toHaveText(STARTING_TYPES);
  await runPendingTimers(page);
  await page.keyboard.press("ArrowDown");
  await expect(page.getByRole("listbox").locator("[data-combobox-selected]")).toHaveText("idioma");
  await page.keyboard.press("Enter");
  await pickWithKeys(page, types, "tradición", { keepsValue: false, alreadyOpen: true });
  await expect(typeLabels(page)).toHaveText(["idioma", "tradición"]);

  // Description with a mention of Puerto Gris.
  const description = page.getByRole("textbox", { name: "Descripción" });
  await description.click();
  await page.keyboard.type("La hablan los pescadores de @Puer");
  const mention = page.getByRole("option", { name: /Puerto Gris/ });
  await expect(mention).toBeVisible();
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Enter");
  await expect(description.getByRole("link", { name: "Puerto Gris" })).toBeVisible();

  // The block, given to the active PCs.
  const block = group(page, "Conocimiento común");
  await block.getByRole("textbox", { name: "Conocimiento común" }).click();
  await page.keyboard.type(BLOCK_TEXT);
  await block.getByRole("button", { name: "Actualizar conocimiento común" }).click();
  const copyDialog = page.getByRole("dialog");
  await copyDialog.getByRole("button", { name: "Los activos" }).click();
  await expect(copyDialog.getByRole("checkbox", { name: "Kael" })).toBeChecked();
  await expect(copyDialog.getByRole("checkbox", { name: "Mira" })).toBeChecked();
  await copyDialog.getByRole("button", { name: "Actualizar", exact: true }).click();
  await expect(copyDialog).toBeHidden();
  await expect(block.getByRole("button", { name: /Asignado a 2 PJs/ })).toBeVisible();

  // Kael's common knowledge shows the copy with the mark.
  await page.goto(`/campaigns/${campaignId}/player-characters/${kael}`);
  await page.getByRole("tab", { name: "Ficha" }).click();
  await page.getByRole("button", { name: "Conocimiento común (1)" }).click();
  await expect(page.getByRole("tab", { name: /Lengua de las Mareas/ })).toContainText("Concepto");

  // Puerto Gris lists where the concept mentions it; an information item is created there and linked to the concept.
  await page.goto(`/campaigns/${campaignId}/locations/${puerto}`);
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  const mentioned = group(page, "Mencionada en");
  await expect(mentioned).toContainText("Lengua de las Mareas");
  await expect(mentioned).toContainText("descripción");

  await group(page, "Información").getByRole("button", { name: "Añadir información" }).click();
  const create_ = page.getByRole("dialog", { name: "Nueva información" });
  await create_.getByRole("textbox", { name: "Texto" }).click();
  await page.keyboard.type("La lengua ya no se habla en la costa");
  await create_.getByRole("button", { name: "Crear" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await group(page, "Información")
    .getByRole("link", { name: "La lengua ya no se habla en la costa" })
    .click();
  await page.getByRole("button", { name: "Vincular a…" }).click();
  await page.getByRole("combobox", { name: "Entidad a la que vincular" }).focus();
  await page.keyboard.type("lengua");
  await page.getByRole("option", { name: /Lengua de las Mareas.*Concepto/ }).click();
  await expect(group(page, "Vinculada a")).toContainText("Lengua de las Mareas");

  await page.goto(conceptUrl(campaignId, conceptId));
  await expect(
    group(page, "Información").getByRole("link", {
      name: "La lengua ya no se habla en la costa",
    }),
  ).toBeVisible();
  expect(mira).toBeTruthy();
});

test("walkthrough: una relación libre no enseña nada (FR-005, FR-009, FR-011)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const kael = await create(request, campaignId, "player-characters", { name: "Kael" });
  const mira = await create(request, campaignId, "player-characters", { name: "Mira" });
  const concept = await create(request, campaignId, "concepts", { name: "Lengua de las Mareas" });
  await writeBlock(request, campaignId, concept, BLOCK_TEXT);
  await giveCopy(request, campaignId, concept, [kael, mira]);

  await page.goto(`/campaigns/${campaignId}/relations`);
  await page.getByRole("button", { name: "Nueva relación" }).click();
  const dialog = page.getByRole("dialog");
  const choose = async (field: string, name: string) => {
    await dialog.getByRole("combobox", { name: field, exact: true }).click();
    const option = page
      .getByRole("option")
      .filter({ hasText: new RegExp(`^${name}`) })
      .first();
    await expect(option).toBeVisible();
    await option.click();
  };
  await choose("Desde", "Mira");
  await dialog.getByLabel(/^Etiqueta$|^Etiqueta \*$/).fill("habla");
  await choose("Hacia", "Lengua de las Mareas");
  await expect(dialog.getByTestId("basic-category")).toHaveCount(0);
  await dialog.getByRole("button", { name: "Guardar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(
    page.locator('[data-testid="relation-row"][data-title="Mira — habla → Lengua de las Mareas"]'),
  ).toBeVisible();

  // Mira keeps only her copy: no new tab and no offer to copy.
  await page.goto(`/campaigns/${campaignId}/player-characters/${mira}`);
  await page.getByRole("tab", { name: "Ficha" }).click();
  await page.getByRole("button", { name: "Conocimiento común (1)" }).click();
  await expect(page.getByRole("tab", { name: /Lengua de las Mareas/ })).toHaveCount(1);
  await expect(page.getByRole("button", { name: /Lengua de las Mareas/ })).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Actualizar conocimiento común" })).toBeDisabled();

  // The block changes: the copies keep the old text and are out of date.
  await openConceptSheet(page, campaignId, concept);
  const block = group(page, "Conocimiento común");
  const newText = `${BLOCK_TEXT.slice(0, -1)} y contar los muertos.`;
  const written = page.waitForResponse(
    (response) =>
      response.url().includes("/common-knowledge/blocks/") && response.request().method() === "PUT",
  );
  await replaceText(page, block.getByRole("textbox", { name: "Conocimiento común" }), newText);
  expect((await written).status()).toBe(200);

  await page.goto(`/campaigns/${campaignId}/player-characters/${mira}`);
  await page.getByRole("tab", { name: "Ficha" }).click();
  await page.getByRole("button", { name: "Conocimiento común (1)" }).click();
  const panel = page.getByRole("tabpanel", { name: /Lengua de las Mareas/ });
  await expect(panel).toContainText(BLOCK_TEXT);
  await expect(panel).not.toContainText("contar los muertos");
  await expect(panel.getByText("Desactualizado")).toBeVisible();

  await openConceptSheet(page, campaignId, concept);
  await group(page, "Conocimiento común")
    .getByRole("button", { name: /Asignado a 2 PJs/ })
    .click();
  const assignees = page.getByTestId("common-knowledge-assignees").getByRole("listitem");
  await expect(assignees).toHaveCount(2);
  await expect(assignees.filter({ hasText: "Kael" })).toContainText("Desactualizado");
  await expect(assignees.filter({ hasText: "Mira" })).toContainText("Desactualizado");
});
