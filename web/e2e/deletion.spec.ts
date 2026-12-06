// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T06 @ui scenarios of tests/acceptance/features/deletion/deletion.feature (spec 007 FR-011, FR-014),
// run on the production build. Every test creates its own campaign with a unique name.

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

async function chooseDelete(page: Page) {
  await page.getByRole("button", { name: "Menú de la ficha" }).click();
  await page.getByRole("menuitem", { name: "Eliminar" }).click();
  return page.getByRole("dialog");
}

test("Eliminar pide confirmación, cuenta el impacto y retira a Elira (FR-011)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const locationId = await post(request, campaignId, "locations", { name: "Puerto Gris" });
  // Elira frequents Puerto Gris because she is created inside it.
  const npcId = await post(request, campaignId, `locations/${locationId}/npcs`, { name: "Elira" });
  for (const title of ["Rumor del faro", "Rumor del puerto"]) {
    await post(request, campaignId, "information", {
      title,
      text: `Se dice que @[Elira](entity:${npcId}) vigila`,
    });
  }

  await page.goto(`/campaigns/${campaignId}/npcs/${npcId}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const dialog = await chooseDelete(page);
  await expect(dialog.getByText("Eliminar a Elira")).toBeVisible();
  await expect(dialog).toContainText("1 ubicación frecuentada");
  await expect(dialog).toContainText("mencionada en 2 textos");
  await expect(dialog).toContainText("Las menciones quedarán como texto");
  await expect(dialog).toContainText("No se puede deshacer");
  await dialog.getByRole("button", { name: "Eliminar", exact: true }).click();

  await expect(page.getByTestId("npc-heading")).toHaveCount(0);
  await expect(page).toHaveURL(new RegExp(`/campaigns/${campaignId}/npcs$`));
  await expect(page.getByRole("link", { name: "Elira" })).toHaveCount(0);
  await page.getByTestId("search-box").click();
  const search = page.getByRole("dialog", { name: "Buscar" });
  await search.getByRole("combobox").fill("elira");
  await expect(search.getByRole("option", { name: /^Elira/ })).toHaveCount(0);
});

test("se pide confirmación aunque no haya vínculos (FR-011)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  const npcId = await post(request, campaignId, "npcs", { name: "Elira" });

  await page.goto(`/campaigns/${campaignId}/npcs/${npcId}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const dialog = await chooseDelete(page);
  await expect(dialog.getByText("Eliminar a Elira")).toBeVisible();
  await expect(dialog.getByRole("button", { name: "Eliminar", exact: true })).toBeVisible();
  await expect(dialog).toContainText("No tiene vínculos ni menciones");
});

test("cancelar no elimina nada (FR-011)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  const npcId = await post(request, campaignId, "npcs", { name: "Elira" });

  await page.goto(`/campaigns/${campaignId}/npcs/${npcId}`);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  const dialog = await chooseDelete(page);
  await dialog.getByRole("button", { name: "Cancelar" }).click();

  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(page.getByTestId("npc-heading")).toHaveText("Elira");
  await expect(page.getByRole("link", { name: "Elira" })).toBeVisible();
  expect((await request.get(`/api/campaigns/${campaignId}/npcs/${npcId}`)).status()).toBe(200);
});

test("una ubicación con contenidas ofrece dos opciones y recalcula el resumen (FR-014)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const puerto = await post(request, campaignId, "locations", { name: "Puerto Gris" });
  const muelle = await post(request, campaignId, "locations", {
    name: "Muelle",
    parentId: puerto,
  });
  await post(request, campaignId, `locations/${muelle}/npcs`, { name: "Elira" });

  await page.goto(`/campaigns/${campaignId}/locations/${puerto}`);
  await expect(page.getByTestId("location-heading")).toHaveText("Puerto Gris");
  const dialog = await chooseDelete(page);
  await expect(dialog.getByText("Eliminar Puerto Gris")).toBeVisible();
  await expect(dialog.getByRole("button", { name: "Subirlas un nivel" })).toBeVisible();
  const all = dialog.getByRole("button", { name: "Eliminar también las 1 contenidas" });
  await expect(all).toBeVisible();
  await expect(dialog).not.toContainText("ubicación frecuentada");

  await all.click();
  await expect(dialog).toContainText("1 ubicación frecuentada");
  await dialog.getByRole("button", { name: "Eliminar", exact: true }).click();

  await expect(page.getByTestId("location-heading")).toHaveCount(0);
  expect((await request.get(`/api/campaigns/${campaignId}/locations/${muelle}`)).status()).toBe(
    404,
  );
});
