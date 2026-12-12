// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T06 @ui scenarios of spec 006, run on the production build:
// - information/information.feature "Eliminar una información pide confirmación", "Cancelar no elimina nada"
//   (FR-021), "Vaciar el texto no borra la información" (FR-003), "Añadir información desde la ficha de un PNJ
//   la deja vinculada" and "Crear una información desde su sección la abre" (FR-004)
// - information/information-view.feature "Abrir una información desde la vista" (FR-012), "Ningún resultado
//   ofrece quitar filtros" (FR-013)
// - information/marks.feature "Las marcas se distinguen en la ficha vinculada" (FR-011)
// - campaigns/campaigns.feature "El diálogo de eliminar muestra también la información" (FR-020)
// - information/information-view.feature (spec 007 @T07) "Elegir una entidad marca Vinculadas" (FR-008)
// Every test creates its own campaign with a unique name.

async function createCampaign(request: APIRequestContext) {
  const name = `La Costa Rota ${randomUUID()}`;
  const created = await request.post("/api/campaigns", { data: { name } });
  expect(created.status()).toBe(201);
  return { id: (await created.json()).id as string, name };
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

async function createInformation(
  request: APIRequestContext,
  campaignId: string,
  text: string,
  options: { about?: string[]; draft?: boolean; rumor?: boolean } = {},
) {
  const id = await create(request, campaignId, "information", { text });
  for (const entityId of options.about ?? []) {
    const linked = await request.put(
      `/api/campaigns/${campaignId}/information/${id}/about/${entityId}`,
    );
    expect(linked.status()).toBe(204);
  }
  if (options.draft || options.rumor) {
    const patched = await request.patch(`/api/campaigns/${campaignId}/information/${id}`, {
      data: { draft: options.draft ?? false, rumor: options.rumor ?? false },
    });
    expect(patched.status()).toBe(200);
  }
  return id;
}

async function openMenuItem(page: Page, name: string) {
  await page.getByRole("button", { name: "Menú de la ficha" }).click();
  await page.getByRole("menuitem", { name }).click();
}

test("deleting an item asks for confirmation, then closes the sheet and keeps the entities (FR-021)", async ({
  page,
  request,
}) => {
  const { id: campaignId } = await createCampaign(request);
  const puerto = await create(request, campaignId, "locations", { name: "Puerto Gris" });
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  const text = "Elira vigila el faro de Puerto Gris";
  const infoId = await createInformation(request, campaignId, text, { about: [puerto, elira] });

  await page.goto(`/campaigns/${campaignId}/information/${infoId}`);
  await expect(page.getByTestId("information-heading")).toHaveText(text);
  await openMenuItem(page, "Eliminar");
  const dialog = page.getByRole("dialog");
  await expect(dialog).toContainText("vinculada a 2 entidades");
  await dialog.getByRole("button", { name: "Eliminar", exact: true }).click();

  await expect(page.getByTestId("information-heading")).toHaveCount(0);
  await expect(page.getByTestId("information-empty")).toBeVisible();
  expect((await request.get(`/api/campaigns/${campaignId}/information/${infoId}`)).status()).toBe(
    404,
  );
  expect((await request.get(`/api/campaigns/${campaignId}/npcs/${elira}`)).status()).toBe(200);
});

test("cancelling the deletion changes nothing (FR-021)", async ({ page, request }) => {
  const { id: campaignId } = await createCampaign(request);
  const puerto = await create(request, campaignId, "locations", { name: "Puerto Gris" });
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  const text = "Elira vigila el faro de Puerto Gris";
  const infoId = await createInformation(request, campaignId, text, { about: [puerto, elira] });

  await page.goto(`/campaigns/${campaignId}/information/${infoId}`);
  await openMenuItem(page, "Eliminar");
  await page.getByRole("dialog").getByRole("button", { name: "Cancelar" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(page.getByTestId("information-heading")).toHaveText(text);

  await page.goto(`/campaigns/${campaignId}/locations/${puerto}`);
  await expect(
    page.getByRole("region", { name: "Información" }).getByRole("link", { name: text }),
  ).toBeVisible();
});

test("emptying the text says it is required and keeps the saved text (FR-003)", async ({
  page,
  request,
}) => {
  const { id: campaignId } = await createCampaign(request);
  const text = "Valther vende mapas falsos";
  const infoId = await createInformation(request, campaignId, text);

  await page.goto(`/campaigns/${campaignId}/information/${infoId}`);
  const editor = page.getByRole("textbox", { name: "Texto" });
  await expect(editor).toHaveText(text);
  await editor.click();
  await page.keyboard.press("Control+A");
  await page.keyboard.press("Backspace");
  await expect(page.getByText("El texto es obligatorio")).toBeVisible();
  await page.getByRole("textbox", { name: "Título" }).focus();

  await page.getByTestId("information-list").getByRole("link", { name: text }).click();
  await page.getByRole("navigation").getByRole("link", { name: "PNJs" }).click();
  await page.getByRole("navigation").getByRole("link", { name: "Información" }).click();
  await page.getByTestId("information-list").getByRole("link", { name: text }).click();
  await expect(page.getByRole("textbox", { name: "Texto" })).toHaveText(text);
  await expect(page.getByText("El texto es obligatorio")).toHaveCount(0);
  const saved = await (
    await request.get(`/api/campaigns/${campaignId}/information/${infoId}`)
  ).json();
  expect(saved.text).toBe(text);
});

test("adding information from an NPC sheet links it and stays on the sheet (FR-004)", async ({
  page,
  request,
}) => {
  const { id: campaignId } = await createCampaign(request);
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });

  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const block = page.getByRole("region", { name: "Información" });
  await block.getByRole("button", { name: "Añadir información" }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByRole("textbox", { name: "Texto" }).click();
  await page.keyboard.type("Elira debe dinero al Gremio");
  await dialog.getByRole("button", { name: "Crear" }).click();

  await expect(dialog).toHaveCount(0);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(block.getByRole("link", { name: "Elira debe dinero al Gremio" })).toBeVisible();
});

test("creating information from its section opens its sheet (FR-004)", async ({
  page,
  request,
}) => {
  const { id: campaignId } = await createCampaign(request);

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await page.getByRole("navigation").getByRole("link", { name: "Información" }).click();
  await page.getByRole("button", { name: "Nueva información", exact: true }).click();
  const dialog = page.getByRole("dialog");
  await dialog.getByRole("textbox", { name: "Título" }).fill("Los mapas de Valther");
  await dialog.getByRole("textbox", { name: "Texto" }).click();
  await page.keyboard.type("Valther vende mapas falsos en el muelle");
  await dialog.getByRole("button", { name: "Crear" }).click();

  await expect(page.getByTestId("information-heading")).toHaveText("Los mapas de Valther");
});

test("choosing a row of the view opens the item in the side panel (FR-012)", async ({
  page,
  request,
}) => {
  const { id: campaignId } = await createCampaign(request);
  const text = "Valther vende mapas falsos";
  await createInformation(request, campaignId, text);

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await page.getByRole("navigation").getByRole("link", { name: "Información" }).click();
  await page.getByTestId("information-list").getByRole("link", { name: text }).click();

  await expect(page.getByTestId("information-heading")).toHaveText(text);
  await expect(page.getByTestId("information-list")).toBeVisible();
});

test("no match offers to remove the filters (FR-013)", async ({ page, request }) => {
  const { id: campaignId } = await createCampaign(request);
  const text = "Valther vende mapas falsos";
  await createInformation(request, campaignId, text);

  await page.goto(`/campaigns/${campaignId}/information`);
  await expect(page.getByTestId("information-list").getByText(text)).toBeVisible();
  await page.getByRole("radiogroup", { name: "Canon" }).getByText("Borrador").click();
  await expect(page.getByTestId("information-no-match")).toContainText(
    "Ninguna información coincide con los filtros.",
  );
  await page.getByRole("button", { name: "Quitar filtros" }).click();
  await expect(page.getByTestId("information-list").getByText(text)).toBeVisible();
});

test("marks show as badges in the linked sheet and only where there is a mark (FR-011)", async ({
  page,
  request,
}) => {
  const { id: campaignId } = await createCampaign(request);
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  await createInformation(request, campaignId, "Elira vende secretos", {
    about: [elira],
    draft: true,
  });
  await createInformation(request, campaignId, "Elira nació en Puerto Gris", {
    about: [elira],
    rumor: true,
  });
  await createInformation(request, campaignId, "Elira es hermana de Kael", { about: [elira] });

  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  const block = page.getByRole("region", { name: "Información" });
  const row = (text: string) => block.getByRole("listitem").filter({ hasText: text });
  await expect(row("Elira vende secretos")).toContainText("Borrador");
  await expect(row("Elira nació en Puerto Gris")).toContainText("Rumor");
  await expect(row("Elira es hermana de Kael")).toBeVisible();
  await expect(row("Elira es hermana de Kael").getByTestId("information-marks")).toHaveCount(0);
});

test("the delete dialog of a campaign counts its information too (FR-020)", async ({
  page,
  request,
}) => {
  const { id: campaignId, name } = await createCampaign(request);
  await create(request, campaignId, "player-characters", { name: "Kael" });
  await create(request, campaignId, "npcs", { name: "Elira" });
  await create(request, campaignId, "npcs", { name: "Brunilda" });
  await create(request, campaignId, "locations", { name: "Puerto Gris" });
  await create(request, campaignId, "organizations", { name: "Gremio de la Marea" });
  for (const text of ["Uno", "Dos", "Tres"]) await createInformation(request, campaignId, text);

  await page.goto("/");
  await page.getByRole("button", { name: `Eliminar campaña ${name}` }).click();

  await expect(page.getByRole("dialog").getByTestId("delete-contents")).toHaveText(
    "Contiene 1 PJ, 2 PNJs, 1 ubicación, 1 organización, 0 clases u oficios, 0 conceptos del mundo, 0 objetos y 3 informaciones.",
  );
});

test("choosing an entity in the view sets 'Vinculadas' and fixes it until it is removed (spec 007 FR-008)", async ({
  page,
  request,
}) => {
  const { id: campaignId } = await createCampaign(request);
  await create(request, campaignId, "npcs", { name: "Elira" });

  await page.goto(`/campaigns/${campaignId}/npcs`);
  await page.getByRole("navigation").getByRole("link", { name: "Información" }).click();
  await page.getByRole("combobox", { name: "Entidad" }).click();
  await page.getByRole("option", { name: /Elira/ }).click();

  const linked = page.getByRole("radiogroup", { name: "Vínculos" });
  await expect(linked.getByRole("radio", { name: "Vinculadas" })).toBeChecked();
  await expect(linked.getByRole("radio", { name: "Todas" })).toBeDisabled();
  await expect(linked.getByRole("radio", { name: "Sin vincular" })).toBeDisabled();

  await page.getByLabel("Quitar la selección").click();
  await expect(linked.getByRole("radio", { name: "Todas" })).toBeEnabled();
  await expect(linked.getByRole("radio", { name: "Vinculadas" })).toBeChecked();
});
